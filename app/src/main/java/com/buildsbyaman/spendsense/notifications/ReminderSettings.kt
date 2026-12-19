package com.buildsbyaman.spendsense.notifications

import android.content.Context
import androidx.core.content.edit
import com.buildsbyaman.spendsense.preferences.commitChanges
import com.buildsbyaman.spendsense.finance.TransactionReminder
import com.buildsbyaman.spendsense.finance.readTransactionReminders
import com.buildsbyaman.spendsense.finance.toReminderJson
import org.json.JSONArray
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

internal enum class ReminderType(
    val label: String,
    val subtitle: String,
    val notificationTitle: String,
    val notificationBody: String,
) {
    ExpenseCheckIn(
        label = "Expense check-in",
        subtitle = "Quick reminder to log today’s spending",
        notificationTitle = "Log today’s expenses",
        notificationBody = "Take a quick moment to record your spending in SpendSense Pro.",
    ),
    DailyWrapUp(
        label = "Daily wrap-up",
        subtitle = "Record expenses, income, and transfers",
        notificationTitle = "Wrap up your ledger",
        notificationBody = "Add today’s expenses, income, or transfers so your balances stay current.",
    ),
    BillsAndSpending(
        label = "Bills & spending",
        subtitle = "Review daily spending and upcoming bills",
        notificationTitle = "Check spending & bills",
        notificationBody = "Review today’s spending and stay ahead of card or bill payments.",
    ),
}

internal enum class ReminderFrequency(
    val label: String,
    val subtitle: String,
) {
    Daily("Daily", "Every day"),
    Weekdays("Weekdays", "Mon – Fri"),
    Weekends("Weekends", "Sat – Sun"),
    Weekly("Weekly", "Once a week"),
}

internal enum class ReminderAlertStyle(
    val label: String,
    val subtitle: String,
    val channelId: String,
) {
    Standard(
        label = "Sound & banner",
        subtitle = "Plays sound and pops up on screen",
        channelId = "spendsense_reminders_alert",
    ),
    Silent(
        label = "Silent",
        subtitle = "Appears quietly in your notification shade",
        channelId = "spendsense_reminders_silent",
    ),
}

internal data class ReminderSettings(
    val enabled: Boolean = false,
    val hour: Int = 20,
    val minute: Int = 0,
    val type: ReminderType = ReminderType.ExpenseCheckIn,
    val frequency: ReminderFrequency = ReminderFrequency.Daily,
    val weeklyDay: DayOfWeek = DayOfWeek.SUNDAY,
    val alertStyle: ReminderAlertStyle = ReminderAlertStyle.Standard,
    val skipIfLoggedToday: Boolean = false,
    val expenseCheckIn: Boolean = true,
    val budgetAlerts: Boolean = false,
    val subscriptionAlerts: Boolean = false,
    val cardBillAlerts: Boolean = false,
    val cardDueAlerts: Boolean = false,
    val cardBillDaysBefore: Int = 1,
    val cardDueDaysBefore: Int = 1,
    val subscriptionDaysBefore: Int = 1,
    val transactionReminders: List<TransactionReminder> = emptyList(),
) {
    fun normalized(): ReminderSettings = copy(
        hour = hour.coerceIn(0, 23),
        minute = minute.coerceIn(0, 59),
        cardBillDaysBefore = cardBillDaysBefore.coerceIn(1, 14),
        cardDueDaysBefore = cardDueDaysBefore.coerceIn(1, 14),
        subscriptionDaysBefore = subscriptionDaysBefore.coerceIn(1, 14),
    )

    fun matchesDay(dayOfWeek: DayOfWeek): Boolean = when (frequency) {
        ReminderFrequency.Daily -> true
        ReminderFrequency.Weekdays -> dayOfWeek in DayOfWeek.MONDAY..DayOfWeek.FRIDAY
        ReminderFrequency.Weekends -> dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY
        ReminderFrequency.Weekly -> dayOfWeek == weeklyDay
    }

    fun nextTriggerAt(now: ZonedDateTime): ZonedDateTime {
        val safe = normalized()
        var candidateDate = now.toLocalDate()
        val todayCandidate = candidateDate.atTime(safe.hour, safe.minute).atZone(now.zone)
        if (!todayCandidate.isAfter(now)) {
            candidateDate = candidateDate.plusDays(1)
        }
        repeat(8) { offset ->
            val date = candidateDate.plusDays(offset.toLong())
            if (safe.matchesDay(date.dayOfWeek)) {
                return date.atTime(safe.hour, safe.minute).atZone(now.zone)
            }
        }
        return candidateDate.atTime(safe.hour, safe.minute).atZone(now.zone)
    }

    fun formattedTime(locale: Locale = Locale.getDefault()): String {
        val safe = normalized()
        val localTime = java.time.LocalTime.of(safe.hour, safe.minute)
        return localTime.format(DateTimeFormatter.ofPattern("h:mm a", locale))
    }

    fun cadenceSummary(locale: Locale = Locale.getDefault()): String = when (frequency) {
        ReminderFrequency.Daily -> "Every day"
        ReminderFrequency.Weekdays -> "Weekdays"
        ReminderFrequency.Weekends -> "Weekends"
        ReminderFrequency.Weekly -> "Every ${weeklyDay.getDisplayName(TextStyle.FULL, locale)}"
    }

    fun shortSummary(locale: Locale = Locale.getDefault()): String =
        if (!enabled) "Off" else "${formattedTime(locale)} · ${frequency.label}"
}

