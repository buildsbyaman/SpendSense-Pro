package com.buildsbyaman.spendsense.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import com.buildsbyaman.spendsense.preferences.commitChanges
import android.content.Intent
import android.net.Uri
import com.buildsbyaman.spendsense.finance.TransactionType
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.buildsbyaman.spendsense.MainActivity
import com.buildsbyaman.spendsense.R
import com.buildsbyaman.spendsense.finance.BudgetProgress
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.budgetReport
import com.buildsbyaman.spendsense.finance.LedgerStore
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.platform.AppEntry
import com.buildsbyaman.spendsense.preferences.ProfilePreferences
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal enum class FinancialAlert(val id: Int, val label: String, val message: String, val entry: AppEntry) {
    Budget(4211, "Budget limit reached", "A budget has reached its spending limit.", AppEntry.Budgets),
    Subscription(4212, "Upcoming subscription", "A scheduled payment is due tomorrow.", AppEntry.Subscriptions),
    Recurring(4213, "Recurring payment due", "Review today’s recurring payment and log it in your ledger.", AppEntry.Expense),
    CardBill(4214, "Card bill date", "A card statement bill date is coming up.", AppEntry.Wallets),
    CardDue(4215, "Card payment due", "A card payment due date is coming up.", AppEntry.Wallets);

    fun channel(style: ReminderAlertStyle) = "spendsense_finance_${name.lowercase(Locale.ROOT)}_${style.name.lowercase(Locale.ROOT)}"
}

internal fun ensureFinancialAlertChannels(manager: NotificationManager) {
    FinancialAlert.entries.forEach { alert ->
        ReminderAlertStyle.entries.forEach { style ->
            val quiet = style == ReminderAlertStyle.Silent
            manager.createNotificationChannel(NotificationChannel(
                alert.channel(style),
                if (quiet) "${alert.label} (silent)" else alert.label,
                if (quiet) NotificationManager.IMPORTANCE_LOW else NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                if (quiet) {
                    setSound(null, null)
                    enableVibration(false)
                }
            })
        }
    }
}

internal fun ReminderSettings.hasLedgerAlerts() =
    budgetAlerts || subscriptionAlerts || cardBillAlerts || cardDueAlerts

internal fun ReminderSettings.hasFinancialAlerts() = hasLedgerAlerts() || transactionReminders.any { it.enabled }

internal const val TRANSACTION_REMINDER_TAG = "transaction-reminder:"
internal const val CARD_BILL_ALERT_TAG = "card-bill:"
internal const val CARD_DUE_ALERT_TAG = "card-due:"

internal data class CardBillingAlertPayload(
    val alert: FinancialAlert,
    val wallet: Wallet,
    val occurrenceDate: LocalDate,
    val daysBefore: Int,
    val tag: String,
    val deliveryKey: String,
    val title: String,
    val body: String,
)

internal fun nextMonthlyDayOccurrence(dayOfMonth: Int, onOrAfter: LocalDate): LocalDate {
    val safeDay = dayOfMonth.coerceIn(1, 31)
    val month = YearMonth.from(onOrAfter)
    val candidate = month.atDay(minOf(safeDay, month.lengthOfMonth()))
    return if (candidate >= onOrAfter) candidate else month.plusMonths(1).let {
        it.atDay(minOf(safeDay, it.lengthOfMonth()))
    }
}

