package com.buildsbyaman.spendsense

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.buildsbyaman.spendsense.ui.onboarding.OnboardingFlow
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnboardingPersonalizationTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun personalizationPageReplacesBottomSheetAndSavesName() {
        var savedName: String? = null
        var showingPersonalization = false

        compose.setContent {
            var showPersonalization by remember { mutableStateOf(false) }
            showingPersonalization = showPersonalization
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                OnboardingFlow(
                    showPersonalization = showPersonalization,
                    onGetStarted = { showPersonalization = true },
                    onBackFromPersonalization = { showPersonalization = false },
                    onCompletePersonalization = { name, _ -> savedName = name },
                    onRestore = {},
                )
            }
        }

        compose.onNodeWithContentDescription("Step 1 of 2").assertIsDisplayed()
        compose.onNodeWithText("Let's get started").assertIsDisplayed().performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Let's make it yours.").assertIsDisplayed()
        compose.onNodeWithText("Give your private finance space a personal touch.").assertIsDisplayed()
        compose.onNodeWithText("What should we call you?").assertIsDisplayed()
        compose.onNodeWithText("Used to personalize SpendSense.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Step 2 of 2").assertIsDisplayed()
        compose.onNodeWithText("Your home screen").assertDoesNotExist()
        compose.onNodeWithText("Hello, there").assertDoesNotExist()

        compose.onNode(hasSetTextAction()).assertIsNotFocused()
        compose.onNodeWithText("Continue").assertIsNotEnabled()

        compose.onNode(hasSetTextAction()).performTextInput("   ")
        compose.onNodeWithText("Continue").assertIsNotEnabled()

        compose.onNode(hasSetTextAction()).performTextInput("Aman")
        compose.onNodeWithText("A").assertIsDisplayed()
        compose.onNodeWithText("Continue").assertIsEnabled()

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertFalse(showingPersonalization)
        compose.onNodeWithContentDescription("Step 1 of 2").assertIsDisplayed()
        compose.onNodeWithText("Let's get started").assertIsDisplayed()

        compose.onNodeWithText("Let's get started").performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("  Aman  ")
        compose.onNodeWithText("Continue").assertIsEnabled().performClick()
        assertEquals("Aman", savedName)
    }
}