internal object ReminderPreferences {
    private const val PREFS_NAME = "reminders"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_HOUR = "hour"
    private const val KEY_MINUTE = "minute"
    private const val KEY_TYPE = "type"
    private const val KEY_FREQUENCY = "frequency"
    private const val KEY_WEEKLY_DAY = "weekly_day"
    private const val KEY_ALERT_STYLE = "alert_style"
    private const val KEY_SKIP_IF_LOGGED = "skip_if_logged"
    private const val KEY_CARD_BILL_ALERTS = "cardBillAlerts"
    private const val KEY_CARD_DUE_ALERTS = "cardDueAlerts"
    private const val KEY_CARD_BILL_DAYS_BEFORE = "cardBillDaysBefore"
    private const val KEY_CARD_DUE_DAYS_BEFORE = "cardDueDaysBefore"
    private const val KEY_SUBSCRIPTION_DAYS_BEFORE = "subscriptionDaysBefore"

    fun load(context: Context): ReminderSettings {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val type = ReminderType.entries.firstOrNull { it.name == prefs.getString(KEY_TYPE, null) }
            ?: ReminderType.ExpenseCheckIn
        val frequency = ReminderFrequency.entries.firstOrNull { it.name == prefs.getString(KEY_FREQUENCY, null) }
            ?: ReminderFrequency.Daily
        val weeklyDay = DayOfWeek.entries.firstOrNull { it.name == prefs.getString(KEY_WEEKLY_DAY, null) }
            ?: DayOfWeek.SUNDAY
        val alertStyle = ReminderAlertStyle.entries.firstOrNull { it.name == prefs.getString(KEY_ALERT_STYLE, null) }
            ?: ReminderAlertStyle.Standard
        val legacyCardDays = prefs.getInt("cardReminderDaysBefore", 1).coerceIn(1, 14)

        return ReminderSettings(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            hour = prefs.getInt(KEY_HOUR, 20).coerceIn(0, 23),
            minute = prefs.getInt(KEY_MINUTE, 0).coerceIn(0, 59),
            type = type,
            frequency = frequency,
            weeklyDay = weeklyDay,
            alertStyle = alertStyle,
            skipIfLoggedToday = prefs.getBoolean(KEY_SKIP_IF_LOGGED, false),
            expenseCheckIn = prefs.getBoolean("expenseCheckIn", true),
            budgetAlerts = prefs.getBoolean("budgetAlerts", false),
            subscriptionAlerts = prefs.getBoolean("subscriptionAlerts", false),
            cardBillAlerts = prefs.getBoolean(KEY_CARD_BILL_ALERTS, false),
            cardDueAlerts = prefs.getBoolean(KEY_CARD_DUE_ALERTS, false),
            cardBillDaysBefore = prefs.getInt(KEY_CARD_BILL_DAYS_BEFORE, legacyCardDays).coerceIn(1, 14),
            cardDueDaysBefore = prefs.getInt(KEY_CARD_DUE_DAYS_BEFORE, legacyCardDays).coerceIn(1, 14),
            subscriptionDaysBefore = prefs.getInt(KEY_SUBSCRIPTION_DAYS_BEFORE, 1).coerceIn(1, 14),
            transactionReminders = prefs.getString("transactionReminders", null)?.let {
                readTransactionReminders(JSONArray(it))
            }.orEmpty(),
        )
    }

