package com.buildsbyaman.spendsense

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.buildsbyaman.spendsense.finance.LedgerStore
import com.buildsbyaman.spendsense.platform.LocalDisplayRefreshRateMode
import com.buildsbyaman.spendsense.preferences.ProfileSettings
import com.buildsbyaman.spendsense.ui.components.AppPredictiveBackHost
import com.buildsbyaman.spendsense.ui.home.SpendSenseHome
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import java.util.UUID
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppGuideTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun newUserGuideWalksThroughCompleteUiAndDismissesCleanly() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "app-guide-test-${UUID.randomUUID()}.db"
        val store = LedgerStore(context, databaseName)
        var guideDismissed = false

        try {
            compose.setContent {
                var profileName by remember { mutableStateOf<String?>(null) }
                var welcomeRestore by remember { mutableStateOf(false) }
                var showProfileSetup by remember { mutableStateOf(false) }
                var pendingGuide by remember { mutableStateOf(false) }
                var settings by remember { mutableStateOf(ProfileSettings()) }

                AppPredictiveBackHost {
                    SpendsenseTheme(
                        darkTheme = false,
                        dynamicColor = false,
                        primaryColorArgb = settings.primaryColorArgb,
                        secondaryColorArgb = settings.secondaryColorArgb,
                    ) {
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
                                    if (welcomeRestore) {
                                        welcomeRestore = false
                                        pendingGuide = false
                                    }
                                },
                                onStartWelcomeRestore = { welcomeRestore = true },
                                onCancelWelcomeRestore = { welcomeRestore = false },
                                onProfileSettingsChange = { next ->
                                    settings = next
                                    true
                                },
                                onRestoredProfileSettingsChange = { restored ->
                                    settings = restored
                                    pendingGuide = false
                                },
                                onAuthenticateAppLock = { _, done -> done(true, null) },
                                onEntryHandled = {},
                                onAllDataDeleted = {},
                                onGetStarted = { showProfileSetup = true },
                                onBackFromPersonalization = { showProfileSetup = false },
                                onCompletePersonalization = { newName, avatarFile ->
                                    settings = settings.copy(avatarFile = avatarFile ?: settings.avatarFile)
                                    pendingGuide = true
                                    profileName = newName
                                },
                                showNewUserGuide = pendingGuide,
                                onNewUserGuideDismissed = {
                                    pendingGuide = false
                                    guideDismissed = true
                                },
                            )
                        }
                    }
                }
            }

            compose.onNodeWithText("Get Started").assertIsDisplayed().performClick()
            compose.waitForIdle()
            compose.onNode(hasSetTextAction()).performTextInput("Aman")
            compose.onNodeWithText("Continue").performClick()

            // Step 1: Home Hero
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("1 of 10 · Home").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Your live financial overview").assertIsDisplayed()
            compose.onNodeWithText("How to use").assertIsDisplayed()

            // Step 2: Quick add
            compose.onNodeWithText("Next").performClick()
            compose.onNodeWithText("2 of 10 · Quick add").assertIsDisplayed()
            compose.onNodeWithText("Log activity in seconds").assertIsDisplayed()

            // Step 3: Analytics
            compose.onNodeWithText("Next").performClick()
            compose.onNodeWithText("3 of 10 · Analytics").assertIsDisplayed()

            // Step 4: Budgets
            compose.onNodeWithText("Next").performClick()
            compose.onNodeWithText("4 of 10 · Budgets").assertIsDisplayed()

            // Step 5: Subscriptions
            compose.onNodeWithText("Next").performClick()
            compose.onNodeWithText("5 of 10 · Subscriptions").assertIsDisplayed()

            // Step 6: Categories
            compose.onNodeWithText("Next").performClick()
            compose.onNodeWithText("6 of 10 · Categories").assertIsDisplayed()

            // Step 7: Wallets
            compose.onNodeWithText("Next").performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("7 of 10 · Wallets").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Wallets.").assertIsDisplayed()
            compose.onNodeWithText("Open via Wallets below. Tap + to add one.").assertIsDisplayed()

            // Step 8: History
            compose.onNodeWithText("Next").performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("8 of 10 · History").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("History.").assertIsDisplayed()
            compose.onNodeWithText("Open via History below. Tap filter or any row.").assertIsDisplayed()

            // Step 9: Open Profile (shows top-right avatar entry point on Home)
            compose.onNodeWithText("Next").performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("9 of 10 · Open Profile").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Hello, Aman").assertIsDisplayed()
            compose.onNodeWithText("Open Profile & settings").assertIsDisplayed()

            // Step 10: Profile
            compose.onNodeWithText("Next").performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("10 of 10 · Profile").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Profile.").assertIsDisplayed()
            compose.onNodeWithText("Themes, reminders & backups").assertIsDisplayed()

            // Step backward works
            compose.onNodeWithText("Back").performClick()
            compose.onNodeWithText("9 of 10 · Open Profile").assertIsDisplayed()

            // Advance to final step and finish
            compose.onNodeWithText("Next").performClick()
            compose.onNodeWithText("Start tracking").assertIsDisplayed().performClick()
            compose.waitForIdle()

            assertTrue(guideDismissed)
            compose.onNodeWithText("10 of 10 · Profile").assertDoesNotExist()
            compose.onNodeWithText("Hello, Aman").assertIsDisplayed()
        } finally {
            compose.waitForIdle()
            store.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun profileAppGuideAndHelpDialogRelaunchInteractiveTour() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "app-guide-replay-test-${UUID.randomUUID()}.db"
        val store = LedgerStore(context, databaseName)

        try {
            compose.setContent {
                var settings by remember { mutableStateOf(ProfileSettings()) }
                AppPredictiveBackHost {
                    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                        CompositionLocalProvider(
                            LocalDashboardDark provides false,
                            LocalDisplayRefreshRateMode provides settings.refreshRate,
                        ) {
                            SpendSenseHome(
                                store = store,
                                profileName = "Aman",
                                profileSettings = settings,
                                onRename = {},
                                onProfileSettingsChange = {
                                    settings = it
                                    true
                                },
                                onRestoredProfileSettingsChange = { settings = it },
                                showNewUserGuide = false,
                            )
                        }
                    }
                }
            }

            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("Hello, Aman").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("1 of 10 · Home").assertDoesNotExist()

            // Open Profile
            compose.onNodeWithContentDescription("Open profile").performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("Profile.").fetchSemanticsNodes().isNotEmpty()
            }

            compose.onNode(hasScrollAction()).performScrollToNode(hasText("App guide"))
            compose.onNodeWithText("App guide").assertIsDisplayed()
            compose.onNodeWithText("Interactive tour").assertIsDisplayed()

            // Open Help & feedback and launch tour from there
            compose.onNode(hasScrollAction()).performScrollToNode(hasText("Help & feedback"))
            compose.onNodeWithText("Help & feedback").performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("Take interactive UI tour").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Take interactive UI tour").performClick()

            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("1 of 10 · Home").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Skip").performClick()
            compose.waitForIdle()
            compose.onNodeWithText("1 of 10 · Home").assertDoesNotExist()
            compose.onNodeWithText("Hello, Aman").assertIsDisplayed()
        } finally {
            compose.waitForIdle()
            store.close()
            context.deleteDatabase(databaseName)
        }
    }
}
