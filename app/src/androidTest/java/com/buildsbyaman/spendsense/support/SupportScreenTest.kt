package com.buildsbyaman.spendsense.support

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class SupportScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun returningQuicklyFromAnotherScreenDoesNotAdvanceSupportOpening() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("support_reminders", android.content.Context.MODE_PRIVATE)
        SupportReminders.clear(context)
        try {
            prefs.edit().putInt("count", 3).commit()
            SupportReminders.stop()
            SupportReminders.start(context)
            assertFalse(SupportReminders.visible)
            SupportReminders.stop()
            SupportReminders.start(context)
            assertFalse(SupportReminders.visible)
        } finally {
            SupportReminders.clear(context)
            SupportReminders.stop()
        }
    }

    @Test fun reminderOffersDismissalAndSupport() {
        var dismissed = false
        var opened = false
        compose.setContent { ReminderPrompt(true, { opened = true }, { dismissed = true }) }
        compose.onNode(isDialog()).assertExists()
        compose.onNodeWithText("Support SpendSense").assertIsDisplayed().assertHasClickAction()
        compose.onNodeWithText("Maybe later").performClick()
        assertEquals(true, dismissed)
        assertEquals(false, opened)
        compose.onNodeWithText("Support SpendSense").performClick()
        assertEquals(true, opened)
    }

    @Test fun reminderOffersOptOutWithoutOpeningCheckout() {
        var optedOut = false
        var opened = false
        compose.setContent {
            ReminderPrompt(visible = true, onSupport = { opened = true }, onDismiss = {}, onOptOut = { optedOut = true })
        }
        compose.onNodeWithText("Don’t remind me again").performScrollTo().performClick()
        assertEquals(true, optedOut)
        assertEquals(false, opened)
    }

    @Test fun priceOpensMatchingProduct() {
        var selected = ""
        val prices = supportIds.associateWith { "Play price $it" }
        compose.setContent {
            SupportScreen(SupportState(prices, loading = false), { selected = it }, {}, {})
        }
        compose.onNodeWithText("Play price support_medium").performScrollTo().performClick()
        assertEquals("support_medium", selected)
    }

    @Test fun checkoutAndCloseAreReachableAtLargeFontScaleOnCompactScreen() {
        var closed = false
        var selected = ""
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                Box(Modifier.size(width = 320.dp, height = 420.dp)) {
                    val prices = supportIds.associateWith { "Price $it" }
                    SupportScreen(SupportState(prices, loading = false), { selected = it }, {}, { closed = true })
                }
            }
        }
        compose.onNodeWithText("Price support_xlarge").performScrollTo().assertIsDisplayed().performClick()
        assertEquals("support_xlarge", selected)
        compose.onNodeWithText("Close").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(true, closed)
    }

    @Test fun busyDisablesCheckout() {
        compose.setContent {
            SupportScreen(SupportState(mapOf("support_small" to "Play price"), false, true), {}, {}, {})
        }
        compose.onNodeWithText("Play price").assertIsNotEnabled()
    }
}