    fun save(context: Context, settings: ReminderSettings, durable: Boolean = false) {
        val safe = settings.normalized()
        val resetDelivery = durable || load(context) != safe
        val editor = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        with(editor) {
            putBoolean(KEY_ENABLED, safe.enabled)
            putInt(KEY_HOUR, safe.hour)
            putInt(KEY_MINUTE, safe.minute)
            putString(KEY_TYPE, safe.type.name)
            putString(KEY_FREQUENCY, safe.frequency.name)
            putString(KEY_WEEKLY_DAY, safe.weeklyDay.name)
            putString(KEY_ALERT_STYLE, safe.alertStyle.name)
            putBoolean(KEY_SKIP_IF_LOGGED, safe.skipIfLoggedToday)
            putBoolean("expenseCheckIn", safe.expenseCheckIn)
            putBoolean("budgetAlerts", safe.budgetAlerts)
            putBoolean("subscriptionAlerts", safe.subscriptionAlerts)
            putBoolean(KEY_CARD_BILL_ALERTS, safe.cardBillAlerts)
            putBoolean(KEY_CARD_DUE_ALERTS, safe.cardDueAlerts)
            putInt(KEY_CARD_BILL_DAYS_BEFORE, safe.cardBillDaysBefore)
            putInt(KEY_CARD_DUE_DAYS_BEFORE, safe.cardDueDaysBefore)
            putInt(KEY_SUBSCRIPTION_DAYS_BEFORE, safe.subscriptionDaysBefore)
            putString("transactionReminders", safe.transactionReminders.toReminderJson().toString())
        }
        if (durable) {
            check(editor.commit()) { "Couldn’t save restored reminder settings." }
        } else {
            editor.apply()
        }
        if (resetDelivery) resetReminderDelivery(context.applicationContext, durable)
    }

    fun clear(context: Context, durable: Boolean = false) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (durable) {
            check(prefs.commitChanges { clear() }) { "Couldn’t clear reminder settings." }
        } else {
            prefs.edit { clear() }
        }
        resetReminderDelivery(context.applicationContext, durable)
    }
}

internal fun ReminderSettings.nextAlarmAt(now: ZonedDateTime): ZonedDateTime? {
    if (!enabled) return null
    val safe = normalized()
    val time = java.time.LocalTime.of(safe.hour, safe.minute)
    val today = now.toLocalDate()
    val firstCandidate = if (today.atTime(time).atZone(now.zone).isAfter(now)) today else today.plusDays(1)
    val personal = safe.transactionReminders.mapNotNull { it.nextOccurrenceOnOrAfter(firstCandidate) }
        .minOrNull()?.atTime(time)?.atZone(now.zone)
    val ledger = if (safe.hasLedgerAlerts()) safe.copy(frequency = ReminderFrequency.Daily).nextTriggerAt(now)
        else if (safe.expenseCheckIn) safe.nextTriggerAt(now) else null
    return listOfNotNull(personal, ledger).minOrNull()
}
