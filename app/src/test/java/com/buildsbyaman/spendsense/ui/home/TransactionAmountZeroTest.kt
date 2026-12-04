package com.buildsbyaman.spendsense.ui.home

import com.buildsbyaman.spendsense.ui.components.shouldCollapseAmountZero
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionAmountZeroTest {
    @Test
    fun allZeroAmountsCollapse() {
        assertTrue(shouldCollapseAmountZero("100", "00", fractionDigits = 2))
        assertTrue(shouldCollapseAmountZero("0.0", "0.00", fractionDigits = 2))
        assertTrue(shouldCollapseAmountZero("0.05", "0.0", fractionDigits = 2))
        assertTrue(shouldCollapseAmountZero("1", "", fractionDigits = 0))
    }

    @Test
    fun decimalEntryRetainsRoomForNonzeroDigits() {
        assertFalse(shouldCollapseAmountZero("0", "0.", fractionDigits = 2))
        assertFalse(shouldCollapseAmountZero("0.", "0.0", fractionDigits = 2))
        assertFalse(shouldCollapseAmountZero("0.0", "0.05", fractionDigits = 2))
        assertFalse(shouldCollapseAmountZero("0.0", "0.00", fractionDigits = 3))
    }
}
