package com.buildsbyaman.spendsense.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.buildsbyaman.spendsense.finance.LedgerStore
import java.time.ZonedDateTime
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val relevant = action == ACTION_REMINDER_TRIGGER ||
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        if (!relevant) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = ReminderPreferences.load(appContext)
                if (!settings.enabled) {
                    cancelReminder(appContext)
                    return@launch
                }

                if (action == ACTION_REMINDER_TRIGGER) {
                    val now = ZonedDateTime.now()
                    val today = now.toLocalDate()
                    val scheduled = intent.getLongExtra(EXTRA_SCHEDULED_REMINDER, 0L)
                    val occurrence = if (scheduled > 0L) {
                        java.time.Instant.ofEpochMilli(scheduled).atZone(now.zone).toLocalDate()
                            .takeIf { it <= today && it >= today.minusDays(1) } ?: today
                    } else today
                    try {
                        val store = LedgerStore.get(appContext)
                        deliverTransactionReminders(appContext, settings, occurrence)
                        if (settings.expenseCheckIn && settings.matchesDay(occurrence.dayOfWeek)) {
                            val alreadyLogged = settings.skipIfLoggedToday &&
                                store.hasTransactionOnDate(occurrence, now.zone)
                            if (!alreadyLogged) {
                                deliverOnce(appContext, "check-in", occurrence.toString()) {
                                    showReminderNotification(appContext, settings)
                                }
                            }
                        }
                        store.syncDueSubscriptions(occurrence, now.zone)
                        deliverFinancialAlerts(appContext, settings, now)
                    } catch (error: Exception) {
                        Log.w("SpendSenseAlerts", "Could not check the ledger for local alerts.", error)
                    }
                }

                scheduleReminder(appContext, settings)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
