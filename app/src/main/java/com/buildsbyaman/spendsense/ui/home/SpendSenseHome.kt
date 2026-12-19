package com.buildsbyaman.spendsense.ui.home

import com.buildsbyaman.spendsense.ui.components.AppBackHandler as BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.ui.draw.blur
import com.buildsbyaman.spendsense.support.ReminderPrompt
import com.buildsbyaman.spendsense.support.SupportReminders
import com.buildsbyaman.spendsense.support.PlaySupportRepository
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.buildsbyaman.spendsense.demo.DemoDataSupport
import com.buildsbyaman.spendsense.finance.EntryPage
import com.buildsbyaman.spendsense.finance.EntryQuery
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.LedgerStore
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.finance.entryPage
import com.buildsbyaman.spendsense.notifications.ReminderPreferences
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.platform.AppEntry
import com.buildsbyaman.spendsense.preferences.ProfileSettings
import com.buildsbyaman.spendsense.ui.backup.ExportScreen
import com.buildsbyaman.spendsense.ui.backup.RestoreScreen
import com.buildsbyaman.spendsense.ui.backup.applyRestoredBackup
import com.buildsbyaman.spendsense.ui.backup.resetLocalData
import com.buildsbyaman.spendsense.ui.components.LedgerReportIndicator
import com.buildsbyaman.spendsense.ui.components.LedgerReportState
import com.buildsbyaman.spendsense.ui.components.LoadingSkeleton
import com.buildsbyaman.spendsense.ui.components.SkeletonBlock
import com.buildsbyaman.spendsense.ui.components.NavTransitionSpringDamping
import com.buildsbyaman.spendsense.ui.components.NavTransitionSpringStiffness
import com.buildsbyaman.spendsense.ui.components.TopSuccessToastHost
import com.buildsbyaman.spendsense.ui.components.TopToastMessage
import com.buildsbyaman.spendsense.ui.components.applePushContentTransform
import com.buildsbyaman.spendsense.ui.components.rememberLedgerReport
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.currency.CurrencyScreen
import com.buildsbyaman.spendsense.ui.guide.AppGuideOverlay
import com.buildsbyaman.spendsense.ui.guide.AppGuideStep
import com.buildsbyaman.spendsense.ui.guide.GuideAnchorRegistry
import com.buildsbyaman.spendsense.ui.guide.LocalGuideAnchorRegistry
import com.buildsbyaman.spendsense.ui.profile.ProfileScreen
import com.buildsbyaman.spendsense.ui.profile.ThemeColorsScreen
import com.buildsbyaman.spendsense.ui.reminders.NotificationSettingsScreen
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import com.buildsbyaman.spendsense.ui.transactions.HistoryPageSize
import com.buildsbyaman.spendsense.ui.transactions.HistoryScreen
import com.buildsbyaman.spendsense.ui.transactions.TransactionEditorScreen
import com.buildsbyaman.spendsense.ui.wallets.WalletEditorScreen
import com.buildsbyaman.spendsense.ui.wallets.WalletsScreen
import java.time.YearMonth
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class ProfileRoute(val stage: HomeRootStage) {
    Currency(HomeRootStage.Currency),
    ThemeColors(HomeRootStage.ThemeColors),
    Notifications(HomeRootStage.Notifications),
    Backup(HomeRootStage.Backup),
    Restore(HomeRootStage.Restore),
}

