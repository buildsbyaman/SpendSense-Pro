package com.buildsbyaman.spendsense.ui.home

import com.buildsbyaman.spendsense.platform.DisplayRefreshRateMode
import com.buildsbyaman.spendsense.platform.chooseRefreshRateHz
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DisplayRefreshRateTest {
    @Test
    fun chooseRefreshRateHzHandles60HzOnlyPanel() {
        val rates = listOf(60.0f)
        assertNull(chooseRefreshRateHz(rates, DisplayRefreshRateMode.Hz90))
        assertNull(chooseRefreshRateHz(rates, DisplayRefreshRateMode.Hz120))
        assertNull(chooseRefreshRateHz(rates, DisplayRefreshRateMode.System))
    }

    @Test
    fun chooseRefreshRateHzHandles60And90HzPanel() {
        val rates = listOf(60.0f, 90.0f)
        assertEquals(90.0f, chooseRefreshRateHz(rates, DisplayRefreshRateMode.Hz90))
        assertEquals(90.0f, chooseRefreshRateHz(rates, DisplayRefreshRateMode.Hz120))
        assertNull(chooseRefreshRateHz(rates, DisplayRefreshRateMode.System))
    }

    @Test
    fun chooseRefreshRateHzHandles60And120HzLtpoPanelWithout90Hz() {
        val rates = listOf(60.0f, 120.0f)
        // Avoid dropping down to 60 Hz when 90 Hz is selected on a 60/120 LTPO panel.
        assertEquals(120.0f, chooseRefreshRateHz(rates, DisplayRefreshRateMode.Hz90))
        assertEquals(120.0f, chooseRefreshRateHz(rates, DisplayRefreshRateMode.Hz120))
        assertNull(chooseRefreshRateHz(rates, DisplayRefreshRateMode.System))
    }

    @Test
    fun chooseRefreshRateHzHandles60And90And120HzPanel() {
        val rates = listOf(60.0f, 90.02f, 120.0f)
        assertEquals(90.02f, chooseRefreshRateHz(rates, DisplayRefreshRateMode.Hz90))
        assertEquals(120.0f, chooseRefreshRateHz(rates, DisplayRefreshRateMode.Hz120))
        assertNull(chooseRefreshRateHz(rates, DisplayRefreshRateMode.System))
    }

    @Test
    fun fromStorageDefaultsTo90HzWhenMissingOrInvalid() {
        assertEquals(DisplayRefreshRateMode.Hz90, DisplayRefreshRateMode.fromStorage(null))
        assertEquals(DisplayRefreshRateMode.Hz90, DisplayRefreshRateMode.fromStorage("UNKNOWN"))
        assertEquals(DisplayRefreshRateMode.Hz120, DisplayRefreshRateMode.fromStorage("Hz120"))
        assertEquals(DisplayRefreshRateMode.System, DisplayRefreshRateMode.fromStorage("System"))
    }
}
