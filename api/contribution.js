const { createHmac, timingSafeEqual } = require("node:crypto");

module.exports = async function contribution(req, res) {
  res.setHeader("Cache-Control", "no-store");
  if (req.method !== "POST") {
    res.setHeader("Allow", "POST");
    return res.status(405).end();
  }
  if (req.headers["content-type"]?.split(";")[0] !== "application/json" ||
      req.headers["sec-fetch-site"] === "cross-site") {
    return res.status(403).end();
  }

  const key = process.env.RAZORPAY_KEY_ID;
  const secret = process.env.RAZORPAY_KEY_SECRET;
  if (!key || !secret) return res.status(503).end();

  const { action, amount, orderId, token, paymentId, signature } = req.body || {};
  // INR in paise. Validate independently of the browser.
  if (!Number.isSafeInteger(amount) || amount < 1000) return res.status(400).end();

  const sign = value => createHmac("sha256", secret).update(value).digest("hex");
  const matches = (input, expected) => typeof input === "string" &&
    /^[a-f0-9]{64}$/.test(input) && timingSafeEqual(Buffer.from(input), Buffer.from(expected));
  // Bind the original order and amount without a database.
  const orderToken = id => sign(`contribution:INR:${id}:${amount}`);

  async function razorpay(path, body) {
    const response = await fetch("https://api.razorpay.com/v1/" + path, {
      method: body ? "POST" : "GET",
      headers: {
        Authorization: "Basic " + Buffer.from(key + ":" + secret).toString("base64"),
        "Content-Type": "application/json",
      },
      body: JSON.stringify(body),
      signal: AbortSignal.timeout(8000),
    });
    if (!response.ok) throw new Error("Razorpay request failed");
    return response.json();
  }

  try {
    if (action === "create") {
      const order = await razorpay("orders", { amount, currency: "INR" });
      if (!order.id || order.amount !== amount || order.currency !== "INR") {
        return res.status(502).end();
      }
      return res.json({ key, orderId: order.id, token: orderToken(order.id) });
    }
    if (action !== "verify" || !/^order_[a-zA-Z0-9]+$/.test(orderId) ||
        !/^pay_[a-zA-Z0-9]+$/.test(paymentId) ||
        !matches(token, orderToken(orderId)) ||
        !matches(signature, sign(orderId + "|" + paymentId))) {
      return res.status(400).end();
    }
    const payment = await razorpay("payments/" + paymentId);
    if (payment.order_id !== orderId || payment.currency !== "INR" ||
        payment.amount !== amount || payment.status !== "captured") {
      return res.status(409).end();
    }
    return res.json({ verified: true });
  } catch {
    return res.status(502).end();
  }
};
