package com.buildsbyaman.spendsense.notifications

import com.buildsbyaman.spendsense.finance.TransactionReminder
import com.buildsbyaman.spendsense.finance.TransactionReminderCadence
import com.buildsbyaman.spendsense.finance.TransactionType
import java.time.LocalDate
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionReminderTest {
    private val monthly = TransactionReminder(
        id = "f7c95887-8760-45df-9a99-ec6654b7b2fe",
        label = "Payday",
        type = TransactionType.Income,
        firstDate = LocalDate.parse("2025-01-31"),
        cadence = TransactionReminderCadence.Monthly,
    )

    @Test
    fun monthlyScheduleClampsFebruaryAndReturnsToTheOriginalDay() {
        assertTrue(monthly.occursOn(LocalDate.parse("2025-02-28")))
        assertFalse(monthly.occursOn(LocalDate.parse("2025-03-28")))
        assertEquals(LocalDate.parse("2025-03-31"), monthly.nextOccurrenceOnOrAfter(LocalDate.parse("2025-03-01")))
        assertFalse(monthly.occursOn(LocalDate.parse("2024-12-31")))
    }

    @Test
    fun weeklyAndYearlySchedulesRespectAnchorAndLeapDays() {
        val weekly = monthly.copy(cadence = TransactionReminderCadence.Weekly)
        assertEquals(LocalDate.parse("2025-02-07"), weekly.nextOccurrenceOnOrAfter(LocalDate.parse("2025-02-01")))
        val yearly = monthly.copy(firstDate = LocalDate.parse("2024-02-29"), cadence = TransactionReminderCadence.Yearly)
        assertTrue(yearly.occursOn(LocalDate.parse("2025-02-28")))
        assertTrue(yearly.occursOn(LocalDate.parse("2028-02-29")))
    }

    @Test
    fun customOnlyAlarmSkipsDaysWithoutAnOccurrence() {
        val now = ZonedDateTime.parse("2025-03-01T19:30:00+05:30")
        val settings = ReminderSettings(enabled = true, expenseCheckIn = false, transactionReminders = listOf(monthly))
        assertEquals(ZonedDateTime.parse("2025-03-31T20:00:00+05:30"), settings.nextAlarmAt(now))
        assertNull(settings.copy(enabled = false).nextAlarmAt(now))
        assertNull(settings.copy(transactionReminders = listOf(monthly.copy(enabled = false))).nextAlarmAt(now))
        assertEquals(ZonedDateTime.parse("2025-03-01T20:00:00+05:30"), settings.copy(budgetAlerts = true).nextAlarmAt(now))
    }
}