@Composable
internal fun SpendSenseHome(
    store: LedgerStore,
    profileName: String,
    profileSettings: ProfileSettings,
    onRename: (String) -> Unit,
    onProfileSettingsChange: (ProfileSettings) -> Boolean,
    onRestoredProfileSettingsChange: (ProfileSettings) -> Unit,
    onAuthenticateAppLock: (Boolean, (Boolean, String?) -> Unit) -> Unit = { _, done -> done(true, null) },
    onAllDataDeleted: () -> Unit = {},
    pendingEntry: AppEntry? = null,
    onEntryHandled: (AppEntry) -> Unit = {},
    onCancelWelcomeRestore: (() -> Unit)? = null,
    showNewUserGuide: Boolean = false,
    onNewUserGuideDismissed: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val undoSnackbars = remember { SnackbarHostState() }
    var ledger by remember { mutableStateOf<Ledger?>(null) }
    var startupOverview by remember { mutableStateOf<Ledger?>(null) }
    var dataVersion by remember { mutableLongStateOf(0L) }
    var loadError by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var screen by rememberSaveable { mutableStateOf(HomeDestination.Home) }
    val homeContentState = rememberSaveableStateHolder()
    var profileVisitId by rememberSaveable { mutableIntStateOf(0) }
    var homeTab by rememberSaveable { mutableStateOf(HomeSectionTab.Analytics) }
    var editor by rememberSaveable { mutableStateOf<Editor?>(null) }
    var profileRoute by rememberSaveable {
        mutableStateOf(if (onCancelWelcomeRestore == null) null else ProfileRoute.Restore)
    }
    var reminderSettings by remember { mutableStateOf(ReminderPreferences.load(context)) }
    var editId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var addTransactionAfterWallet by rememberSaveable { mutableStateOf(false) }
    var prefillType by rememberSaveable { mutableStateOf<TransactionType?>(null) }
    var prefillCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var editorError by remember { mutableStateOf<String?>(null) }
    var activeToast by remember { mutableStateOf<TopToastMessage?>(null) }
    var nextToastId by remember { mutableLongStateOf(1L) }
    var historyCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var historyType by rememberSaveable { mutableStateOf<TransactionType?>(null) }
    var historyMonthYear by rememberSaveable { mutableStateOf<Int?>(null) }
    var historyMonthValue by rememberSaveable { mutableStateOf<Int?>(null) }
    var historyAllTime by rememberSaveable { mutableStateOf(false) }
    var historyReferrer by rememberSaveable { mutableStateOf(HomeDestination.Home) }
    val guideAnchorRegistry = remember { GuideAnchorRegistry() }
    var autoGuideConsumed by rememberSaveable { mutableStateOf(false) }
    var guideStepIndex by rememberSaveable {
        mutableStateOf<Int?>(if (showNewUserGuide && onCancelWelcomeRestore == null) 0 else null)
    }

    LaunchedEffect(showNewUserGuide, onCancelWelcomeRestore) {
        if (showNewUserGuide && onCancelWelcomeRestore == null && !autoGuideConsumed && guideStepIndex == null) {
            guideStepIndex = 0
        }
    }

    val activeGuideStep = guideStepIndex?.let { AppGuideStep.entries.getOrNull(it) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var handledAutoLogVersion by remember { mutableLongStateOf(store.autoLogVersion.value) }
    val autoLogVersion by store.autoLogVersion.collectAsState()
    var resumeRefresh by remember { mutableIntStateOf(0) }
    val requiresFullLedger = screen == HomeDestination.Profile || profileRoute != null
    LaunchedEffect(store, reload) {
        loadError = false
        if (ledger != null) return@LaunchedEffect
        try {
            store.syncDueSubscriptions()
            val refreshedVersion = store.autoLogVersion.value
            startupOverview = store.loadOverview()
            handledAutoLogVersion = refreshedVersion
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            loadError = true
        }
    }
    DisposableEffect(lifecycleOwner, store) {
        var firstResume = true
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (firstResume) {
                    firstResume = false
                } else {
                    scope.launch {
                        try {
                            store.syncDueSubscriptions()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            // Keep the existing overview available.
                        }
                        resumeRefresh++
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val hasOverview = startupOverview != null
    LaunchedEffect(store, autoLogVersion, dataVersion, saving, hasOverview, resumeRefresh) {
        if (!hasOverview || saving || autoLogVersion == handledAutoLogVersion) return@LaunchedEffect
        val version = dataVersion
        try {
            val fullLedger = if (ledger != null) store.load() else null
            val overview = fullLedger ?: store.loadOverview()
            if (version == dataVersion && !saving) {
                startupOverview = overview
                if (fullLedger != null) ledger = fullLedger
                handledAutoLogVersion = autoLogVersion
                dataVersion++
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Keep the version pending so the next resume can retry it.
        }
    }
    LaunchedEffect(store, reload, requiresFullLedger, hasOverview, dataVersion) {
        if (!requiresFullLedger || !hasOverview || ledger != null) return@LaunchedEffect
        loadError = false
        val versionAtStart = dataVersion
        try {
            val loaded = store.load()
            if (dataVersion == versionAtStart) ledger = loaded
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            loadError = true
        }
    }

    var prefetchedHistory by remember(dataVersion) { mutableStateOf<EntryPage?>(null) }
    val overviewReady = startupOverview != null || ledger != null
    LaunchedEffect(store, dataVersion, screen, overviewReady) {
        if (overviewReady && screen == HomeDestination.Home && prefetchedHistory == null) {
            delay(250)
            try {
                prefetchedHistory = store.entryPage(EntryQuery(), after = null, limit = HistoryPageSize)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // History retries through its normal load path.
            }
        }
    }

    fun open(destination: HomeDestination) {
        if (destination == HomeDestination.Profile && screen != HomeDestination.Profile) {
            homeContentState.removeState("dest-${HomeDestination.Profile.name}-$profileVisitId")
            profileVisitId++
        }
        historyCategory = null
        historyType = null
        historyMonthYear = null
        historyMonthValue = null
        historyAllTime = false
        editorError = null
        screen = destination
    }

    val filteredHistory = screen == HomeDestination.History && historyCategory != null
    val hasProfileSubScreen = profileRoute != null
    val goBack = { open(if (filteredHistory) historyReferrer else HomeDestination.Home) }
    BackHandler(
        enabled = editor == null && !hasProfileSubScreen && screen != HomeDestination.Home,
        onBack = goBack,
    )

    fun edit(
        target: Editor,
        id: Long? = null,
        continueToTransaction: Boolean = false,
        initialType: TransactionType? = null,
        initialCategory: String? = null,
    ) {
        editId = id
        addTransactionAfterWallet = continueToTransaction
        prefillType = initialType
        prefillCategory = initialCategory
        editorError = null
        editor = target
    }

    fun startAppGuide() {
        historyCategory = null
        historyType = null
        historyMonthYear = null
        historyMonthValue = null
        historyAllTime = false
        editorError = null
        editor = null
        profileRoute = null
        screen = HomeDestination.Home
        homeTab = HomeSectionTab.Analytics
        guideStepIndex = 0
    }

    fun finishAppGuide() {
        guideStepIndex = null
        autoGuideConsumed = true
        historyCategory = null
        historyType = null
        historyMonthYear = null
        historyMonthValue = null
        historyAllTime = false
        screen = HomeDestination.Home
        homeTab = HomeSectionTab.Analytics
        onNewUserGuideDismissed()
    }

    LaunchedEffect(activeGuideStep) {
        val step = activeGuideStep ?: return@LaunchedEffect
        editor = null
        profileRoute = null
        open(step.destination)
        step.homeTab?.let { homeTab = it }
    }

    LaunchedEffect(ledger, startupOverview, pendingEntry, saving, profileRoute) {
        val request = pendingEntry ?: return@LaunchedEffect
        val current = ledger ?: startupOverview ?: return@LaunchedEffect
        if (saving || profileRoute == ProfileRoute.Backup || profileRoute == ProfileRoute.Restore) return@LaunchedEffect
        onEntryHandled(request)
        profileRoute = null
        editor = null
        openedTransaction = null
        when (request) {
            AppEntry.Wallets -> open(HomeDestination.Wallets)
            AppEntry.Budgets, AppEntry.Subscriptions -> {
                open(HomeDestination.Home)
                homeTab = if (request == AppEntry.Budgets) HomeSectionTab.Budgets else HomeSectionTab.Subscriptions
            }
            AppEntry.Expense, AppEntry.Income, AppEntry.Transfer -> {
                open(HomeDestination.Home)
                val requiredWallets = if (request == AppEntry.Transfer) 2 else 1
                if (current.wallets.size < requiredWallets) {
                    edit(Editor.Wallet, continueToTransaction = true, initialType = request.transactionType)
                } else {
                    edit(Editor.Transaction, initialType = request.transactionType)
                }
            }
        }
    }

    fun showSuccessToast(message: String) {
        activeToast = TopToastMessage(id = nextToastId++, text = message)
    }

    fun update(
        nextEditor: Editor? = null,
        successMessage: String? = null,
        overviewOnly: Boolean = false,
        operation: suspend () -> Ledger,
    ) {
        if (saving) return
        saving = true
        editorError = null
        scope.launch {
            try {
                val changed = operation()
                if (overviewOnly) {
                    startupOverview = changed
                    ledger = null
                } else {
                    ledger = changed
                }
                dataVersion++
                addTransactionAfterWallet = nextEditor == Editor.Wallet && addTransactionAfterWallet
                if (nextEditor == null) {
                    prefillType = null
                    prefillCategory = null
                }
                editor = nextEditor
                if (successMessage != null) {
                    showSuccessToast(successMessage)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                val message = "Couldn’t save the change. Please try again."
                editorError = message
                if (editor == null && screen != HomeDestination.Wallets) {
                    undoSnackbars.currentSnackbarData?.dismiss()
                    scope.launch { undoSnackbars.showSnackbar(message) }
                }
            } finally {
                saving = false
            }
        }
    }

    val canUseOverview = !requiresFullLedger
    fun updateOverview(nextEditor: Editor? = null, successMessage: String? = null, operation: suspend () -> Ledger) {
        update(nextEditor, successMessage, canUseOverview, operation)
    }

    val showFloatingNav = screen in PrimaryDestinations && !filteredHistory
    val backdropLayer = rememberGraphicsLayer()
    val navBarBottomInset = WindowInsets.navigationBars.union(WindowInsets.displayCutout)
        .asPaddingValues().calculateBottomPadding()

    var showSupport by rememberSaveable { mutableStateOf(false) }
    val billingState by remember(context) { PlaySupportRepository.get(context).state }.collectAsState()
    val reminderEligible = remember(SupportReminders.visible) { SupportReminders.eligible(context) }
    val showReminder = reminderEligible && SupportReminders.visible && billingState.purchasesChecked &&
        !billingState.busy && !billingState.pendingPurchase && overviewReady && screen == HomeDestination.Home &&
        editor == null && !hasProfileSubScreen && guideStepIndex == null && pendingEntry == null && !saving
    LaunchedEffect(showReminder) {
        if (showReminder) SupportReminders.shown(context)
    }
    ReminderPrompt(
        visible = showReminder || showSupport,
        onOptOut = { SupportReminders.setEnabled(context, false) },
        onSupport = {
            SupportReminders.dismiss()
            showSupport = true
        },
        onDismiss = {
            if (showSupport) showSupport = false else SupportReminders.dismiss()
        },
        checkout = showSupport,
    )

    Scaffold(
        modifier = if (showReminder) Modifier.blur(12.dp) else Modifier,
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
        containerColor = DashboardCanvas,
        contentColor = DashboardInk,
    ) { insets ->
        val layoutDirection = LocalLayoutDirection.current
        val content = Modifier
            .fillMaxSize()
            .padding(
                start = insets.calculateStartPadding(layoutDirection),
                top = insets.calculateTopPadding(),
                end = insets.calculateEndPadding(layoutDirection),
            )
            .consumeWindowInsets(insets)
        val dataSource = ledger ?: startupOverview
        val data = remember(dataSource, profileSettings.monthStartDay) {
            dataSource?.copy(monthStartDay = profileSettings.monthStartDay)
        }
        if (data == null) {
            if (onCancelWelcomeRestore != null) {
                BackHandler(onBack = onCancelWelcomeRestore)
            }
            HomeLedgerLoading(content.padding(bottom = navBarBottomInset), loadError) { reload++ }
            return@Scaffold
        }

        val add = { edit(if (data.wallets.isEmpty()) Editor.Wallet else Editor.Transaction) }
        val openTransaction = { transaction: Transaction ->
            openedTransaction = transaction
            edit(Editor.Transaction, transaction.id)
        }
        val deleteTransaction: (Transaction) -> Unit = { transaction ->
            updateOverview {
                val (changedLedger, deleted) = store.deleteTransactionWithUndo(transaction.id, includeTransactions = !canUseOverview)
                undoSnackbars.currentSnackbarData?.dismiss()
                scope.launch {
                    val result = undoSnackbars.showSnackbar(
                        "Transaction deleted", actionLabel = "Undo", duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        updateOverview(successMessage = "Transaction restored") { store.undoTransactionDeletion(deleted, includeTransactions = !canUseOverview) }
                    }
                }
                changedLedger
            }
        }
        val currentNavKey = ScreenNavKey(destination = screen, filteredHistory = filteredHistory)
        val currentStage = profileRoute?.stage ?: when {
            editor == Editor.Transaction && data.wallets.isNotEmpty() -> HomeRootStage.TransactionEditor(
                editId = editId,
                prefillType = prefillType,
                prefillCategory = prefillCategory,
            )
            editor == Editor.Wallet -> HomeRootStage.WalletEditor(editId = editId)
            else -> HomeRootStage.Destination(currentNavKey)
        }
        val closeTransactionEditor = {
            if (!saving) {
                prefillType = null
                prefillCategory = null
                openedTransaction = null
                editor = null
            }
        }
        val closeWalletEditor = {
            if (!saving) {
                addTransactionAfterWallet = false
                editor = null
            }
        }
        BackHandler(
            enabled = currentStage is HomeRootStage.TransactionEditor,
            onBack = closeTransactionEditor,
        )
        BackHandler(
            enabled = currentStage is HomeRootStage.WalletEditor,
            onBack = closeWalletEditor,
        )

        val reducedMotion = rememberReducedMotion()
        val layoutSign = if (layoutDirection == LayoutDirection.Rtl) -1 else 1
        CompositionLocalProvider(LocalGuideAnchorRegistry provides guideAnchorRegistry) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxSize().drawWithContent {
                    backdropLayer.record { this@drawWithContent.drawContent() }
                    drawLayer(backdropLayer)
                }
            ) {
                AnimatedContent(
                    targetState = currentStage,
                    modifier = Modifier.fillMaxSize().matchAppRefreshRate(),
                    contentKey = { it },
                    transitionSpec = {
                        val fromDest = (initialState as? HomeRootStage.Destination)?.key
                        val toDest = (targetState as? HomeRootStage.Destination)?.key
                        val primaryToPrimary =
                            fromDest != null &&
                                toDest != null &&
                                fromDest.destination in PrimaryDestinations &&
                                toDest.destination in PrimaryDestinations &&
                                !fromDest.filteredHistory &&
                                !toDest.filteredHistory
                        if (primaryToPrimary) {
                            if (reducedMotion) {
                                (EnterTransition.None togetherWith ExitTransition.None)
                                    .using(SizeTransform(clip = true))
                            } else {
                                val slideSpec = spring<IntOffset>(
                                    dampingRatio = NavTransitionSpringDamping,
                                    stiffness = NavTransitionSpringStiffness,
                                    visibilityThreshold = IntOffset.VisibilityThreshold,
                                )
                                val enterFadeSpec = spring<Float>(
                                    dampingRatio = 1f,
                                    stiffness = 460f,
                                )
                                val exitFadeSpec = spring<Float>(
                                    dampingRatio = 1f,
                                    stiffness = 560f,
                                )
                                val direction = if (
                                    toDest.destination.ordinal >= fromDest.destination.ordinal
                                ) {
                                    1
                                } else {
                                    -1
                                }
                                val dirSign = direction * layoutSign
                                val enter = slideInHorizontally(slideSpec) { fullWidth ->
                                    (dirSign * fullWidth * 0.22f).roundToInt()
                                } + fadeIn(enterFadeSpec)
                                val exit = slideOutHorizontally(slideSpec) { fullWidth ->
                                    (-dirSign * fullWidth * 0.09f).roundToInt()
                                } + fadeOut(exitFadeSpec)
                                (enter togetherWith exit).apply {
                                    targetContentZIndex = 1f
                                }.using(SizeTransform(clip = true))
                            }
                        } else {
                            val isPush = when {
                                toDest == null -> true
                                fromDest == null -> false
                                else ->
                                    toDest.destination == HomeDestination.Profile ||
                                        toDest.filteredHistory
                            }
                            applePushContentTransform(
                                isPush = isPush,
                                layoutDirection = layoutDirection,
                                reducedMotion = reducedMotion,
                            )
                        }
                    },
                    label = "HomeScreenTransition",
                ) { stage ->
                    val needsFullLedger = when (stage) {
                        is HomeRootStage.Destination -> stage.key.destination == HomeDestination.Profile
                        HomeRootStage.Currency, HomeRootStage.Notifications,
                        HomeRootStage.Backup, HomeRootStage.Restore -> true
                        else -> false
                    }
                    if (needsFullLedger && ledger == null) {
                        if (stage !is HomeRootStage.Destination) {
                            BackHandler {
                                if (stage == HomeRootStage.Restore && onCancelWelcomeRestore != null) {
                                    onCancelWelcomeRestore()
                                } else {
                                    profileRoute = null
                                }
                            }
                        }
                        HomeLedgerLoading(
                            modifier = Modifier.fillMaxSize().background(DashboardCanvas)
                                .padding(insets).consumeWindowInsets(insets),
                            loadError = loadError,
                            onRetry = { reload++ },
                        )
                        return@AnimatedContent
                    }
                    when (stage) {
                        HomeRootStage.Currency -> {
                            Box(Modifier.fillMaxSize().background(DashboardCanvas)) {
                                CurrencyScreen(
                                    ledger = data,
                                    modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets),
                                    onBack = { profileRoute = null },
                                ) { selection ->
                                    ledger = store.setCurrency(
                                        source = data.currencyCode,
                                        code = selection.code,
                                        enteredRate = selection.rate,
                                        convert = selection.convert,
                                        customSymbol = selection.customSymbol,
                                        customDigits = selection.customDigits,
                                        inverseRate = selection.inverseRate,
                                    )
                                    dataVersion++
                                    profileRoute = null
                                    showSuccessToast("Currency updated to ${selection.code}")
                                }
                            }
                        }
                        HomeRootStage.ThemeColors -> {
                            Box(Modifier.fillMaxSize().background(DashboardCanvas)) {
                                ThemeColorsScreen(
                                    settings = profileSettings,
                                    modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets),
                                    onBack = { profileRoute = null },
                                    onApply = { primaryArgb, secondaryArgb ->
                                        if (
                                            onProfileSettingsChange(
                                                profileSettings.copy(
                                                    primaryColorArgb = primaryArgb,
                                                    secondaryColorArgb = secondaryArgb,
                                                ),
                                            )
                                        ) {
                                            profileRoute = null
                                            showSuccessToast("Theme colors updated")
                                        }
                                    },
                                )
                            }
                        }
                        HomeRootStage.Notifications -> {
                            Box(Modifier.fillMaxSize().background(DashboardCanvas)) {
                                NotificationSettingsScreen(
                                    initialSettings = reminderSettings,
                                    onSettingsSaved = { saved ->
                                        reminderSettings = saved
                                        showSuccessToast(
                                            if (saved.enabled) "Reminder saved" else "Reminders turned off"
                                        )
                                    },
                                    onBack = { profileRoute = null },
                                    modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets),
                                    hasCardBillDate = data.wallets.any {
                                        it.type == WalletType.Card && it.statementDay != null
                                    },
                                    hasCardDueDate = data.wallets.any {
                                        it.type == WalletType.Card && it.paymentDueDay != null
                                    },
                                    onTestSent = { showSuccessToast("Test notification sent") },
                                )
                            }
                        }
                        HomeRootStage.Backup -> {
                            Box(Modifier.fillMaxSize().background(DashboardCanvas)) {
                                ExportScreen(
                                    ledger = data,
                                    profileName = profileName,
                                    profileSettings = profileSettings,
                                    reminderSettings = reminderSettings,
                                    queryStore = store,
                                    dataVersion = dataVersion,
                                    modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets),
                                    onExportSuccess = ::showSuccessToast,
                                    onBack = { profileRoute = null },
                                )
                            }
                        }
                        HomeRootStage.Restore -> {
                            Box(Modifier.fillMaxSize().background(DashboardCanvas)) {
                                RestoreScreen(
                                    ledger = data,
                                    modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets),
                                    onBack = { onCancelWelcomeRestore?.invoke() ?: run { profileRoute = null } },
                                    onRestoreSuccess = { message ->
                                        profileRoute = null
                                        showSuccessToast(message)
                                    },
                                    onRestore = { restoredResult ->
                                        applyRestoredBackup(
                                            context = context,
                                            store = store,
                                            restoredResult = restoredResult,
                                            profileName = profileName,
                                            profileSettings = profileSettings,
                                            isWelcomeRestore = onCancelWelcomeRestore != null,
                                            onLedgerUpdated = { savedLedger ->
                                                ledger = savedLedger
                                                dataVersion++
                                            },
                                            onRename = onRename,
                                            onRestoredProfileSettingsChange = onRestoredProfileSettingsChange,
                                            onReminderSettingsUpdated = { restoredReminder ->
                                                reminderSettings = restoredReminder
                                            },
                                        )
                                    },
                                )
                            }
                        }
                        is HomeRootStage.TransactionEditor -> {
                            val tappedTransaction = openedTransaction?.takeIf { it.id == stage.editId }
                            val transactionReport = rememberLedgerReport(
                                stage.editId != null && tappedTransaction == null, store, stage.editId, dataVersion,
                            ) {
                                checkNotNull(store.loadTransaction(checkNotNull(stage.editId)))
                            }
                            val transaction = tappedTransaction ?: (transactionReport as? LedgerReportState.Ready)?.value
                            var rememberedTransaction by remember(stage.editId) { mutableStateOf(transaction) }
                            if (transaction != null) {
                                rememberedTransaction = transaction
                            }
                            val effectiveTransaction = transaction ?: rememberedTransaction
                            Box(Modifier.fillMaxSize().background(DashboardCanvas), contentAlignment = Alignment.Center) {
                                if (stage.editId == null || effectiveTransaction != null) TransactionEditorScreen(
                                    ledger = data,
                                    existing = effectiveTransaction,
                                    saving = saving,
                                    error = editorError,
                                    onBack = closeTransactionEditor,
                                    onSave = {
                                        val msg = if (effectiveTransaction == null) "Transaction saved" else "Transaction updated"
                                        val overviewOnly = canUseOverview
                                        update(successMessage = msg, overviewOnly = overviewOnly) {
                                            store.saveTransaction(it, includeTransactions = !overviewOnly)
                                        }
                                    },
                                    onDelete = {
                                        effectiveTransaction?.let { entry ->
                                            deleteTransaction(entry)
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets),
                                    initialType = stage.prefillType,
                                    initialCategory = stage.prefillCategory,
                                ) else LedgerReportIndicator(transactionReport) {
                                    LoadingSkeleton(
                                        "Loading transaction",
                                        Modifier.align(Alignment.TopCenter).widthIn(max = 560.dp)
                                            .fillMaxWidth().padding(insets).padding(24.dp),
                                    ) {
                                        SkeletonBlock(Modifier.fillMaxWidth(0.45f).height(24.dp))
                                        SkeletonBlock(Modifier.fillMaxWidth(0.6f).height(44.dp))
                                        repeat(3) {
                                            SkeletonBlock(Modifier.fillMaxWidth().height(56.dp), DashboardCard)
                                        }
                                    }
                                }
                            }
                        }
                        is HomeRootStage.WalletEditor -> {
                            val wallet = data.wallets.firstOrNull { it.id == stage.editId }
                            Box(Modifier.fillMaxSize().background(DashboardCanvas)) {
                                androidx.compose.runtime.key(stage.editId, if (addTransactionAfterWallet) data.wallets.size else 0) {
                                    WalletEditorScreen(
                                        ledger = data,
                                        existing = wallet,
                                        saving = saving,
                                        error = editorError,
                                        onDismiss = closeWalletEditor,
                                        loadNumber = store::loadWalletNumber,
                                        modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets),
                                        onSave = { walletToSave, number ->
                                            val nextEditor = when {
                                                !addTransactionAfterWallet -> null
                                                prefillType == TransactionType.Transfer && data.wallets.isEmpty() -> Editor.Wallet
                                                else -> Editor.Transaction
                                            }
                                            val msg = if (wallet == null) "Wallet saved" else "Wallet updated"
                                            updateOverview(nextEditor, successMessage = msg) {
                                                store.saveWallet(walletToSave, number, includeTransactions = !canUseOverview)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        is HomeRootStage.Destination -> {
                            val targetKey = stage.key
                            val screenHasFloatingNav = targetKey.destination in PrimaryDestinations &&
                                !targetKey.filteredHistory
                            val screenClearance = if (screenHasFloatingNav) {
                                96.dp + navBarBottomInset
                            } else {
                                navBarBottomInset
                            }
                            val saveableKey = when {
                                targetKey.filteredHistory ->
                                    "filtered-History-${historyType?.name}-$historyCategory"
                                targetKey.destination == HomeDestination.Profile ->
                                    "dest-${targetKey.destination.name}-$profileVisitId"
                                else -> "dest-${targetKey.destination.name}"
                            }
                            CompositionLocalProvider(LocalFloatingNavClearance provides screenClearance) {
                                homeContentState.SaveableStateProvider(saveableKey) {
                                    when (targetKey.destination) {
                                        HomeDestination.Home -> Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(DashboardCanvas),
                                        ) {
                                            val statusBarColor =
                                                if (LocalDashboardDark.current) DashboardCanvas else Color.White
                                            Spacer(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(insets.calculateTopPadding())
                                                    .background(statusBarColor),
                                            )
                                            Dashboard(
                                                profileName = profileName,
                                                ledger = data,
                                                onOpen = ::open,
                                                onAdd = add,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                                    .padding(
                                                        start = insets.calculateStartPadding(layoutDirection),
                                                        end = insets.calculateEndPadding(layoutDirection),
                                                    )
                                                    .consumeWindowInsets(insets),
                                                activeTab = homeTab,
                                                queryStore = store,
                                                dataVersion = dataVersion,
                                                onSelectTab = { homeTab = it },
                                                avatarFile = profileSettings.avatarFile,
                                                saving = saving,
                                                error = editorError,
                                                onOpenCategory = { category, type, filterMonth ->
                                                    historyCategory = category
                                                    historyType = type
                                                    historyMonthYear = filterMonth?.year
                                                    historyMonthValue = filterMonth?.monthValue
                                                    historyAllTime = filterMonth == null
                                                    historyReferrer = HomeDestination.Home
                                                    homeTab = HomeSectionTab.Analytics
                                                    screen = HomeDestination.History
                                                },
                                                onSaveCategory = { existingName, type, name, iconKey, colorArgb ->
                                                    val msg = if (existingName == null) "Category saved" else "Category updated"
                                                    updateOverview(successMessage = msg) {
                                                        store.saveCategory(existingName, type, name, iconKey, colorArgb, includeTransactions = !canUseOverview)
                                                    }
                                                },
                                                onDeleteCategory = { type, name ->
                                                    updateOverview { store.deleteCategory(type, name, includeTransactions = !canUseOverview) }
                                                },
                                                onRestoreDefaultCategories = { type ->
                                                    updateOverview(successMessage = "Default categories restored") {
                                                        store.restoreHiddenCategories(type, includeTransactions = !canUseOverview)
                                                    }
                                                },
                                                onSaveCategoryOrder = { type, orderedNames ->
                                                    updateOverview(successMessage = "Category order saved") {
                                                        store.saveCategoryOrder(type, orderedNames, includeTransactions = !canUseOverview)
                                                    }
                                                },
                                                onClearCategoryOrder = { type ->
                                                    updateOverview { store.clearCategoryOrder(type, includeTransactions = !canUseOverview) }
                                                },
                                                onSaveBudget = { budget ->
                                                    val msg = if (budget.id == 0L) "Budget saved" else "Budget updated"
                                                    updateOverview(successMessage = msg) { store.saveBudget(budget, includeTransactions = !canUseOverview) }
                                                },
                                                onDeleteBudget = { id -> updateOverview { store.deleteBudget(id, includeTransactions = !canUseOverview) } },
                                                onSaveSubscription = { subscription ->
                                                    val msg = if (subscription.id == 0L) {
                                                        "Subscription saved"
                                                    } else {
                                                        "Subscription updated"
                                                    }
                                                    updateOverview(successMessage = msg) { store.saveSubscription(subscription, includeTransactions = !canUseOverview) }
                                                },
                                                onDeleteSubscription = { id -> updateOverview { store.deleteSubscription(id, includeTransactions = !canUseOverview) } },
                                                forceHeroExpanded = activeGuideStep == AppGuideStep.HomeHero,
                                            )
                                        }
                                        HomeDestination.History -> {
                                            val categoryMonth = if (historyMonthYear != null && historyMonthValue != null) {
                                                YearMonth.of(historyMonthYear!!, historyMonthValue!!)
                                            } else {
                                                null
                                            }
                                            HistoryScreen(
                                                ledger = data,
                                                modifier = content,
                                                categoryFilter = historyCategory,
                                                categoryType = historyType,
                                                categoryMonth = categoryMonth,
                                                categoryAllTime = historyAllTime,
                                                onBack = goBack.takeIf { targetKey.filteredHistory },
                                                onAdd = add,
                                                onTransaction = openTransaction,
                                                showAddInHeader = !screenHasFloatingNav,
                                                onDeleteTransaction = deleteTransaction,
                                                queryStore = store,
                                                dataVersion = dataVersion,
                                                firstPage = prefetchedHistory,
                                            )
                                        }
                                        HomeDestination.Wallets -> WalletsScreen(
                                            ledger = data,
                                            modifier = content,
                                            saving = saving,
                                            error = editorError,
                                            expandWalletsOnScroll = profileSettings.expandWalletsOnScroll,
                                            onAddWallet = { edit(Editor.Wallet) },
                                            onEditWallet = { wallet -> edit(Editor.Wallet, wallet.id) },
                                            onDeleteWallet = { wallet -> updateOverview { store.deleteWallet(wallet.id, includeTransactions = !canUseOverview) } },
                                            onMoveSubscriptionsAndDelete = { wallet, replacement ->
                                                updateOverview { store.deleteWallet(wallet.id, replacement, includeTransactions = !canUseOverview) }
                                            },
                                            loadTransactionCount = store::countWalletTransactions,
                                            onSaveOrder = { orderedIds ->
                                                updateOverview(successMessage = "Wallet order saved") {
                                                    store.saveWalletOrder(orderedIds, includeTransactions = !canUseOverview)
                                                }
                                            },
                                        )
                                        HomeDestination.Profile -> ProfileScreen(
                                            name = profileName,
                                            ledger = data,
                                            settings = profileSettings,
                                            modifier = content,
                                            onRename = onRename,
                                            onSettingsChange = onProfileSettingsChange,
                                            onAuthenticateAppLock = onAuthenticateAppLock,
                                            onOpenCurrency = { profileRoute = ProfileRoute.Currency },
                                            onOpenThemeColors = { profileRoute = ProfileRoute.ThemeColors },
                                            onOpenNotifications = { profileRoute = ProfileRoute.Notifications },
                                            onOpenBackup = { profileRoute = ProfileRoute.Backup },
                                            onOpenRestore = { profileRoute = ProfileRoute.Restore },
                                            onOpenGuide = ::startAppGuide,
                                            onLedgerUpdated = {
                                                ledger = it
                                                dataVersion++
                                            },
                                            onDeleteAllData = {
                                                undoSnackbars.currentSnackbarData?.dismiss()
                                                resetLocalData(context, store)
                                                onAllDataDeleted()
                                                onAllDataDeleted()
                                            },
                                            onSavedToast = ::showSuccessToast,
                                            reminderSummary = reminderSettings.shortSummary(),
                                            onBack = goBack,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            FloatingNavOverlay(
                visible = showFloatingNav && currentStage is HomeRootStage.Destination,
                active = screen,
                destinations = PrimaryDestinations,
                backdropLayer = backdropLayer,
                onSelect = ::open,
                modifier = Modifier.align(Alignment.BottomCenter),
                trailingButton = {
                    AddTransactionButton(enabled = !saving && editor == null) {
                        if (data.wallets.isEmpty()) {
                            edit(Editor.Wallet, continueToTransaction = true)
                        } else {
                            edit(Editor.Transaction)
                        }
                    }
                },
            )

            if (guideStepIndex != null && currentStage is HomeRootStage.Destination) {
                AppGuideOverlay(
                    stepIndex = guideStepIndex!!,
                    anchorRegistry = guideAnchorRegistry,
                    onStepChange = { guideStepIndex = it },
                    onFinish = ::finishAppGuide,
                    modifier = Modifier.zIndex(9f),
                )
            }

            SnackbarHost(
                hostState = undoSnackbars,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = navBarBottomInset + if (showFloatingNav) 82.dp else 8.dp)
                    .zIndex(10f),
            )

            TopSuccessToastHost(
                toast = activeToast,
                onDismiss = { activeToast = null },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        top = insets.calculateTopPadding() + 8.dp,
                        start = 20.dp,
                        end = 20.dp,
                    )
                    .zIndex(10f),
            )
        }
        }
    }
}

@Composable
private fun HomeLedgerLoading(
    modifier: Modifier,
    loadError: Boolean,
    onRetry: () -> Unit,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        if (loadError) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Couldn’t load your finances.", style = dashboardType(16, true))
                TextButton(onClick = onRetry) { Text("Try again") }
            }
        } else {
            LoadingSkeleton(
                "Loading your finances",
                Modifier.align(Alignment.TopCenter).widthIn(max = 560.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(24.dp),
            ) {
                SkeletonBlock(Modifier.size(44.dp))
                SkeletonBlock(Modifier.fillMaxWidth(0.48f).height(22.dp))
                SkeletonBlock(Modifier.fillMaxWidth(0.66f).height(42.dp))
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    repeat(4) {
                        SkeletonBlock(Modifier.weight(1f).height(34.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                SkeletonBlock(Modifier.fillMaxWidth(0.44f).height(20.dp))
                SkeletonBlock(Modifier.fillMaxWidth().height(160.dp), DashboardCard)
            }
        }
    }
}
