package com.buildsbyaman.spendsense.finance

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

internal const val MaxTransactionReminders = 24

internal enum class TransactionReminderCadence(val label: String) {
    Daily("Daily"), Weekly("Weekly"), Monthly("Monthly"), Yearly("Yearly"),
}

internal data class TransactionReminder(
    val id: String,
    val label: String,
    val type: TransactionType,
    val firstDate: LocalDate,
    val cadence: TransactionReminderCadence,
    val enabled: Boolean = true,
) {
    init {
        require(UUID.fromString(id).toString() == id)
        require(label.isNotBlank() && label.trim() == label && label.length <= 60)
        require(firstDate.year in 1970..2100)
    }

    fun nextOccurrenceOnOrAfter(date: LocalDate): LocalDate? {
        if (!enabled) return null
        val anchor = maxOf(date, firstDate)
        return when (cadence) {
            TransactionReminderCadence.Daily -> anchor
            TransactionReminderCadence.Weekly -> anchor.plusDays((7 - ChronoUnit.DAYS.between(firstDate, anchor) % 7) % 7)
            TransactionReminderCadence.Monthly -> {
                val month = java.time.YearMonth.from(anchor)
                val candidate = month.atDay(minOf(firstDate.dayOfMonth, month.lengthOfMonth()))
                if (candidate >= anchor) candidate else month.plusMonths(1).let {
                    it.atDay(minOf(firstDate.dayOfMonth, it.lengthOfMonth()))
                }
            }
            TransactionReminderCadence.Yearly -> {
                fun occurrence(year: Int): LocalDate = java.time.YearMonth.of(year, firstDate.month).let {
                    it.atDay(minOf(firstDate.dayOfMonth, it.lengthOfMonth()))
                }
                occurrence(anchor.year).takeIf { it >= anchor } ?: occurrence(anchor.year + 1)
            }
        }
    }

    fun occursOn(date: LocalDate): Boolean {
        if (!enabled || date < firstDate) return false
        return when (cadence) {
            TransactionReminderCadence.Daily -> true
            TransactionReminderCadence.Weekly -> ChronoUnit.DAYS.between(firstDate, date) % 7 == 0L
            TransactionReminderCadence.Monthly -> date.dayOfMonth == minOf(firstDate.dayOfMonth, date.lengthOfMonth())
            TransactionReminderCadence.Yearly -> date.month == firstDate.month &&
                date.dayOfMonth == minOf(firstDate.dayOfMonth, date.lengthOfMonth())
        }
    }
}

internal fun List<TransactionReminder>.toReminderJson(): JSONArray = JSONArray().also { array ->
    require(size <= MaxTransactionReminders && distinctBy { it.id }.size == size)
    for (reminder in this) array.put(JSONObject().apply {
        put("id", reminder.id)
        put("label", reminder.label)
        put("type", reminder.type.name)
        put("firstDate", reminder.firstDate.toString())
        put("cadence", reminder.cadence.name)
        put("enabled", reminder.enabled)
    })
}

internal fun readTransactionReminders(array: JSONArray?): List<TransactionReminder> {
    if (array == null) return emptyList()
    require(array.length() <= MaxTransactionReminders)
    return List(array.length()) { index ->
        val item = array.getJSONObject(index)
        TransactionReminder(
            id = item.getString("id"),
            label = item.getString("label"),
            type = TransactionType.valueOf(item.getString("type")),
            firstDate = LocalDate.parse(item.getString("firstDate")),
            cadence = TransactionReminderCadence.valueOf(item.getString("cadence")),
            enabled = item.getBoolean("enabled"),
        )
    }.also { require(it.distinctBy(TransactionReminder::id).size == it.size) }
}