internal fun cardBillingAlertsDue(
    ledger: Ledger,
    settings: ReminderSettings,
    today: LocalDate,
    locale: Locale = Locale.getDefault(),
): List<CardBillingAlertPayload> {
    if (!settings.enabled || (!settings.cardBillAlerts && !settings.cardDueAlerts)) return emptyList()
    val billLeadDays = settings.cardBillDaysBefore.coerceIn(1, 14)
    val dueLeadDays = settings.cardDueDaysBefore.coerceIn(1, 14)
    val billTargetDate = today.plusDays(billLeadDays.toLong())
    val dueTargetDate = today.plusDays(dueLeadDays.toLong())
    val dateFormatter = DateTimeFormatter.ofPattern("d MMM", locale)
    val billWhenLabel = if (billLeadDays == 1) "tomorrow" else "in $billLeadDays days"
    val dueWhenLabel = if (dueLeadDays == 1) "tomorrow" else "in $dueLeadDays days"
    val billDateLabel = billTargetDate.format(dateFormatter)
    val dueDateLabel = dueTargetDate.format(dateFormatter)

    return buildList {
        ledger.wallets
            .asSequence()
            .filter { it.type == WalletType.Card }
            .forEach { wallet ->
                val endingSuffix = wallet.numberEnding?.let { " (•••• $it)" }.orEmpty()
                if (settings.cardBillAlerts) {
                    wallet.statementDay?.let { statementDay ->
                        if (nextMonthlyDayOccurrence(statementDay, today) == billTargetDate) {
                            add(
                                CardBillingAlertPayload(
                                    alert = FinancialAlert.CardBill,
                                    wallet = wallet,
                                    occurrenceDate = billTargetDate,
                                    daysBefore = billLeadDays,
                                    tag = "$CARD_BILL_ALERT_TAG${wallet.id}",
                                    deliveryKey = billTargetDate.toString(),
                                    title = "${wallet.name} · Bill date",
                                    body = "Bill date$endingSuffix is $billWhenLabel ($billDateLabel).",
                                )
                            )
                        }
                    }
                }
                if (settings.cardDueAlerts) {
                    wallet.paymentDueDay?.let { dueDay ->
                        if (nextMonthlyDayOccurrence(dueDay, today) == dueTargetDate) {
                            add(
                                CardBillingAlertPayload(
                                    alert = FinancialAlert.CardDue,
                                    wallet = wallet,
                                    occurrenceDate = dueTargetDate,
                                    daysBefore = dueLeadDays,
                                    tag = "$CARD_DUE_ALERT_TAG${wallet.id}",
                                    deliveryKey = dueTargetDate.toString(),
                                    title = "${wallet.name} · Due date",
                                    body = "Payment due date$endingSuffix is $dueWhenLabel ($dueDateLabel).",
                                )
                            )
                        }
                    }
                }
            }
    }
}

internal fun deliverTransactionReminders(
    context: Context,
    settings: ReminderSettings,
    date: java.time.LocalDate,
) {
    if (!settings.enabled || !hasNotificationPermission(context)) return
    settings.transactionReminders.filter { it.occursOn(date) }.forEach { reminder ->
        val entry = when (reminder.type) {
            TransactionType.Expense -> AppEntry.Expense
            TransactionType.Income -> AppEntry.Income
            TransactionType.Transfer -> AppEntry.Transfer
        }
        val tag = TRANSACTION_REMINDER_TAG + reminder.id
        deliverOnce(context, tag, date.toString()) {
            postFinancialAlert(
                context, settings, FinancialAlert.Recurring, entry = entry, tag = tag,
                title = reminder.label, body = "Open SpendSense Pro to record this ${reminder.type.name.lowercase(Locale.ROOT)}.",
            )
        }
    }
}

internal fun financialAlertKeys(
    ledger: Ledger,
    settings: ReminderSettings,
    now: ZonedDateTime,
    budgetProgress: List<BudgetProgress>? = null,
): Map<FinancialAlert, String> {
    if (!settings.enabled) return emptyMap()
    val today = now.toLocalDate()
    return buildMap {
        if (settings.budgetAlerts) {
            val month = ledger.reportingMonth(today)
            val ids = (budgetProgress ?: ledger.budgetProgressForMonth(month, now.zone))
                .filter { it.spent >= it.budget.amount }.map { it.budget.id }.sorted()
            if (ids.isNotEmpty()) put(FinancialAlert.Budget, "$month:${ids.joinToString(",")}")
        }
        if (settings.subscriptionAlerts) {
            val subscriptionLeadDays = settings.subscriptionDaysBefore.coerceIn(1, 14)
            val subscriptionTarget = today.plusDays(subscriptionLeadDays.toLong())
            // A weekly plan can have earlier bills within the selected lead time.
            if (ledger.subscriptions.any { it.nextBillingDate(subscriptionTarget) == subscriptionTarget }) {
                put(FinancialAlert.Subscription, subscriptionTarget.toString())
            }
        }
    }
}

