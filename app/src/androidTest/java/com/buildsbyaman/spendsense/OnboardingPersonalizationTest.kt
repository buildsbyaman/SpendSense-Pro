package com.buildsbyaman.spendsense

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.buildsbyaman.spendsense.finance.LedgerStore
import com.buildsbyaman.spendsense.platform.LocalDisplayRefreshRateMode
import com.buildsbyaman.spendsense.preferences.ProfileSettings
import com.buildsbyaman.spendsense.ui.components.AppPredictiveBackHost
import com.buildsbyaman.spendsense.ui.onboarding.OnboardingFlow
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import java.util.UUID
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

        compose.onNodeWithText("Take Control of\nYour Money").assertIsDisplayed()
        compose.onNodeWithText("Track your spending, monitor your balance — all in one secure place.").assertDoesNotExist()
        compose.onNodeWithContentDescription("Step 1 of 2").assertDoesNotExist()
        compose.onNodeWithText("Get Started").assertIsDisplayed().performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Let's make it yours.").assertIsDisplayed()
        compose.onNodeWithText("Give your private finance space a personal touch.").assertDoesNotExist()
        compose.onNodeWithText("Add photo").assertIsDisplayed()
        compose.onNodeWithText("Optional").assertIsDisplayed()
        compose.onNodeWithText("What should we call you?").assertIsDisplayed()
        compose.onNodeWithText("Your name").assertIsDisplayed()
        compose.onNodeWithText("Used to personalize SpendSense Pro.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Step 2 of 2").assertDoesNotExist()
        compose.onNodeWithText("Your home screen").assertDoesNotExist()
        compose.onNodeWithText("Hello, there").assertDoesNotExist()

        compose.onNode(hasSetTextAction()).assertIsNotFocused()
        compose.onNodeWithText("Continue").assertIsNotEnabled()

        compose.onNode(hasSetTextAction()).performTextInput("   ")
        compose.onNodeWithText("Continue").assertIsNotEnabled()

        compose.onNode(hasSetTextAction()).performTextInput("Aman")
        compose.onNodeWithText("A").assertDoesNotExist()
        compose.onNodeWithText("Continue").assertIsEnabled()

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertFalse(showingPersonalization)
        compose.onNodeWithContentDescription("Step 1 of 2").assertDoesNotExist()
        compose.onNodeWithText("Get Started").assertIsDisplayed()

        compose.onNodeWithText("Get Started").performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("  Aman  ")
        compose.onNodeWithText("Continue").assertIsEnabled().performClick()
        assertEquals("Aman", savedName)
    }

    @Test
    fun cancellingWelcomeRestoreThenCompletingOnboardingOpensHomeInsteadOfRestore() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "onboarding-restore-test-${UUID.randomUUID()}.db"
        val store = LedgerStore(context, databaseName)
        try {
            compose.setContent {
                var profileName by remember { mutableStateOf<String?>(null) }
                var welcomeRestore by remember { mutableStateOf(false) }
                var showProfileSetup by remember { mutableStateOf(false) }
                var settings by remember { mutableStateOf(ProfileSettings()) }

                AppPredictiveBackHost {
                    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                        CompositionLocalProvider(
                            LocalDashboardDark provides false,
                            LocalDisplayRefreshRateMode provides settings.refreshRate,
                        ) {
                            SpendSenseRootHost(
                                ledgerStore = store,
                                profileName = profileName,
                                profileSettings = settings,
                                welcomeRestore = welcomeRestore,
                                showProfileSetup = showProfileSetup,
                                locked = false,
                                lockBusy = false,
                                lockError = null,
                                pendingEntry = null,
                                onUnlock = {},
                                onRename = {
                                    profileName = it
                                    welcomeRestore = false
                                },
                                onStartWelcomeRestore = { welcomeRestore = true },
                                onCancelWelcomeRestore = { welcomeRestore = false },
                                onProfileSettingsChange = { next ->
                                    settings = next
                                    true
                                },
                                onRestoredProfileSettingsChange = { restored -> settings = restored },
                                onAuthenticateAppLock = { _, done -> done(true, null) },
                                onEntryHandled = {},
                                onAllDataDeleted = {
                                    profileName = null
                                    welcomeRestore = false
                                    showProfileSetup = false
                                    settings = ProfileSettings()
                                },
                                onGetStarted = { showProfileSetup = true },
                                onBackFromPersonalization = { showProfileSetup = false },
                                onCompletePersonalization = { newName, avatarFile ->
                                    settings = settings.copy(avatarFile = avatarFile ?: settings.avatarFile)
                                    profileName = newName
                                },
                            )
                        }
                    }
                }
            }

            compose.onNodeWithText("Get Started").assertIsDisplayed()
            compose.onNodeWithText("Already have a backup?", substring = true).performClick()

            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("Restore from backup").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Restore from backup").assertIsDisplayed()

            compose.onNodeWithContentDescription("Back").performClick()
            compose.waitForIdle()
            compose.onNodeWithText("Get Started").assertIsDisplayed()

            compose.onNodeWithText("Get Started").performClick()
            compose.waitForIdle()
            compose.onNode(hasSetTextAction()).performTextInput("Aman")
            compose.onNodeWithText("Continue").assertIsEnabled().performClick()

            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("Hello, Aman").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Hello, Aman").assertIsDisplayed()
            compose.onNodeWithText("Total balance").assertIsDisplayed()
            compose.onNodeWithText("Restore from backup").assertDoesNotExist()
            compose.onNodeWithText("Choose backup").assertDoesNotExist()
        } finally {
            compose.waitForIdle()
            store.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun cancellingWelcomeRestoreViaSystemBackAndUnlockingPreservesHome() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "onboarding-restore-back-test-${UUID.randomUUID()}.db"
        val store = LedgerStore(context, databaseName)
        var setLocked: (Boolean) -> Unit = {}
        try {
            compose.setContent {
                var profileName by remember { mutableStateOf<String?>(null) }
                var welcomeRestore by remember { mutableStateOf(false) }
                var showProfileSetup by remember { mutableStateOf(false) }
                var locked by remember { mutableStateOf(false) }
                var settings by remember { mutableStateOf(ProfileSettings()) }
                setLocked = { locked = it }

                AppPredictiveBackHost {
                    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                        CompositionLocalProvider(
                            LocalDashboardDark provides false,
                            LocalDisplayRefreshRateMode provides settings.refreshRate,
                        ) {
                            SpendSenseRootHost(
                                ledgerStore = store,
                                profileName = profileName,
                                profileSettings = settings,
                                welcomeRestore = welcomeRestore,
                                showProfileSetup = showProfileSetup,
                                locked = locked,
                                lockBusy = false,
                                lockError = null,
                                pendingEntry = null,
                                onUnlock = { locked = false },
                                onRename = {
                                    profileName = it
                                    welcomeRestore = false
                                },
                                onStartWelcomeRestore = { welcomeRestore = true },
                                onCancelWelcomeRestore = { welcomeRestore = false },
                                onProfileSettingsChange = { next ->
                                    settings = next
                                    true
                                },
                                onRestoredProfileSettingsChange = { restored -> settings = restored },
                                onAuthenticateAppLock = { _, done -> done(true, null) },
                                onEntryHandled = {},
                                onAllDataDeleted = {
                                    profileName = null
                                    welcomeRestore = false
                                    showProfileSetup = false
                                    locked = false
                                    settings = ProfileSettings()
                                },
                                onGetStarted = { showProfileSetup = true },
                                onBackFromPersonalization = { showProfileSetup = false },
                                onCompletePersonalization = { newName, avatarFile ->
                                    settings = settings.copy(avatarFile = avatarFile ?: settings.avatarFile)
                                    profileName = newName
                                },
                            )
                        }
                    }
                }
            }

            compose.onNodeWithText("Already have a backup?", substring = true).performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("Restore from backup").fetchSemanticsNodes().isNotEmpty()
            }

            androidx.test.espresso.Espresso.pressBack()
            compose.waitForIdle()
            compose.onNodeWithText("Get Started").assertIsDisplayed().performClick()
            compose.waitForIdle()
            compose.onNode(hasSetTextAction()).performTextInput("Aman")
            compose.onNodeWithText("Continue").assertIsEnabled().performClick()

            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("Hello, Aman").fetchSemanticsNodes().isNotEmpty()
            }

            compose.runOnUiThread { setLocked(true) }
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("Unlock").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Unlock").performClick()

            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("Hello, Aman").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Total balance").assertIsDisplayed()
            compose.onNodeWithText("Restore from backup").assertDoesNotExist()
        } finally {
            compose.waitForIdle()
            store.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun onboardingAndPersonalizationRespectThemeColors() {
        val sagePrimary = 0xFFC8E3D0L
        val emeraldSecondary = 0xFF059669L

        compose.setContent {
            var showPersonalization by remember { mutableStateOf(false) }
            SpendsenseTheme(
                darkTheme = false,
                dynamicColor = false,
                primaryColorArgb = sagePrimary,
                secondaryColorArgb = emeraldSecondary,
            ) {
                OnboardingFlow(
                    showPersonalization = showPersonalization,
                    onGetStarted = { showPersonalization = true },
                    onBackFromPersonalization = { showPersonalization = false },
                    onCompletePersonalization = { _, _ -> },
                    onRestore = {},
                )
            }
        }

        compose.waitForIdle()
        val getStartedImage = compose.onNodeWithText("Get Started").captureToImage()
        val getStartedPixels = IntArray(getStartedImage.width * getStartedImage.height)
        getStartedImage.readPixels(getStartedPixels)
        val hasWelcomeElectricBlue = getStartedPixels.any { argb ->
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            r < 25 && g in 75..110 && b > 235
        }
        org.junit.Assert.assertTrue("Expected electric blue #075BFF in Get Started button", hasWelcomeElectricBlue)

        compose.onNodeWithText("Get Started").performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("Aman")
        compose.waitForIdle()

        val continueImage = compose.onNodeWithText("Continue").captureToImage()
        val continuePixels = IntArray(continueImage.width * continueImage.height)
        continueImage.readPixels(continuePixels)
        val hasElectricBlueContinueButton = continuePixels.any { argb ->
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            r < 25 && g in 75..110 && b > 235
        }
        org.junit.Assert.assertTrue(
            "Expected shared onboarding electric blue #075BFF in Continue button",
            hasElectricBlueContinueButton,
        )
    }

    @Test
    fun returningFromNameEntryKeepsGetStartedButtonAtSameBounds() {
        compose.setContent {
            var showPersonalization by remember { mutableStateOf(false) }
            AppPredictiveBackHost {
                SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                    OnboardingFlow(
                        showPersonalization = showPersonalization,
                        onGetStarted = { showPersonalization = true },
                        onBackFromPersonalization = { showPersonalization = false },
                        onCompletePersonalization = { _, _ -> },
                        onRestore = {},
                    )
                }
            }
        }

        compose.waitForIdle()
        val initialGetStartedBounds = compose.onNodeWithText("Get Started").assertIsDisplayed().getUnclippedBoundsInRoot()

        compose.onNodeWithText("Get Started").performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performClick()
        compose.onNode(hasSetTextAction()).performTextInput("Aman")
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()

        assertEquals(
            initialGetStartedBounds,
            compose.onNodeWithText("Get Started").assertIsDisplayed().getUnclippedBoundsInRoot(),
        )
    }
}

