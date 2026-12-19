package com.buildsbyaman.spendsense.support

import org.junit.Assert.*
import org.junit.Test

class ReminderTest {
    @Test fun everyFifthOpeningUntilSupport() {
        var state = ReminderCycle()
        for (opening in 1..15) {
            state = state.open()
            assertEquals(opening % 5 == 0, state.due)
        }
    }

    @Test fun paymentResetsToThirtyEvenWhenReminderIsVisible() {
        var state = ReminderCycle(4).open().supported()
        assertFalse(state.due)
        for (opening in 1..60) {
            state = state.open()
            assertEquals(opening % 30 == 0, state.due)
        }
    }

    @Test fun dismissDoesNotResetSupporterStatus() {
        val due = ReminderCycle(29, true).open()
        val dismissed = due.copy(due = false)
        assertFalse(dismissed.due)
        assertEquals(ReminderCycle(1, true), dismissed.open())
    }
}