internal suspend fun deliverFinancialAlerts(context: Context, settings: ReminderSettings, now: ZonedDateTime) {
    if (!settings.hasLedgerAlerts() || !hasNotificationPermission(context)) return
    val store = LedgerStore.get(context)
    val ledger = store.loadReminderPlans().copy(monthStartDay = ProfilePreferences.loadSettings(context).monthStartDay)
    val month = ledger.reportingMonth(now.toLocalDate())
    val budgets = if (settings.budgetAlerts) store.budgetReport(ledger, month, month, now.zone).currentMonth else emptyList()
    val active = financialAlertKeys(ledger, settings, now, budgets)
    active.forEach { (alert, key) ->
        val body = if (alert == FinancialAlert.Subscription) {
            val leadDays = settings.subscriptionDaysBefore.coerceIn(1, 14)
            val whenText = if (leadDays == 1) "tomorrow" else "in $leadDays days"
            "A scheduled payment is due $whenText."
        } else {
            alert.message
        }
        deliverOnce(context, alert.name, key) {
            postFinancialAlert(context, settings, alert, body = body)
        }
    }
    cardBillingAlertsDue(ledger, settings, now.toLocalDate()).forEach { cardAlert ->
        deliverOnce(context, cardAlert.tag, cardAlert.deliveryKey) {
            postFinancialAlert(
                context = context,
                settings = settings,
                alert = cardAlert.alert,
                tag = cardAlert.tag,
                title = cardAlert.title,
                body = cardAlert.body,
                requestCode = cardAlert.tag.hashCode(),
            )
        }
    }
}

private const val DELIVERY_PREFS = "local_alert_delivery"

internal fun resetReminderDelivery(context: Context, durable: Boolean = false) {
    synchronized(FinancialAlert::class.java) {
        val editor = context.getSharedPreferences(DELIVERY_PREFS, Context.MODE_PRIVATE).edit().clear()
        if (durable) {
            check(editor.commit()) { "Couldn’t clear previous reminder delivery history." }
        } else {
            editor.apply()
        }
    }
}

internal fun deliverOnce(context: Context, kind: String, key: String, post: () -> Boolean) {
    synchronized(FinancialAlert::class.java) {
        val prefs = context.getSharedPreferences(DELIVERY_PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(kind, null) != key && post()) {
            if (!prefs.commitChanges { putString(kind, key) }) {
                Log.w("SpendSenseAlerts", "Could not save notification delivery marker")
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun postFinancialAlert(
    context: Context,
    settings: ReminderSettings,
    alert: FinancialAlert,
    entry: AppEntry = alert.entry,
    tag: String? = null,
    title: String = alert.label,
    body: String = alert.message,
    requestCode: Int = alert.id,
): Boolean {
    if (!hasNotificationPermission(context)) return false
    if (!ensureReminderChannels(context)) return false
    val notificationManager = context.getSystemService(NotificationManager::class.java) ?: return false
    val channel = alert.channel(settings.alertStyle)
    if (notificationManager.getNotificationChannel(channel)?.importance == NotificationManager.IMPORTANCE_NONE) return false
    val tap = Intent(context, MainActivity::class.java).apply {
        action = entry.action
        if (tag != null) data = Uri.Builder().scheme("spendsense").authority("reminder").appendPath(tag).build()
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val target = PendingIntent.getActivity(context, requestCode, tap, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    val notification = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(title)
        .setContentText(body)
        .setContentIntent(target)
        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        .setOnlyAlertOnce(true)
        .setAutoCancel(true)
        .build()
    NotificationManagerCompat.from(context).notify(tag, alert.id, notification)
    return true
}
