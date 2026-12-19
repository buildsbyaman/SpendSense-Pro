package com.buildsbyaman.spendsense

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.buildsbyaman.spendsense.demo.DemoDataSupport
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.LedgerStore
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.RestoredBackupResult
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.notifications.ReminderSettings
import com.buildsbyaman.spendsense.platform.DisplayRefreshRateMode
import com.buildsbyaman.spendsense.platform.LocalDisplayRefreshRateMode
import com.buildsbyaman.spendsense.preferences.ProfileSettings
import com.buildsbyaman.spendsense.ui.backup.ExportScreen
import com.buildsbyaman.spendsense.ui.backup.PendingRestorePreview
import com.buildsbyaman.spendsense.ui.backup.RestoreConfirmDialogContent
import com.buildsbyaman.spendsense.ui.components.AppPredictiveBackHost
import com.buildsbyaman.spendsense.ui.components.TopSuccessToastHost
import com.buildsbyaman.spendsense.ui.components.TopSuccessToastTag
import com.buildsbyaman.spendsense.ui.components.TopToastMessage
import com.buildsbyaman.spendsense.ui.home.Dashboard
import com.buildsbyaman.spendsense.ui.home.HomeSectionTab
import com.buildsbyaman.spendsense.ui.home.SpendSenseHome
import androidx.compose.ui.test.performTextReplacement
import com.buildsbyaman.spendsense.ui.profile.ProfileScreen
import com.buildsbyaman.spendsense.ui.profile.ThemeColorsScreen
import com.buildsbyaman.spendsense.ui.reminders.NotificationSettingsScreen
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.transactions.HistoryScreen
import com.buildsbyaman.spendsense.ui.wallets.WalletsScreen
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeDashboardTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun verticalScrollPinsTabsAndHorizontalSwipesKeepSelectionInSync() {
        showDashboard()
        tab("Budgets").performClick()
        tab("Budgets").assertIsSelected()
        compose.onNodeWithText("No budgets yet").assertIsDisplayed()

        compose.onNode(hasScrollAction()).performTouchInput {
            swipeUp(startY = height * 0.85f, endY = height * 0.12f, durationMillis = 500)
        }
        compose.waitForIdle()
        tab("Budgets").assertIsSelected()
        compose.onNodeWithText("Hello, Aman").assertIsDisplayed()
        compose.onNodeWithText("Total balance").assertIsNotDisplayed()
        val list = compose.onNode(hasScrollAction())
        list.performScrollToIndex(1)
        val pinnedTop = tab("Budgets").getUnclippedBoundsInRoot().top
        assertTrue(pinnedTop > compose.onNodeWithText("Hello, Aman").getUnclippedBoundsInRoot().bottom)
        assertTrue(list.getUnclippedBoundsInRoot().top >= pinnedTop)

        swipeSection(toNextTab = true)
        tab("Subscriptions").assertIsSelected()
        compose.onNodeWithText("No subscriptions yet").assertIsDisplayed()
        assertEquals(pinnedTop, tab("Subscriptions").getUnclippedBoundsInRoot().top)

        swipeSection(toNextTab = true)
        tab("Categories").assertIsSelected()
        compose.onNodeWithText("Expense categories").assertIsDisplayed()
        swipeSection(toNextTab = true)
        tab("Categories").assertIsSelected()
        swipeSection(toNextTab = false)
        tab("Subscriptions").assertIsSelected()
        swipeSection(toNextTab = false)
        tab("Budgets").assertIsSelected()
        assertEquals(pinnedTop, tab("Budgets").getUnclippedBoundsInRoot().top)
    }

    @Test
    fun analyticsMonthSurvivesSwitchingTabs() {
        val month = showDashboard()
        compose.onNodeWithContentDescription("Previous month").performClick()
        val previousMonth = month.minusMonths(1).format(DateTimeFormatter.ofPattern("MMMM yyyy"))
        compose.onNodeWithText(previousMonth).assertIsDisplayed()

        tab("Categories").performClick()
        tab("Analytics").performClick()

        tab("Analytics").assertIsSelected()
        compose.onNodeWithText(previousMonth).assertIsDisplayed()
    }

    @Test
    fun analyticsRangeMenuOmitsTwoYearsAndKeepsCustomDates() {
        showDashboard()
        compose.onNodeWithText("1 month").performClick()
        compose.onNodeWithText("1 year").assertIsDisplayed()
        compose.onNodeWithText("2 years").assertDoesNotExist()
        compose.onNodeWithText("Custom range").performClick()
        compose.onNodeWithText("From").assertIsDisplayed()
        compose.onNodeWithText("To").assertIsDisplayed()
    }

    @Test
    fun analyticsTrendHasNoChartStylePicker() {
        showDashboard()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Trend"))
        compose.onNodeWithText("Trend").assertIsDisplayed()
        compose.onNodeWithText("Line chart").assertDoesNotExist()
        compose.onNodeWithText("Bar chart").assertDoesNotExist()
    }

    @Test
    fun emptyAnalyticsShowsOnlyTheEmptyState() {
        val month = YearMonth.now()
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                Dashboard(
                    profileName = "Aman",
                    ledger = Ledger("INR", emptyList(), emptyList()),
                    onOpen = {},
                    onAdd = {},
                    modifier = Modifier.fillMaxSize(),
                    activeTab = HomeSectionTab.Analytics,
                    onSelectTab = {},
                )
            }
        }
        compose.onNodeWithText("No activity to analyze").assertIsDisplayed()
        compose.onNodeWithText(month.format(DateTimeFormatter.ofPattern("MMMM yyyy"))).assertDoesNotExist()
        compose.onNodeWithText("1 month").assertDoesNotExist()
    }

    @Test
    fun rangeTrendShowsOnlyRangeTotal() {
        showDashboard()
        compose.onNodeWithText("1 month").performClick()
        compose.onNodeWithText("2 months").performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Range total", substring = true))
        compose.onNodeWithText("Range total", substring = true).assertIsDisplayed()
        val currentMonthLabel = YearMonth.now().format(DateTimeFormatter.ofPattern("MMMM yyyy"))
        compose.onNodeWithText(currentMonthLabel, substring = true).assertDoesNotExist()
    }

    @Test
    fun profileDeleteAllDataRequiresIrreversibleConfirmation() {
        var deleted = false
        val today = LocalDate.now()
        val transactionTime = today.atStartOfDay(ZoneId.systemDefault()).toInstant()
        val ledger = Ledger(
            "USD",
            listOf(Wallet(1, "Everyday", WalletType.Bank, 10_000)),
            listOf(Transaction(1, "Lunch", 2_500, TransactionType.Expense, "Food & drink", transactionTime, 1)),
        )
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                ProfileScreen(
                    name = "Aman",
                    ledger = ledger,
                    settings = ProfileSettings(),
                    onRename = {},
                    onSettingsChange = { true },
                    onOpenCurrency = {},
                    onOpenBackup = {},
                    onOpenRestore = {},
                    onDeleteAllData = { deleted = true },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Delete all data"))
        compose.onNodeWithText("Delete all data").performClick()
        compose.onNodeWithText("Delete all data?").assertIsDisplayed()
        compose.onNodeWithText("This is an irreversible action.").assertIsDisplayed()
        compose.onNodeWithText("All of your data will be permanently deleted").assertIsDisplayed()

        compose.onNodeWithText("Cancel").performClick()
        assertFalse(deleted)

        compose.onNodeWithText("Delete all data").performClick()
        compose.onNodeWithText("Delete all").performClick()
        compose.waitForIdle()
        assertTrue(deleted)
    }

    @Test
    fun profileCurrencyRemainsReachableWithLargeTextAndLongValue() {
        var opened = false
        val ledger = Ledger(
            currencyCode = "REWARDPOINTSCURRENCY",
            wallets = emptyList(),
            transactions = emptyList(),
            currencySymbol = "PTS",
            currencyDigits = 0,
        )
        compose.setContent {
            val density = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density, 2f),
            ) {
                SpendsenseTheme(darkTheme = true, dynamicColor = false) {
                    ProfileScreen(
                        name = "A profile name that may need to be shortened",
                        ledger = ledger,
                        settings = ProfileSettings(),
                        onRename = {},
                        onSettingsChange = { true },
                        onOpenCurrency = { opened = true },
                        onOpenBackup = {},
                        onOpenRestore = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Currency"))
        compose.onNodeWithText("Currency").assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(opened) }
        compose.onNodeWithText("Support reminders").assertDoesNotExist()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Help & feedback"))
        compose.onNodeWithText("Help & feedback").performClick()
        compose.onNodeWithText("Set up wallets").assertDoesNotExist()
        compose.onNodeWithText("Basic guides").performScrollTo().performClick()
        compose.onNodeWithText("Set up wallets").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Basic guides").performScrollTo().performClick()
        compose.onNodeWithText("Set up wallets").assertDoesNotExist()
        val reminders = compose.onNode(hasText("Support reminders") and isToggleable() and hasClickAction())
        val initiallyEnabled = compose.runOnIdle {
            com.buildsbyaman.spendsense.support.SupportReminders.enabled
        }
        reminders.performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithTag(TopSuccessToastTag).assertIsDisplayed()
        compose.onNodeWithText(if (initiallyEnabled) "Support reminders turned off" else "Support reminders turned on")
            .assertIsDisplayed()
        reminders.performClick()
        compose.onNodeWithText(if (initiallyEnabled) "Support reminders turned on" else "Support reminders turned off")
            .assertIsDisplayed()
    }

    @Test
    fun profileHeaderStaysPinnedAtTopWhileScrolling() {
        val ledger = Ledger(
            "USD",
            listOf(Wallet(1, "Everyday", WalletType.Bank, 10_000)),
            emptyList(),
        )
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                ProfileScreen(
                    name = "Aman",
                    ledger = ledger,
                    settings = ProfileSettings(),
                    onRename = {},
                    onSettingsChange = { true },
                    onOpenCurrency = {},
                    onOpenBackup = {},
                    onOpenRestore = {},
                    onBack = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        val initialHeaderBounds = compose.onNodeWithText("Profile.").getUnclippedBoundsInRoot()
        val initialBackBounds = compose.onNodeWithContentDescription("Back").getUnclippedBoundsInRoot()

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Delete all data"))
        compose.onNodeWithText("Delete all data").assertIsDisplayed()

        assertEquals(initialHeaderBounds, compose.onNodeWithText("Profile.").getUnclippedBoundsInRoot())
        assertEquals(initialBackBounds, compose.onNodeWithContentDescription("Back").getUnclippedBoundsInRoot())
    }

    @Test
    fun notificationSettingsSaveRequiresChangesAndTopToastDismissesOnTap() {
        compose.setContent {
            var toast by remember { mutableStateOf<TopToastMessage?>(null) }
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                NotificationSettingsScreen(
                    initialSettings = ReminderSettings(),
                    onSettingsSaved = {},
                    onBack = {},
                    modifier = Modifier.fillMaxSize(),
                )
                TopSuccessToastHost(
                    toast = toast,
                    onDismiss = { toast = null },
                )
            }
        }

        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNodeWithText("Recurring payments").assertDoesNotExist()
        compose.onNodeWithText("Enable notifications").performClick()
        compose.onNodeWithText("Save").assertIsEnabled()

        compose.onNodeWithText("Repeat").assertIsDisplayed()
        compose.onNodeWithText("Message").assertIsDisplayed()
        compose.onNodeWithText("Skip if logged today").assertIsDisplayed()
        compose.onNode(hasText("Expense check-in") and isToggleable()).performClick()
        compose.onNodeWithText("Repeat").assertDoesNotExist()
        compose.onNodeWithText("Message").assertDoesNotExist()
        compose.onNodeWithText("Skip if logged today").assertDoesNotExist()
        compose.onNode(hasText("Expense check-in") and isToggleable()).performClick()

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Upcoming subscriptions"))
        compose.onNodeWithText("Upcoming subscriptions").performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Subscription timing"))
        compose.onNodeWithText("Subscription timing").performClick()
        compose.onNodeWithText("2 days").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithText("2 days before").assertIsDisplayed()

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Bill date reminder"))
        compose.onNodeWithText("Bill date reminder").performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Bill reminder"))
        compose.onNodeWithText("Bill reminder").performClick()
        compose.onNodeWithText("3 days").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithText("3 days before").assertIsDisplayed()

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Due date reminder"))
        compose.onNodeWithText("Due date reminder").performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Due reminder"))
        compose.onNodeWithText("Due reminder").performClick()
        compose.onNodeWithText("5 days").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithText("5 days before").assertIsDisplayed()

        for (label in listOf("Delivery", "Notification time", "Alert style")) {
            compose.onNode(hasScrollAction()).performScrollToNode(hasText(label))
            compose.onNodeWithText(label).assertIsDisplayed()
        }
    }

    @Test
    fun topSuccessToastDisplaysMessageAndDismissesOnTap() {
        compose.setContent {
            var toast by remember {
                mutableStateOf<TopToastMessage?>(TopToastMessage(id = 1L, text = "Transaction saved"))
            }
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                TopSuccessToastHost(
                    toast = toast,
                    onDismiss = { toast = null },
                )
            }
        }

        compose.onNodeWithTag(TopSuccessToastTag).assertIsDisplayed()
        compose.onNodeWithText("Transaction saved").assertIsDisplayed()
        compose.onNodeWithTag(TopSuccessToastTag).performClick()
        compose.onNodeWithTag(TopSuccessToastTag).assertDoesNotExist()
    }

    @Test
    fun profileRefreshRateDefaultsTo90HzAndSaves120HzSelection() {
        val ledger = Ledger(
            "USD",
            listOf(Wallet(1, "Everyday", WalletType.Bank, 10_000)),
            emptyList(),
        )
        var latestSettings = ProfileSettings()
        compose.setContent {
            var settings by remember { mutableStateOf(ProfileSettings()) }
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                ProfileScreen(
                    name = "Aman",
                    ledger = ledger,
                    settings = settings,
                    onRename = {},
                    onSettingsChange = { updated ->
                        settings = updated
                        latestSettings = updated
                        true
                    },
                    onOpenCurrency = {},
                    onOpenBackup = {},
                    onOpenRestore = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        compose.onNodeWithText("Refresh rate").assertIsDisplayed()
        compose.onNodeWithText("90 Hz").assertIsDisplayed()
        compose.onNodeWithText("Refresh rate").performClick()

        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNodeWithText("120 Hz").performClick()
        compose.onNodeWithText("Save").performClick()

        compose.waitForIdle()
        assertEquals(DisplayRefreshRateMode.Hz120, latestSettings.refreshRate)
        compose.onNodeWithText("120 Hz").assertIsDisplayed()
    }

    @Test
    fun profileExpandWalletsOnScrollDefaultsToOffAndTogglesSetting() {
        val ledger = Ledger(
            "USD",
            listOf(Wallet(1, "Everyday", WalletType.Bank, 10_000)),
            emptyList(),
        )
        var latestSettings = ProfileSettings()
        assertEquals(false, latestSettings.expandWalletsOnScroll)
        compose.setContent {
            var settings by remember { mutableStateOf(ProfileSettings()) }
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                ProfileScreen(
                    name = "Aman",
                    ledger = ledger,
                    settings = settings,
                    onRename = {},
                    onSettingsChange = { updated ->
                        settings = updated
                        latestSettings = updated
                        true
                    },
                    onOpenCurrency = {},
                    onOpenBackup = {},
                    onOpenRestore = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        compose.onNodeWithText("Expand wallets on scroll").assertIsDisplayed()
        compose.onNodeWithText("Expand wallets on scroll").performClick()
        compose.waitForIdle()
        assertEquals(true, latestSettings.expandWalletsOnScroll)

        compose.onNodeWithText("Expand wallets on scroll").performClick()
        compose.waitForIdle()
        assertEquals(false, latestSettings.expandWalletsOnScroll)
    }

    @Test
    fun backupScreenDialogsUpdateSummaryAndResetRestoresDefaults() {
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val ledger = Ledger(
            "USD",
            listOf(Wallet(1, "Everyday", WalletType.Bank, 10_000)),
            listOf(
                Transaction(1, "Salary", 50_000, TransactionType.Income, "Salary", today.atStartOfDay(zone).toInstant(), 1),
                Transaction(2, "Lunch", 2_500, TransactionType.Expense, "Food & drink", today.atStartOfDay(zone).toInstant(), 1),
            ),
        )
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                ExportScreen(
                    ledger = ledger,
                    onBack = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        compose.onNodeWithText("Backup.").assertIsDisplayed()
        compose.onNodeWithText("Use this file in Restore.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Save only the selected data as a structured JSON file", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Ready to export").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("2 transactions · 1 wallet").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Everything").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Export JSON").assertExists()
        compose.onNodeWithText("Reset").assertDoesNotExist()
        compose.onNodeWithText("Save full backup").performScrollTo().performClick()
        compose.onNodeWithText("Set a backup password").assertIsDisplayed()
        compose.onNodeWithText("Choose where to save").assertIsNotEnabled()

        val password = compose.onNode(hasSetTextAction() and hasText("Backup password"))
        val confirmation = compose.onNode(hasSetTextAction() and hasText("Confirm password"))
        val passphrase = "test passphrase"
        val hidden = SemanticsMatcher.expectValue(SemanticsProperties.IsPasswordObfuscated, true)
        val revealed = SemanticsMatcher.expectValue(SemanticsProperties.IsPasswordObfuscated, false)
        password.performTextInput(passphrase)
        password.assert(hidden)
        compose.onNodeWithContentDescription("Show backup password").performClick()
        password.assert(revealed)
        confirmation.performTextInput(passphrase)
        confirmation.assert(hidden)
        compose.onNodeWithContentDescription("Show confirmation password").performClick()
        confirmation.assert(revealed)
        compose.onNodeWithContentDescription("Hide confirmation password").performClick()
        confirmation.assert(hidden)
        compose.onNodeWithContentDescription("Hide backup password").performClick()
        password.assert(hidden)
        compose.onNodeWithText("Choose where to save").assertIsEnabled()
        compose.onNodeWithText("Cancel").performScrollTo().performClick()

        compose.onNodeWithText("File format").performScrollTo().performClick()
        compose.onNodeWithText("CSV").performClick()
        compose.onNodeWithText("Export CSV").assertExists()
        compose.onNodeWithText("Save only the selected data as a spreadsheet file", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Reset").assertIsDisplayed()

        compose.onNodeWithText("Included data").performScrollTo().performClick()
        compose.onNode(hasText("Settings & profile") and hasClickAction()).performClick()
        compose.onNodeWithText("Summary totals").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithText("Transactions, Wallets, Categories & plans").assertIsDisplayed()

        compose.onNodeWithText("Transaction fields").performScrollTo().performClick()
        compose.onNodeWithText("Destination").performClick()
        compose.onNodeWithText("7 of 8 selected").assertIsDisplayed()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithText("7 of 8 fields").assertIsDisplayed()

        compose.onNodeWithText("Date range").performScrollTo().performClick()
        compose.onNodeWithText("Last 30 days").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithText("Last 30 days").assertIsDisplayed()

        compose.onNodeWithText("Filters").performScrollTo().performClick()
        compose.onNodeWithText("Income").performClick()
        compose.onNodeWithText("1 matching transaction").assertIsDisplayed()
        compose.onNodeWithText("Apply").performClick()
        compose.onNodeWithText("1 transaction · 1 wallet").performScrollTo().assertIsDisplayed()

        compose.onNodeWithText("Reset").performClick()
        compose.onNodeWithText("Export JSON").assertExists()
        compose.onNodeWithText("Everything").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("All dates").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Reset").assertDoesNotExist()
    }

    @Test
    fun historyTitleAndSummaryBarStayPinnedWhileScrolling() {
        val date = java.time.Instant.now()
        val ledger = Ledger(
            "USD",
            listOf(Wallet(1, "Main Bank", WalletType.Bank, 10_000)),
            List(30) { index ->
                Transaction(
                    id = index.toLong() + 1,
                    title = "Purchase $index",
                    type = TransactionType.Expense,
                    amount = 1_000L,
                    category = "Food & drink",
                    date = date.minusSeconds(index.toLong()),
                    walletId = 1L,
                )
            },
        )
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                HistoryScreen(ledger = ledger, onAdd = {}, onTransaction = {})
            }
        }

        val title = compose.onNodeWithText("History.")
        val bar = compose.onNodeWithContentDescription("Top spending categories")
        val titleBounds = title.getUnclippedBoundsInRoot()
        val barBounds = bar.getUnclippedBoundsInRoot()

        compose.onNode(hasScrollAction()).performScrollToIndex(22)

        compose.onNodeWithText("Purchase 0").assertIsNotDisplayed()
        assertEquals(titleBounds, title.assertIsDisplayed().getUnclippedBoundsInRoot())
        assertEquals(barBounds, bar.assertIsDisplayed().getUnclippedBoundsInRoot())
    }

    @Test
    fun emptyWalletsMatchesHistorySectionAlignmentAndAction() {
        val emptyLedger = Ledger("INR", emptyList(), emptyList())
        var showWallets by mutableStateOf(true)
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                if (showWallets) {
                    WalletsScreen(
                        ledger = emptyLedger,
                        onAddWallet = {},
                        onEditWallet = {},
                        onDeleteWallet = {},
                    )
                } else {
                    HistoryScreen(ledger = emptyLedger, onAdd = {}, onTransaction = {})
                }
            }
        }

        val walletHeading = compose.onNodeWithText("Your wallets").getUnclippedBoundsInRoot()
        val walletCount = compose.onNodeWithText("0 wallets").getUnclippedBoundsInRoot()
        val walletEmpty = compose.onNodeWithText("No wallets yet").getUnclippedBoundsInRoot()
        val walletAction = compose.onNodeWithText("Add wallet").getUnclippedBoundsInRoot()
        assertTrue(walletCount.left > walletHeading.right)

        compose.runOnIdle { showWallets = false }
        val historyHeading = compose.onNodeWithText("Activity").getUnclippedBoundsInRoot()
        val historyCount = compose.onNodeWithText("0 entries").getUnclippedBoundsInRoot()
        val historyEmpty = compose.onNodeWithText("No wallets yet").getUnclippedBoundsInRoot()
        val historyAction = compose.onNodeWithText("Add wallet").getUnclippedBoundsInRoot()
        assertTrue(historyCount.left > historyHeading.right)
        assertTrue("Wallet empty ${walletEmpty.top} differs from History ${historyEmpty.top}", kotlin.math.abs((walletEmpty.top - historyEmpty.top).value) < 4f)
        assertTrue("Wallet action ${walletAction.top} differs from History ${historyAction.top}", kotlin.math.abs((walletAction.top - historyAction.top).value) < 4f)
    }

    @Test
    fun walletsShowDemoCardsAfterRestoringPreviouslyEmptyTab() {
        var ledger by mutableStateOf(Ledger("INR", emptyList(), emptyList()))
        var showWallets by mutableStateOf(true)
        val demoLedger = DemoDataSupport.buildDemoLedger()
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                val stateHolder = rememberSaveableStateHolder()
                if (showWallets) {
                    stateHolder.SaveableStateProvider("dest-Wallets") {
                        WalletsScreen(
                            ledger = ledger,
                            onAddWallet = {},
                            onEditWallet = {},
                            onDeleteWallet = {},
                        )
                    }
                }
            }
        }

        compose.onNodeWithText("No wallets yet").assertIsDisplayed()
        compose.runOnIdle { showWallets = false }
        compose.onNodeWithText("Wallets.").assertDoesNotExist()
        compose.runOnIdle {
            ledger = demoLedger
            showWallets = true
        }

        compose.onNodeWithText("4 wallets").assertIsDisplayed()
        demoLedger.wallets.forEach { wallet ->
            compose.onAllNodesWithText(wallet.name, useUnmergedTree = true)[0].assertExists()
        }
    }

    @Test
    fun walletsStackShowsAllCardsWithoutOverlapUnfoldsOnScrollAndRestacks() {
        val wallets = listOf(
            Wallet(1, "Main Bank", WalletType.Bank, 1_260_000, numberEnding = "4821"),
            Wallet(2, "Everyday Card", WalletType.Card, -37_700, numberEnding = "9014"),
            Wallet(3, "UPI Wallet", WalletType.Digital, 52_850),
            Wallet(4, "Pocket Cash", WalletType.Cash, 13_700),
        )
        val ledger = Ledger("EUR", wallets, emptyList())
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                WalletsScreen(
                    ledger = ledger,
                    expandWalletsOnScroll = true,
                    onAddWallet = {},
                    onEditWallet = {},
                    onDeleteWallet = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        val bankName = compose.onNodeWithText("Main Bank", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val bankBal = compose.onNodeWithText("€12,600.00", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val cardName = compose.onNodeWithText("Everyday Card", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val cardBal = compose.onNodeWithText("-€377.00", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val upiName = compose.onNodeWithText("UPI Wallet", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val upiBal = compose.onNodeWithText("€528.50", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val cashName = compose.onNodeWithText("Pocket Cash", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val cashBal = compose.onNodeWithText("€137.00", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()

        // Compact upper-right balance sits to the right of wallet name and strictly above the next card's title
        assertTrue(bankBal.left > bankName.right)
        assertTrue(bankBal.bottom < cardName.top)
        assertTrue(cardBal.left > cardName.right)
        assertTrue(cardBal.bottom < upiName.top)
        assertTrue(upiBal.left > upiName.right)
        assertTrue(upiBal.bottom < cashName.top)
        assertTrue(cashBal.left > cashName.right)

        val stackedStep = cardName.top - bankName.top
        assertTrue(stackedStep < 100.dp)
        compose.onNodeWithContentDescription("Edit UPI Wallet").assertIsNotEnabled()

        val title = compose.onNodeWithText("Wallets.")
        val bar = compose.onNodeWithContentDescription("Relative balance sizes by wallet type")
        val titleBounds = title.getUnclippedBoundsInRoot()
        val barBounds = bar.getUnclippedBoundsInRoot()

        // Scroll down to unfold cards, glide balances to lower-left, and reveal icon-only edit/delete actions
        compose.onNode(hasScrollAction()).performTouchInput {
            swipeUp(startY = height * 0.80f, endY = height * 0.32f, durationMillis = 450)
        }
        compose.waitForIdle()

        val unfoldedUpiName = compose.onNodeWithText("UPI Wallet", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val unfoldedUpiBal = compose.onNodeWithText("€528.50", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val unfoldedCashName = compose.onNodeWithText("Pocket Cash", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()

        assertEquals(titleBounds, title.assertIsDisplayed().getUnclippedBoundsInRoot())
        assertEquals(barBounds, bar.assertIsDisplayed().getUnclippedBoundsInRoot())
        val unfoldedStep = unfoldedCashName.top - unfoldedUpiName.top
        assertTrue(unfoldedStep >= 168.dp)
        // Balance glided to lower-left below the wallet name/subtitle
        assertTrue(unfoldedUpiBal.top > unfoldedUpiName.bottom)
        assertTrue(unfoldedUpiBal.left < unfoldedUpiName.left)
        compose.onNodeWithContentDescription("Edit UPI Wallet").assertIsDisplayed()
        compose.onNodeWithContentDescription("Delete UPI Wallet").assertIsDisplayed()

        // Scroll back up to restack
        compose.onNode(hasScrollAction()).performTouchInput {
            swipeDown(startY = height * 0.25f, endY = height * 0.90f, durationMillis = 450)
        }
        compose.waitForIdle()

        val restackedBankName = compose.onNodeWithText("Main Bank", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val restackedCardName = compose.onNodeWithText("Everyday Card", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val restackedCardBal = compose.onNodeWithText("-€377.00", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue((restackedCardName.top - restackedBankName.top) < 100.dp)
        assertTrue(restackedCardBal.left > restackedCardName.right)
        compose.onNodeWithContentDescription("Edit UPI Wallet").assertIsNotEnabled()
    }

    @Test
    fun walletsTapCardRevealsDetailsAndReorderPreservesFunctionality() {
        val wallets = listOf(
            Wallet(1, "Main Bank", WalletType.Bank, 1_260_000, numberEnding = "4821"),
            Wallet(2, "Everyday Card", WalletType.Card, -37_700, numberEnding = "9014", statementDay = 12, paymentDueDay = 28),
            Wallet(3, "Pocket Cash", WalletType.Cash, 13_700),
        )
        val ledger = Ledger("EUR", wallets, emptyList())
        var editedWallet: Wallet? = null
        var savedOrder: List<Long>? = null
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                WalletsScreen(
                    ledger = ledger,
                    onAddWallet = {},
                    onEditWallet = { editedWallet = it },
                    onDeleteWallet = {},
                    onSaveOrder = { savedOrder = it },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Tap the exposed title. The center of the full stacked card can be covered by the next wallet.
        compose.onNodeWithText("Everyday Card", useUnmergedTree = true).performTouchInput { click() }
        compose.waitForIdle()
        val cardBalance = compose.onNodeWithText("-€377.00", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val billLabel = compose.onNodeWithText("Bill date", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val billValue = compose.onNodeWithText("Every 12th", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val dueLabel = compose.onNodeWithText("Due date", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val dueValue = compose.onNodeWithText("Every 28th", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val deleteBtn = compose.onNodeWithContentDescription("Delete Everyday Card").assertIsDisplayed().getUnclippedBoundsInRoot()
        val editBtnBounds = compose.onNodeWithContentDescription("Edit Everyday Card")
            .assertIsDisplayed().assertIsEnabled().getUnclippedBoundsInRoot()
        assertTrue(cardBalance.bottom < billLabel.top)
        assertTrue(cardBalance.bottom < dueLabel.top)
        assertTrue("Balance $cardBalance should end before the Edit target $editBtnBounds", cardBalance.right < editBtnBounds.left)
        assertTrue("Delete target $deleteBtn should end above the due date $dueLabel", deleteBtn.bottom < dueLabel.top)
        assertTrue(billValue.bottom <= dueValue.bottom + 2.dp)
        compose.onNodeWithContentDescription("Edit Everyday Card").performClick()
        assertEquals(2L, editedWallet?.id)

        // Reorder mode preserves moving and saving order
        compose.onNodeWithText("Reorder").performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Move Everyday Card up").performClick()
        compose.onNodeWithContentDescription("Save wallet order").performClick()
        assertEquals(listOf(2L, 1L, 3L), savedOrder)
    }

    @Test
    fun walletsCardScrollNeverOverlapsAmountAndBillingDates() {
        val wallets = listOf(
            Wallet(1, "Main Bank", WalletType.Bank, 1_260_000, numberEnding = "4821"),
            Wallet(2, "Everyday Card", WalletType.Card, -754_000, numberEnding = "9014", statementDay = 12, paymentDueDay = 28),
            Wallet(3, "UPI Wallet", WalletType.Digital, 52_850),
            Wallet(4, "Pocket Cash", WalletType.Cash, 13_700),
        )
        val ledger = Ledger("EUR", wallets, emptyList())
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                WalletsScreen(
                    ledger = ledger,
                    expandWalletsOnScroll = true,
                    onAddWallet = {},
                    onEditWallet = {},
                    onDeleteWallet = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Scroll in incremental steps and confirm the card balance never crosses or overlaps Bill date / Due date
        repeat(4) {
            compose.onNode(hasScrollAction()).performTouchInput {
                swipeUp(startY = height * 0.72f, endY = height * 0.54f, durationMillis = 200)
            }
            compose.waitForIdle()
            val balBounds = compose.onNodeWithText("-€7,540.00", useUnmergedTree = true).getUnclippedBoundsInRoot()
            val billBounds = compose.onNodeWithText("Bill date", useUnmergedTree = true).getUnclippedBoundsInRoot()
            val dueBounds = compose.onNodeWithText("Due date", useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertTrue("Expected balance bottom (${balBounds.bottom}) above Bill date top (${billBounds.top})", balBounds.bottom < billBounds.top)
            assertTrue("Expected balance bottom (${balBounds.bottom}) above Due date top (${dueBounds.top})", balBounds.bottom < dueBounds.top)
        }

        // Unfolded card cleanly clears the next wallet below it
        val finalBillValue = compose.onNodeWithText("Every 12th", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val finalDueValue = compose.onNodeWithText("Every 28th", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        val upiName = compose.onNodeWithText("UPI Wallet", useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(finalBillValue.bottom < upiName.top)
        assertTrue(finalDueValue.bottom < upiName.top)
    }

    @Test
    fun walletsReorderModeDoesNotLeaveExtraScrollSpaceAtBottom() {
        val wallets = (1..6).map { index ->
            Wallet(
                id = index.toLong(),
                name = "Wallet $index",
                type = if (index % 2 == 0) WalletType.Card else WalletType.Bank,
                openingBalance = index * 10_000L,
            )
        }
        val ledger = Ledger("EUR", wallets, emptyList())
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                WalletsScreen(
                    ledger = ledger,
                    onAddWallet = {},
                    onEditWallet = {},
                    onDeleteWallet = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        compose.onNodeWithText("Reorder").performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()

        // Scroll to the bottom of the reorder list using the outer padding margin
        repeat(4) {
            compose.onNode(hasScrollAction()).performTouchInput {
                swipe(
                    start = Offset(left + 8f, bottom - 24f),
                    end = Offset(left + 8f, top + 24f),
                    durationMillis = 150,
                )
            }
            compose.waitForIdle()
        }

        val listBounds = compose.onNode(hasScrollAction()).getUnclippedBoundsInRoot()
        val footerBounds = compose.onNodeWithText("Add another wallet", useUnmergedTree = true)
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val trailingGap = listBounds.bottom - footerBounds.bottom
        assertTrue("Expected footer near bottom of viewport in reorder mode, but gap was $trailingGap", trailingGap <= 48.dp)
    }

    @Test
    fun walletsReorderCancelSmoothlyAnimatesBackToSavedOrder() {
        val wallets = listOf(
            Wallet(1, "Main Bank", WalletType.Bank, 1_260_000),
            Wallet(2, "Everyday Card", WalletType.Card, -37_700),
            Wallet(3, "Pocket Cash", WalletType.Cash, 13_700),
        )
        val ledger = Ledger("EUR", wallets, emptyList())
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                WalletsScreen(
                    ledger = ledger,
                    onAddWallet = {},
                    onEditWallet = {},
                    onDeleteWallet = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        compose.onNodeWithText("Reorder").performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Move Pocket Cash up").performClick()
        compose.onNodeWithContentDescription("Move Pocket Cash up").performClick()
        compose.waitForIdle()

        val cashReorderTop = compose.onNodeWithText("Pocket Cash", useUnmergedTree = true).getUnclippedBoundsInRoot().top
        val bankReorderTop = compose.onNodeWithText("Main Bank", useUnmergedTree = true).getUnclippedBoundsInRoot().top
        assertTrue(cashReorderTop < bankReorderTop)

        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Cancel").performClick()
        compose.mainClock.advanceTimeBy(120)

        val cashMidTop = compose.onNodeWithText("Pocket Cash", useUnmergedTree = true).getUnclippedBoundsInRoot().top
        val bankMidTop = compose.onNodeWithText("Main Bank", useUnmergedTree = true).getUnclippedBoundsInRoot().top

        compose.mainClock.advanceTimeBy(1000)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()

        val bankFinalTop = compose.onNodeWithText("Main Bank", useUnmergedTree = true).getUnclippedBoundsInRoot().top
        val cardFinalTop = compose.onNodeWithText("Everyday Card", useUnmergedTree = true).getUnclippedBoundsInRoot().top
        val cashFinalTop = compose.onNodeWithText("Pocket Cash", useUnmergedTree = true).getUnclippedBoundsInRoot().top

        assertTrue("Expected Pocket Cash to animate partway down during cancel", cashMidTop > cashReorderTop && cashMidTop < cashFinalTop)
        assertTrue("Expected Main Bank to animate partway up during cancel", bankMidTop < bankReorderTop && bankMidTop > bankFinalTop)
        assertTrue(bankFinalTop < cardFinalTop && cardFinalTop < cashFinalTop)
    }

    @Test
    fun walletsReorderDragSmoothlyAnimatesDisplacedCard() {
        val wallets = listOf(
            Wallet(1, "Main Bank", WalletType.Bank, 1_260_000),
            Wallet(2, "Everyday Card", WalletType.Card, -37_700),
            Wallet(3, "Pocket Cash", WalletType.Cash, 13_700),
        )
        val ledger = Ledger("EUR", wallets, emptyList())
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                WalletsScreen(
                    ledger = ledger,
                    onAddWallet = {},
                    onEditWallet = {},
                    onDeleteWallet = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        compose.onNodeWithText("Reorder").performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()

        val bankBounds = compose.onNodeWithContentDescription("Wallet: Main Bank").getUnclippedBoundsInRoot()
        val cardBounds = compose.onNodeWithContentDescription("Wallet: Everyday Card").getUnclippedBoundsInRoot()
        val cardInitialTop = cardBounds.top
        val dragDistanceDp = cardBounds.top - bankBounds.top

        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Wallet: Main Bank").performTouchInput {
            val dragPx = dragDistanceDp.toPx()
            down(center)
            moveBy(Offset(0f, dragPx * 0.4f))
            moveBy(Offset(0f, dragPx * 0.4f))
        }
        compose.mainClock.advanceTimeBy(48)
        val cardMidTop = compose.onNodeWithContentDescription("Wallet: Everyday Card").getUnclippedBoundsInRoot().top

        compose.onNodeWithContentDescription("Wallet: Main Bank").performTouchInput {
            up()
        }
        compose.mainClock.advanceTimeBy(600)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()

        val cardFinalTop = compose.onNodeWithContentDescription("Wallet: Everyday Card").getUnclippedBoundsInRoot().top
        val bankFinalTop = compose.onNodeWithContentDescription("Wallet: Main Bank").getUnclippedBoundsInRoot().top

        assertTrue(
            "Expected displaced Everyday Card to animate partway up (initial=$cardInitialTop, mid=$cardMidTop, final=$cardFinalTop)",
            cardMidTop < cardInitialTop && cardMidTop > cardFinalTop,
        )
        assertTrue(cardFinalTop < bankFinalTop)
    }

    @Test
    fun walletsDoNotExpandOnScrollByDefault() {
        val wallets = listOf(
            Wallet(1, "Main Bank", WalletType.Bank, 1_260_000, numberEnding = "4821"),
            Wallet(2, "Everyday Card", WalletType.Card, -37_700, numberEnding = "9014"),
            Wallet(3, "UPI Wallet", WalletType.Digital, 52_850),
            Wallet(4, "Pocket Cash", WalletType.Cash, 13_700),
        )
        val ledger = Ledger("EUR", wallets, emptyList())
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                WalletsScreen(
                    ledger = ledger,
                    onAddWallet = {},
                    onEditWallet = {},
                    onDeleteWallet = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        val initialBankName = compose.onNodeWithText("Main Bank", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val initialCardName = compose.onNodeWithText("Everyday Card", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue((initialCardName.top - initialBankName.top) < 100.dp)

        // Swiping up should not unfold the stacked cards when expandWalletsOnScroll is false
        compose.onNode(hasScrollAction()).performTouchInput {
            swipeUp(startY = height * 0.80f, endY = height * 0.32f, durationMillis = 450)
        }
        compose.waitForIdle()

        val afterScrollBankName = compose.onNodeWithText("Main Bank", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val afterScrollCardName = compose.onNodeWithText("Everyday Card", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val afterScrollUpiName = compose.onNodeWithText("UPI Wallet", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue((afterScrollCardName.top - afterScrollBankName.top) < 100.dp)
        assertTrue((afterScrollUpiName.top - afterScrollCardName.top) < 100.dp)
        compose.onNodeWithContentDescription("Edit UPI Wallet").assertIsNotEnabled()
    }

    @Test
    fun homeHeroMergesHeaderAndCenteredBalanceWithScrollAndUpdates() {
        val initialLedger = Ledger(
            "USD",
            listOf(Wallet(1, "Everyday", WalletType.Bank, 125_000)),
            emptyList(),
        )
        val updatedLedger = Ledger(
            "USD",
            listOf(Wallet(1, "Everyday", WalletType.Bank, 250_000)),
            emptyList(),
        )
        var ledger by mutableStateOf(initialLedger)
        var openedProfile = false
        val safeTop = 36.dp
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                Dashboard(
                    profileName = "Aman",
                    ledger = ledger,
                    onOpen = { if (it == com.buildsbyaman.spendsense.ui.home.HomeDestination.Profile) openedProfile = true },
                    onAdd = {},
                    modifier = Modifier.fillMaxSize().padding(top = safeTop),
                )
            }
        }

        val listBounds = compose.onNode(hasScrollAction()).getUnclippedBoundsInRoot()
        val listCenterX = (listBounds.left.value + listBounds.right.value) / 2f
        assertTrue(listBounds.top >= safeTop)

        val greetingBounds = compose.onNodeWithText("Hello, Aman").assertIsDisplayed().getUnclippedBoundsInRoot()
        val avatarBounds = compose.onNodeWithContentDescription("Open profile").assertIsDisplayed().getUnclippedBoundsInRoot()
        val totalLabelBounds = compose.onNodeWithText("Total balance").assertIsDisplayed().getUnclippedBoundsInRoot()
        val amountBounds = compose.onNodeWithText("$1,250.00").assertIsDisplayed().getUnclippedBoundsInRoot()
        val subtitleBounds = compose.onNodeWithText("Across all your wallets").assertIsDisplayed().getUnclippedBoundsInRoot()

        // Greeting and profile avatar stay below safe-area inset and above centered balance text
        assertTrue(greetingBounds.top >= safeTop)
        assertTrue(avatarBounds.top >= safeTop)
        assertTrue(avatarBounds.left > greetingBounds.right)
        assertTrue(totalLabelBounds.top > greetingBounds.bottom)
        assertTrue(amountBounds.top > totalLabelBounds.bottom)
        assertTrue(subtitleBounds.top > amountBounds.bottom)
        assertEquals(listCenterX, (totalLabelBounds.left.value + totalLabelBounds.right.value) / 2f, 2f)
        assertEquals(listCenterX, (amountBounds.left.value + amountBounds.right.value) / 2f, 2f)
        assertEquals(listCenterX, (subtitleBounds.left.value + subtitleBounds.right.value) / 2f, 2f)

        // Updating ledger smoothly animates balance to the new formatted value
        compose.runOnUiThread { ledger = updatedLedger }
        compose.waitForIdle()
        compose.onNodeWithText("$2,500.00").assertIsDisplayed()

        // Scrolling down stops strictly after the balance disappears while locking the upper header
        tab("Categories").performClick()
        compose.waitForIdle()
        compose.onNode(hasScrollAction()).performTouchInput {
            swipeUp(startY = height * 0.85f, endY = height * 0.35f, durationMillis = 450)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Total balance").assertIsNotDisplayed()
        compose.onNodeWithText("$2,500.00").assertIsNotDisplayed()
        compose.onNodeWithText("Across all your wallets").assertIsNotDisplayed()
        val lockedGreeting = compose.onNodeWithText("Hello, Aman").assertIsDisplayed().getUnclippedBoundsInRoot()
        val lockedAvatar = compose.onNodeWithContentDescription("Open profile").assertIsDisplayed().getUnclippedBoundsInRoot()
        val lockedTabTop = tab("Categories").getUnclippedBoundsInRoot().top
        assertTrue(lockedGreeting.top >= safeTop)
        assertTrue(lockedAvatar.top >= safeTop)
        assertTrue(lockedTabTop > lockedGreeting.bottom)

        // Independent content scrolling keeps the collapsed header and tabs locked in position
        compose.onNode(hasScrollAction()).performTouchInput {
            swipeUp(startY = height * 0.85f, endY = height * 0.15f, durationMillis = 450)
        }
        compose.waitForIdle()
        assertEquals(lockedGreeting, compose.onNodeWithText("Hello, Aman").getUnclippedBoundsInRoot())
        assertEquals(lockedTabTop, tab("Categories").getUnclippedBoundsInRoot().top)

        // Scrolling back up to the top smoothly restores the full hero section without overlap
        repeat(2) {
            compose.onNode(hasScrollAction()).performTouchInput {
                swipeDown(startY = height * 0.20f, endY = height * 0.92f, durationMillis = 450)
            }
            compose.waitForIdle()
        }
        val restoredGreeting = compose.onNodeWithText("Hello, Aman").assertIsDisplayed().getUnclippedBoundsInRoot()
        val restoredTotal = compose.onNodeWithText("Total balance").assertIsDisplayed().getUnclippedBoundsInRoot()
        compose.onNodeWithText("$2,500.00").assertIsDisplayed()
        compose.onNodeWithText("Across all your wallets").assertIsDisplayed()
        assertTrue(restoredGreeting.top >= safeTop)
        assertTrue(restoredTotal.top > restoredGreeting.bottom)

        // Avatar click opens profile
        compose.onNodeWithContentDescription("Open profile").performClick()
        assertTrue(openedProfile)
    }

    @Test
    fun restoreConfirmDialogStatesMissingDetailsForExportedJson() {
        val ledger = Ledger(
            currencyCode = "USD",
            wallets = listOf(Wallet(1L, "Everyday", WalletType.Cash, 10_000L)),
            transactions = emptyList(),
        )
        var confirmed = false
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                RestoreConfirmDialogContent(
                    preview = PendingRestorePreview(
                        fileName = "spendsense-export-2026-12-07.json",
                        result = RestoredBackupResult(
                            ledger = ledger,
                            sourceLabel = "exported JSON",
                            missingDetails = listOf(
                                "Full bank account and card numbers (only last 4 digits are preserved)",
                                "Transactions (not included)",
                            ),
                        ),
                    ),
                    onDismiss = {},
                    onConfirm = { confirmed = true },
                )
            }
        }

        compose.onNodeWithText("What will be missing").assertIsDisplayed()
        compose.onNodeWithText("Full bank account and card numbers", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Transactions (not included)", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Restore").performClick()
        assertTrue(confirmed)
    }

    @Test
    fun profileScreenDisplaysThemeColorsRowAndOpensPicker() {
        val ledger = Ledger(
            currencyCode = "USD",
            wallets = listOf(Wallet(1L, "Cash", WalletType.Cash, 5_000L)),
            transactions = emptyList(),
        )
        var openedThemeColors = false
        compose.setContent {
            SpendsenseTheme(
                darkTheme = false,
                dynamicColor = false,
                primaryColorArgb = 0xFFBEDCF5L,
                secondaryColorArgb = 0xFFE67E22L,
            ) {
                ProfileScreen(
                    name = "Aman",
                    ledger = ledger,
                    settings = ProfileSettings(
                        primaryColorArgb = 0xFFBEDCF5L,
                        secondaryColorArgb = 0xFFE67E22L,
                    ),
                    onRename = {},
                    onSettingsChange = { true },
                    onOpenCurrency = {},
                    onOpenThemeColors = { openedThemeColors = true },
                    onOpenBackup = {},
                    onOpenRestore = {},
                )
            }
        }

        compose.onNodeWithText("Theme colors").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Ocean & Amber").assertIsDisplayed()
        compose.onNodeWithText("Theme colors").performClick()
        assertTrue(openedThemeColors)
    }

    @Test
    fun themeColorsScreenSupportsCuratedPalettesSpectrumHexAndReset() {
        var appliedPrimary: Long? = -1L
        var appliedSecondary: Long? = -1L
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                ThemeColorsScreen(
                    settings = ProfileSettings(),
                    onBack = {},
                    onApply = { primary, secondary ->
                        appliedPrimary = primary
                        appliedSecondary = secondary
                    },
                )
            }
        }

        compose.onNodeWithText("Theme colors").assertIsDisplayed()
        compose.onNodeWithText("Predefined · Default").assertIsDisplayed()
        compose.onNodeWithText("Apply colors").assertIsNotEnabled()

        // Predefined mode: pick a curated palette (custom spectrum is hidden)
        compose.onNodeWithText("Ocean & Amber").performScrollTo().performClick()
        compose.onNodeWithText("Predefined · Ocean & Amber").assertIsDisplayed()
        compose.onNodeWithText("Apply colors").assertIsEnabled()

        // Open the dropdown switcher and select Custom: predefined palettes are separated cleanly
        compose.onNode(hasText("Predefined") and hasClickAction()).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Custom").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Choose custom colors").assertIsDisplayed()
        compose.onNodeWithText("Rose & Plum").assertDoesNotExist()

        // Seed Custom from the selected preset, then customize Secondary on the spectrum & hex field
        compose.onNodeWithText("Use preset").performClick()
        compose.onNodeWithText("Secondary").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Color spectrum saturation and brightness")
            .performScrollTo()
            .performTouchInput {
                click(Offset(width * 0.7f, height * 0.25f))
            }
        compose.onNodeWithContentDescription("Hue spectrum slider")
            .performScrollTo()
            .performTouchInput {
                click(Offset(width * 0.35f, height * 0.5f))
            }
        compose.onNodeWithContentDescription("Hex color code")
            .performScrollTo()
            .performTextReplacement("10B981")
        compose.waitForIdle()
        compose.onNodeWithText("#10B981").assertIsDisplayed()

        // Switching back to Predefined via the dropdown keeps Ocean & Amber intact
        compose.onNode(hasText("Custom") and hasClickAction()).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Predefined").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Predefined · Ocean & Amber").assertIsDisplayed()

        // Switching back to Custom via the dropdown preserves the custom hex choice and applies it
        compose.onNode(hasText("Predefined") and hasClickAction()).performClick()
        compose.waitForIdle()
        compose.onNode(hasText("Custom") and hasClickAction()).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("#10B981").assertIsDisplayed()
        compose.onNodeWithText("Apply colors").performClick()
        assertEquals(0xFFBEDCF5L, appliedPrimary)
        assertEquals(0xFF10B981L, appliedSecondary)

        // Reset returns to Predefined · Default
        compose.onNodeWithText("Reset").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Predefined · Default").assertIsDisplayed()
        compose.onNodeWithText("Apply colors").assertIsNotEnabled()
    }

    @Test
    fun profileScreenResetsScrollToTopWhenClosedAndReopened() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "profile-scroll-reset-test-${UUID.randomUUID()}.db"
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

            compose.onNodeWithContentDescription("Open profile").performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("Profile.").fetchSemanticsNodes().isNotEmpty() &&
                    compose.onAllNodesWithText("Your personal space").fetchSemanticsNodes().isNotEmpty()
            }
            val initialTopBounds = compose.onNodeWithText("Your personal space").getUnclippedBoundsInRoot()

            compose.onNode(hasScrollAction()).performScrollToNode(hasText("Delete all data"))
            compose.onNodeWithText("Delete all data").assertIsDisplayed()

            compose.onNodeWithContentDescription("Back").performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("Hello, Aman").fetchSemanticsNodes().isNotEmpty()
            }

            compose.onNodeWithContentDescription("Open profile").performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("Profile.").fetchSemanticsNodes().isNotEmpty() &&
                    compose.onAllNodesWithText("Your personal space").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Your personal space").assertIsDisplayed()
            assertEquals(initialTopBounds, compose.onNodeWithText("Your personal space").getUnclippedBoundsInRoot())
        } finally {
            compose.waitForIdle()
            store.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun systemBackFromThemeColorsReturnsToProfileAndThenHome() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "theme-colors-back-test-${UUID.randomUUID()}.db"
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

            compose.onNodeWithContentDescription("Open profile").performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("Profile.").fetchSemanticsNodes().isNotEmpty()
            }

            compose.onNode(hasScrollAction()).performScrollToNode(hasText("Theme colors"))
            compose.onNodeWithText("Theme colors").performClick()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("Apply colors").fetchSemanticsNodes().isNotEmpty()
            }

            androidx.test.espresso.Espresso.pressBack()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("Profile.").fetchSemanticsNodes().isNotEmpty() &&
                    compose.onAllNodesWithText("Apply colors").fetchSemanticsNodes().isEmpty()
            }
            compose.onNodeWithText("Profile.").assertIsDisplayed()

            androidx.test.espresso.Espresso.pressBack()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("Hello, Aman").fetchSemanticsNodes().isNotEmpty() &&
                    compose.onAllNodesWithText("Profile.").fetchSemanticsNodes().isEmpty()
            }
            compose.onNodeWithText("Hello, Aman").assertIsDisplayed()
        } finally {
            compose.waitForIdle()
            store.close()
            context.deleteDatabase(databaseName)
        }
    }

    private fun tab(label: String) = compose.onNode(hasText(label) and hasClickAction())

    private fun swipeSection(toNextTab: Boolean) {
        compose.onNode(hasScrollAction()).performTouchInput {
            val left = Offset(width * 0.2f, height * 0.72f)
            val right = Offset(width * 0.8f, left.y)
            if (toNextTab) swipe(right, left, durationMillis = 350)
            else swipe(left, right, durationMillis = 350)
        }
    }

    private fun showDashboard(): YearMonth {
        val today = LocalDate.now()
        val transactionTime = today.atStartOfDay(ZoneId.systemDefault()).toInstant()
        val ledger = Ledger(
            "USD",
            listOf(Wallet(1, "Everyday", WalletType.Bank, 10_000)),
            listOf(Transaction(1, "Lunch", 2_500, TransactionType.Expense, "Food & drink", transactionTime, 1)),
        )
        compose.setContent {
            var selectedTab by remember { mutableStateOf(HomeSectionTab.Analytics) }
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                Dashboard(
                    profileName = "Aman",
                    ledger = ledger,
                    onOpen = {},
                    onAdd = {},
                    modifier = Modifier.fillMaxSize(),
                    activeTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                )
            }
        }
        return ledger.reportingMonth(today)
    }
}
