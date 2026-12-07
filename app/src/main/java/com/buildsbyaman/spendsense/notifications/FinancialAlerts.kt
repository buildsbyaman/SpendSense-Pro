package com.buildsbyaman.spendsense.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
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
import com.buildsbyaman.spendsense.platform.AppEntry
import com.buildsbyaman.spendsense.preferences.ProfilePreferences
import java.time.ZonedDateTime

internal enum class FinancialAlert(val id: Int, val label: String, val message: String, val entry: AppEntry) {
    Budget(4211, "Budget limit reached", "A budget has reached its spending limit.", AppEntry.Budgets),
    Subscription(4212, "Upcoming subscription", "A scheduled payment is due tomorrow.", AppEntry.Subscriptions),
    Recurring(4213, "Recurring payment due", "Review today’s recurring payment and log it in your ledger.", AppEntry.Expense);

    fun channel(style: ReminderAlertStyle) = "spendsense_finance_${name.lowercase(java.util.Locale.ROOT)}_${style.name.lowercase(java.util.Locale.ROOT)}"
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

internal fun ReminderSettings.hasLedgerAlerts() = budgetAlerts || subscriptionAlerts || recurringAlerts

internal fun ReminderSettings.hasFinancialAlerts() = hasLedgerAlerts() || transactionReminders.any { it.enabled }

internal const val TRANSACTION_REMINDER_TAG = "transaction-reminder:"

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
                title = reminder.label, body = "Open SpendSense Pro to record this ${reminder.type.name.lowercase(java.util.Locale.ROOT)}.",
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
        val dates = if (settings.subscriptionAlerts || settings.recurringAlerts) {
            ledger.subscriptions.mapNotNull { it.nextBillingDate(today) }.toSet()
        } else emptySet()
        val tomorrow = today.plusDays(1)
        if (settings.subscriptionAlerts && tomorrow in dates) put(FinancialAlert.Subscription, tomorrow.toString())
        if (settings.recurringAlerts && today in dates) put(FinancialAlert.Recurring, today.toString())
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
        deliverOnce(context, alert.name, key) { postFinancialAlert(context, settings, alert) }
    }
}

internal fun deliverOnce(context: Context, kind: String, key: String, post: () -> Boolean) {
    synchronized(FinancialAlert::class.java) {
        val prefs = context.getSharedPreferences("local_alert_delivery", Context.MODE_PRIVATE)
        if (prefs.getString(kind, null) != key && post()) {
            if (!prefs.edit().putString(kind, key).commit()) Log.w("SpendSenseAlerts", "Could not save notification delivery marker")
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
): Boolean {
    if (!hasNotificationPermission(context)) return false
    ensureReminderChannels(context)
    val notificationManager = context.getSystemService(NotificationManager::class.java) ?: return false
    val channel = alert.channel(settings.alertStyle)
    if (notificationManager.getNotificationChannel(channel)?.importance == NotificationManager.IMPORTANCE_NONE) return false
    val tap = Intent(context, MainActivity::class.java).apply {
        action = entry.action
        if (tag != null) data = Uri.Builder().scheme("spendsense").authority("reminder").appendPath(tag).build()
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val target = PendingIntent.getActivity(context, alert.id, tap, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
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
