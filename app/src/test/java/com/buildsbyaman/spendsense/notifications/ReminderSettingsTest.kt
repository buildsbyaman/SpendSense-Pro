package com.buildsbyaman.spendsense.notifications

import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderSettingsTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    @Test
    fun schedulerReportsFailureInsteadOfPretendingAlarmWasInstalled() {
        assertEquals(ReminderScheduleResult.Failed, attemptReminderSchedule { throw SecurityException() })
        assertEquals(ReminderScheduleResult.Failed, attemptReminderSchedule { throw IllegalStateException() })
        assertEquals(ReminderScheduleResult.NoAlarm, attemptReminderSchedule { ReminderScheduleResult.NoAlarm })
        assertEquals(ReminderScheduleResult.Kept, attemptReminderSchedule { ReminderScheduleResult.Kept })
        assertEquals(ReminderScheduleResult.Scheduled, attemptReminderSchedule { ReminderScheduleResult.Scheduled })
    }


    @Test
    fun dailyReminderSchedulesTodayWhenBeforeTargetTime() {
        val settings = ReminderSettings(
            enabled = true,
            hour = 20,
            minute = 30,
            frequency = ReminderFrequency.Daily,
        )
        val now = ZonedDateTime.of(2026, 12, 2, 18, 15, 0, 0, zone)
        val next = settings.nextTriggerAt(now)

        assertEquals(ZonedDateTime.of(2026, 12, 2, 20, 30, 0, 0, zone), next)
    }

    @Test
    fun dailyReminderAdvancesToTomorrowWhenAtOrAfterTargetTime() {
        val settings = ReminderSettings(
            enabled = true,
            hour = 20,
            minute = 0,
            frequency = ReminderFrequency.Daily,
        )
        val exactNow = ZonedDateTime.of(2026, 12, 2, 20, 0, 0, 0, zone)
        val afterNow = ZonedDateTime.of(2026, 12, 2, 21, 5, 0, 0, zone)

        assertEquals(ZonedDateTime.of(2026, 12, 3, 20, 0, 0, 0, zone), settings.nextTriggerAt(exactNow))
        assertEquals(ZonedDateTime.of(2026, 12, 3, 20, 0, 0, 0, zone), settings.nextTriggerAt(afterNow))
    }

    @Test
    fun weekdayReminderSkipsWeekendAfterFridayEvening() {
        val settings = ReminderSettings(
            enabled = true,
            hour = 19,
            minute = 0,
            frequency = ReminderFrequency.Weekdays,
        )
        // 2026-12-04 is Friday
        val fridayNight = ZonedDateTime.of(2026, 12, 4, 21, 0, 0, 0, zone)
        val next = settings.nextTriggerAt(fridayNight)

        assertEquals(DayOfWeek.MONDAY, next.dayOfWeek)
        assertEquals(ZonedDateTime.of(2026, 12, 7, 19, 0, 0, 0, zone), next)
    }

    @Test
    fun weekendReminderTargetsSaturdayAndSundayOnly() {
        val settings = ReminderSettings(
            enabled = true,
            hour = 10,
            minute = 15,
            frequency = ReminderFrequency.Weekends,
        )
        assertFalse(settings.matchesDay(DayOfWeek.WEDNESDAY))
        assertTrue(settings.matchesDay(DayOfWeek.SATURDAY))
        assertTrue(settings.matchesDay(DayOfWeek.SUNDAY))

        // 2026-12-02 is Wednesday -> next Saturday is 2026-12-05
        val wednesday = ZonedDateTime.of(2026, 12, 2, 9, 0, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2026, 12, 5, 10, 15, 0, 0, zone), settings.nextTriggerAt(wednesday))

        // Sunday after 10:15 -> next Saturday 2026-12-12
        val sundayAfter = ZonedDateTime.of(2026, 12, 6, 11, 0, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2026, 12, 12, 10, 15, 0, 0, zone), settings.nextTriggerAt(sundayAfter))
    }

    @Test
    fun weeklyReminderAdvancesToSameWeekdayNextWeekWhenPassed() {
        val settings = ReminderSettings(
            enabled = true,
            hour = 9,
            minute = 45,
            frequency = ReminderFrequency.Weekly,
            weeklyDay = DayOfWeek.WEDNESDAY,
        )
        // 2026-12-02 is Wednesday
        val beforeSameDay = ZonedDateTime.of(2026, 12, 2, 8, 0, 0, 0, zone)
        val afterSameDay = ZonedDateTime.of(2026, 12, 2, 10, 0, 0, 0, zone)

        assertEquals(ZonedDateTime.of(2026, 12, 2, 9, 45, 0, 0, zone), settings.nextTriggerAt(beforeSameDay))
        assertEquals(ZonedDateTime.of(2026, 12, 9, 9, 45, 0, 0, zone), settings.nextTriggerAt(afterSameDay))
    }

    @Test
    fun normalizationAndSummariesFormatCleanly() {
        val invalid = ReminderSettings(enabled = false, hour = 29, minute = -4)
        val normalized = invalid.normalized()

        assertEquals(23, normalized.hour)
        assertEquals(0, normalized.minute)
        assertEquals("Off", normalized.shortSummary(Locale.US))

        val enabled = normalized.copy(enabled = true, hour = 20, minute = 5, frequency = ReminderFrequency.Weekdays)
        assertEquals("8:05 PM · Weekdays", enabled.shortSummary(Locale.US))
        assertEquals("Weekdays", enabled.cadenceSummary(Locale.US))
    }

    @Test
    fun cardBillingAlertsClampLeadDaysAndScheduleDailyChecks() {
        val clamped = ReminderSettings(
            enabled = true,
            hour = 9,
            minute = 0,
            frequency = ReminderFrequency.Weekly,
            weeklyDay = DayOfWeek.SUNDAY,
            expenseCheckIn = false,
            cardBillAlerts = true,
            cardBillDaysBefore = 40,
            cardDueDaysBefore = 0,
            subscriptionDaysBefore = 20,
        ).normalized()

        assertEquals(14, clamped.cardBillDaysBefore)
        assertEquals(1, clamped.cardDueDaysBefore)
        assertEquals(14, clamped.subscriptionDaysBefore)
        assertTrue(clamped.hasLedgerAlerts())

        // 2026-12-02 is Wednesday; even with Weekly Sunday frequency, card alerts schedule daily.
        val now = ZonedDateTime.of(2026, 12, 2, 8, 0, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2026, 12, 2, 9, 0, 0, 0, zone), clamped.nextAlarmAt(now))
    }
}
