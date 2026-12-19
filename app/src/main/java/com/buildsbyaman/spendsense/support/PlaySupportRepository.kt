package com.buildsbyaman.spendsense.support

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.android.billingclient.api.*
import com.android.billingclient.api.BillingClient.BillingResponseCode as Code
import com.android.billingclient.api.BillingClient.ProductType.INAPP
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

// One client per process. All mutable state and callbacks are serialized on the main thread.
internal class PlaySupportRepository private constructor(private val context: Context) : SupportRepository {
    companion object {
        private var instance: SupportRepository? = null

        @Synchronized
        fun get(context: Context): SupportRepository = instance
            ?: PlaySupportRepository(context.applicationContext).also { instance = it }
    }

    private val main = Handler(Looper.getMainLooper())
    private val mutable = MutableStateFlow(SupportState())
    override val state = mutable.asStateFlow()
    private var ui by mutable::value
    private var connecting = false
    private var fetchPrices = false
    private var generation = 0
    private var checkoutGeneration = 0
    private var attempt = 0
    private var scheduled = false
    private val consuming = mutableSetOf<String>()
    private var catalog = emptyMap<String, ProductDetails>()
    private val retry = Runnable {
        scheduled = false
        connect()
    }

    private val client = BillingClient.newBuilder(context)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .setListener { result, purchases ->
            main.post {
                SupportReminders.checkoutActive = false
                if (result.responseCode == Code.OK) {
                    checkoutGeneration++
                    if (purchases.isNullOrEmpty()) recover() else process(purchases)
                } else {
                    handleError(result.responseCode)
                }
            }
        }.build()

    override fun recover() {
        if (!scheduled) attempt = 0
        connect()
    }

    override fun load() {
        main.removeCallbacks(retry)
        scheduled = false
        attempt = 0
        fetchPrices = true
        ui = ui.loadingCatalog()
        connect()
    }

    private fun connect() {
        if (client.isReady) {
            queryOwned()
            if (fetchPrices) queryPrices()
            return
        }
        if (connecting) return
        connecting = true
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                main.post {
                    connecting = false
                    if (result.responseCode == Code.OK) connect() else handleError(result.responseCode)
                }
            }

            override fun onBillingServiceDisconnected() {
                main.post {
                    connecting = false
                    handleError(Code.SERVICE_DISCONNECTED)
                }
            }
        })
    }

    private fun queryOwned() {
        val checkout = checkoutGeneration
        val params = QueryPurchasesParams.newBuilder().setProductType(INAPP).build()
        client.queryPurchasesAsync(params) { result, purchases ->
            main.post {
                if (result.responseCode == Code.OK) {
                    process(purchases, stale = checkout != checkoutGeneration)
                } else if (checkout == checkoutGeneration) {
                    handleError(result.responseCode)
                }
            }
        }
    }

    private fun process(purchases: List<Purchase>, stale: Boolean = false) {
        var pending = false
        purchases.forEach { purchase ->
            when (purchaseAction(purchase.productsList.map { it.productId }, purchase.purchaseState)) {
                Action.Pending -> pending = true
                Action.Consume -> consume(purchase.purchaseToken)
                Action.Ignore -> Unit
            }
        }
        // A pre-checkout query can still recover purchases, but must not clear a newer checkout.
        ui = if (stale || (scheduled && !pending)) {
            ui.copy(
                busy = ui.busy || consuming.isNotEmpty(),
                pendingPurchase = ui.pendingPurchase || pending,
            )
        } else {
            ui.afterQuery(pending, consuming.isNotEmpty())
        }
    }

    private fun consume(token: String) {
        // A purchase update and a resume query can report the same purchase concurrently.
        if (!consuming.add(token)) return
        val params = ConsumeParams.newBuilder().setPurchaseToken(token).build()
        client.consumeAsync(params) { result, _ ->
            main.post {
                consuming.remove(token)
                ui = ui.copy(busy = consuming.isNotEmpty())
                when (result.responseCode) {
                    Code.OK -> {
                        SupportReminders.supported(context)
                        ui = ui.copy(notice = Notice.Thanks)
                    }
                    Code.ITEM_NOT_OWNED -> handleError(Code.SERVICE_UNAVAILABLE)
                    else -> handleError(result.responseCode)
                }
            }
        }
    }

    private fun queryPrices() {
        fetchPrices = false
        val request = ++generation
        val products = supportIds.map {
            QueryProductDetailsParams.Product.newBuilder().setProductId(it).setProductType(INAPP).build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        client.queryProductDetailsAsync(params) { result, details ->
            main.post {
                if (request != generation) return@post
                if (result.responseCode != Code.OK) {
                    fetchPrices = true
                    handleError(result.responseCode)
                    return@post
                }
                catalog = details.productDetailsList.associateBy { it.productId }
                val prices = supportIds.mapNotNull { id ->
                    catalog[id]?.oneTimePurchaseOfferDetailsList?.firstOrNull()?.let { id to it.formattedPrice }
                }.toMap()
                ui = ui.copy(loading = false, prices = prices)
            }
        }
    }

    override fun buy(activity: Activity, id: String) {
        if (ui.busy || ui.pendingPurchase || id !in ui.prices) return
        if (!client.isReady) return handleError(Code.SERVICE_DISCONNECTED)
        val product = catalog[id] ?: return
        val offer = product.oneTimePurchaseOfferDetailsList?.firstOrNull() ?: return
        val item = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(product)
        offer.offerToken?.let { item.setOfferToken(it) }
        val flow = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(item.build())).build()
        checkoutGeneration++
        ui = ui.copy(busy = true, notice = null)
        val result = client.launchBillingFlow(activity, flow)
        SupportReminders.checkoutActive = result.responseCode == Code.OK
        if (result.responseCode != Code.OK) handleError(result.responseCode)
    }

    private fun handleError(code: Int) {
        var notice = failure(code)
        if (notice == Notice.Retrying && !scheduled) {
            val delay = retryDelay(attempt++)
            if (delay == null) notice = Notice.Failed
            else {
                scheduled = true
                main.postDelayed(retry, delay)
            }
        }
        ui = ui.copy(loading = false, busy = consuming.isNotEmpty(), notice = notice)
        if (notice == Notice.Owned) recover()
    }
}
