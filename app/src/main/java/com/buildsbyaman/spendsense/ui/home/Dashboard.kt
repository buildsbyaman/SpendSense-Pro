package com.buildsbyaman.spendsense.ui.home

import com.buildsbyaman.spendsense.ui.components.AppBackHandler as BackHandler
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.tween
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn




import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.buildsbyaman.spendsense.finance.Budget
import com.buildsbyaman.spendsense.finance.EntryQuery
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.LedgerStore
import com.buildsbyaman.spendsense.finance.ReportingTypes
import com.buildsbyaman.spendsense.finance.Subscription
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.finance.analyticsReport
import com.buildsbyaman.spendsense.finance.budgetReport
import com.buildsbyaman.spendsense.finance.calculateBalances
import com.buildsbyaman.spendsense.finance.entryGroups
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.ui.analytics.AnalyticsSectionOverlays
import com.buildsbyaman.spendsense.ui.analytics.analyticsSectionItems
import com.buildsbyaman.spendsense.ui.analytics.rememberAnalyticsSectionState
import com.buildsbyaman.spendsense.ui.budgets.BudgetsSectionOverlays
import com.buildsbyaman.spendsense.ui.budgets.budgetsSectionItems
import com.buildsbyaman.spendsense.ui.budgets.rememberBudgetsSectionState
import com.buildsbyaman.spendsense.ui.categories.CategoriesSectionOverlays
import com.buildsbyaman.spendsense.ui.categories.categoriesSectionItems
import com.buildsbyaman.spendsense.ui.categories.rememberCategoriesSectionState
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.LedgerReportState
import com.buildsbyaman.spendsense.ui.components.LoadingRowsSkeleton
import com.buildsbyaman.spendsense.ui.components.rememberLedgerReport
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.subscriptions.SubscriptionsSectionOverlays
import com.buildsbyaman.spendsense.ui.subscriptions.rememberSubscriptionsSectionState
import com.buildsbyaman.spendsense.ui.subscriptions.subscriptionsSectionItems
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import com.buildsbyaman.spendsense.ui.transactions.TransactionInlineActions
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private const val HomeSectionGapKey = "home-section-top-gap"
private const val FirstSectionItemIndex = 1

@Composable
private fun rememberDashboardDate(): Pair<LocalDate, ZoneId> {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    fun currentDate(): Pair<LocalDate, ZoneId> {
        val zone = ZoneId.systemDefault()
        return LocalDate.now(zone) to zone
    }
    var date by remember { mutableStateOf(currentDate()) }
    DisposableEffect(context, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) date = currentDate()
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                date = currentDate()
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }, ContextCompat.RECEIVER_NOT_EXPORTED)
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            context.unregisterReceiver(receiver)
        }
    }
    return date
}

@Composable
internal fun Dashboard(
    profileName: String,
    ledger: Ledger,
    onOpen: (HomeDestination) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    activeTab: HomeSectionTab = HomeSectionTab.Analytics,
    onSelectTab: (HomeSectionTab) -> Unit = {},
    avatarFile: String? = null,
    saving: Boolean = false,
    error: String? = null,
    onOpenCategory: (category: String, type: TransactionType, filterMonth: YearMonth?) -> Unit = { _, _, _ -> },
    onSaveCategory: (existingName: String?, type: TransactionType, name: String, iconKey: String, colorArgb: Long?) -> Unit = { _, _, _, _, _ -> },
    onDeleteCategory: (type: TransactionType, name: String) -> Unit = { _, _ -> },
    onRestoreDefaultCategories: (type: TransactionType) -> Unit = {},
    onSaveCategoryOrder: (type: TransactionType, orderedNames: List<String>) -> Unit = { _, _ -> },
    onClearCategoryOrder: (type: TransactionType) -> Unit = {},
    onSaveBudget: (Budget) -> Unit = {},
    onDeleteBudget: (Long) -> Unit = {},
    onSaveSubscription: (Subscription) -> Unit = {},
    onDeleteSubscription: (Long) -> Unit = {},
    queryStore: LedgerStore? = null,
    dataVersion: Long = 0L,
    forceHeroExpanded: Boolean = false,
) {
    val (today, zone) = rememberDashboardDate()
    val month = ledger.reportingMonth(today)
    val totalBalance = remember(ledger.wallets) { ledger.wallets.sumOf { it.balance } }
    val firstName = profileName.trim().substringBefore(' ')

    val analyticsState = rememberAnalyticsSectionState(month = month, zone = zone)
    val categoriesState = rememberCategoriesSectionState()
    val budgetsState = rememberBudgetsSectionState(month = month)
    val subscriptionsState = rememberSubscriptionsSectionState(month = month)
    var previousReportingMonth by remember { mutableStateOf(month) }
    LaunchedEffect(month) {
        if (month != previousReportingMonth) {
            if (analyticsState.selectedMonth == previousReportingMonth) analyticsState.selectMonth(month)
            if (budgetsState.selectedMonth == previousReportingMonth) budgetsState.selectMonth(month)
            if (subscriptionsState.selectedMonth == previousReportingMonth) subscriptionsState.selectMonth(month)
            previousReportingMonth = month
        }
    }
    val selectedWallets = remember(ledger.wallets, analyticsState.selectedWalletIds) {
        val walletIds = ledger.wallets.mapTo(mutableSetOf()) { it.id }
        analyticsState.selectedWalletIds.filterTo(mutableSetOf()) { it in walletIds }
    }
    val analytics = rememberLedgerReport(
        queryStore != null,
        queryStore, dataVersion, ledger.monthStartDay, month, zone, selectedWallets,
        analyticsState.scope, analyticsState.selectedMonth, analyticsState.flowType,
        analyticsState.trendRange, analyticsState.customStartDate, analyticsState.customEndDate,
    ) {
        checkNotNull(queryStore).analyticsReport(
            ledger, analyticsState.scope, analyticsState.selectedMonth, month, analyticsState.flowType,
            selectedWallets, zone, analyticsState.trendRange, analyticsState.customStartDate, analyticsState.customEndDate,
        )
    }
    val categories = rememberLedgerReport(
        queryStore != null, queryStore, dataVersion,
    ) { checkNotNull(queryStore).entryGroups(EntryQuery(types = ReportingTypes)) }
    val budgets = rememberLedgerReport(
        queryStore != null, queryStore, dataVersion,
        ledger.monthStartDay, budgetsState.selectedMonth, month, zone,
    ) { checkNotNull(queryStore).budgetReport(ledger, budgetsState.selectedMonth, month, zone) }

    val listState = rememberLazyListState()
    val collapseController = rememberSaveable(saver = HeroCollapseController.Saver) {
        HeroCollapseController()
    }
    val scope = rememberCoroutineScope()
    val decaySpec = rememberSplineBasedDecay<Float>()
    val parallaxState = remember { TabParallaxState(activeTab) }
    val reducedMotion = rememberReducedMotion()
    val parallaxContext = remember(activeTab, parallaxState, reducedMotion) {
        TabParallaxContext(activeTab, parallaxState, reducedMotion)
    }
    val selectTab: (HomeSectionTab) -> Unit = { tab ->
        if (tab != activeTab) {
            if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                listState.requestScrollToItem(0)
            }
            onSelectTab(tab)
        }
    }
    val currentTab by rememberUpdatedState(activeTab)
    val currentSelectTab by rememberUpdatedState(selectTab)

    LaunchedEffect(listState, collapseController, reducedMotion) {
        snapshotFlow {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
            .distinctUntilChanged()
            .collect { scrolled ->
                if (scrolled && !collapseController.isCollapsed) {
                    collapseController.launchSettle(
                        scope = this,
                        targetCollapsed = true,
                        reducedMotion = reducedMotion,
                    )
                }
            }
    }

    LaunchedEffect(forceHeroExpanded, reducedMotion) {
        if (forceHeroExpanded && (collapseController.isCollapsed || collapseController.offsetPx > 0.5f)) {
            if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                listState.scrollToItem(0)
            }
            collapseController.launchSettle(
                scope = this,
                targetCollapsed = false,
                reducedMotion = reducedMotion,
            )
        }
    }

    LaunchedEffect(activeTab, reducedMotion) {
        if (activeTab != HomeSectionTab.Categories && categoriesState.reordering) {
            categoriesState.cancelReorder()
        }
        if (activeTab != parallaxState.settledTab) {
            parallaxState.direction = if (activeTab.ordinal > parallaxState.settledTab.ordinal) 1f else -1f
            parallaxState.progress.snapTo(if (reducedMotion) 1f else 0f)
            parallaxState.settledTab = activeTab
        }
        if (parallaxState.progress.value < 1f) {
            if (reducedMotion) {
                parallaxState.progress.snapTo(1f)
            } else {
                parallaxState.progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = TabTransitionMillis, easing = LinearEasing),
                )
            }
        }
    }

    val activeHasBack = when (activeTab) {
        HomeSectionTab.Analytics -> analyticsState.hasBackAction
        HomeSectionTab.Categories -> categoriesState.hasBackAction
        HomeSectionTab.Budgets -> budgetsState.hasBackAction
        HomeSectionTab.Subscriptions -> subscriptionsState.hasBackAction
    }
    BackHandler(enabled = activeHasBack) {
        when (activeTab) {
            HomeSectionTab.Analytics -> analyticsState.handleBack()
            HomeSectionTab.Categories -> categoriesState.handleBack(saving)
            HomeSectionTab.Budgets -> budgetsState.handleBack(saving)
            HomeSectionTab.Subscriptions -> subscriptionsState.handleBack(saving)
        }
    }

    val heroNestedScroll = remember(collapseController, listState, decaySpec, scope, reducedMotion) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y >= 0f) return Offset.Zero
                collapseController.cancelAnimation()
                val consumedY = collapseController.consumeCollapseDelta(available.y)
                return Offset(0f, consumedY)
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (available.y <= 0f) return Offset.Zero
                collapseController.cancelAnimation()
                val consumedY = collapseController.consumeCollapseDelta(available.y)
                return Offset(0f, consumedY)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (available.y < 0f && !collapseController.isCollapsed) {
                    val consumedY = collapseController.flingCollapse(
                        availableVelocityY = available.y,
                        decaySpec = decaySpec,
                        reducedMotion = reducedMotion,
                    )
                    if (!collapseController.isCollapsed &&
                        listState.firstVisibleItemIndex == 0 &&
                        listState.firstVisibleItemScrollOffset == 0
                    ) {
                        collapseController.launchSettle(
                            scope = scope,
                            targetCollapsed = collapseController.fraction >= 0.4f,
                            reducedMotion = reducedMotion,
                        )
                    }
                    return Velocity(0f, consumedY)
                }
                if (abs(available.y) < 120f &&
                    listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0 &&
                    collapseController.offsetPx > 0.5f &&
                    !collapseController.isCollapsed
                ) {
                    collapseController.launchSettle(
                        scope = scope,
                        targetCollapsed = collapseController.fraction >= 0.45f,
                        reducedMotion = reducedMotion,
                    )
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (available.y > 0f && collapseController.offsetPx > 0f) {
                    val consumedY = collapseController.flingExpand(
                        availableVelocityY = available.y,
                        decaySpec = decaySpec,
                        reducedMotion = reducedMotion,
                    )
                    if (collapseController.offsetPx > 0.5f &&
                        !collapseController.isCollapsed &&
                        listState.firstVisibleItemIndex == 0 &&
                        listState.firstVisibleItemScrollOffset == 0
                    ) {
                        collapseController.launchSettle(
                            scope = scope,
                            targetCollapsed = collapseController.fraction >= 0.65f,
                            reducedMotion = reducedMotion,
                        )
                    }
                    return Velocity(0f, consumedY)
                }
                return Velocity.Zero
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(DashboardCanvas)
            .clipToBounds(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val wide = maxWidth >= 840.dp && maxHeight >= 480.dp
        CompositionLocalProvider(LocalTabParallax provides parallaxContext) {
            Layout(
                modifier = Modifier
                    .widthIn(max = if (wide) 1120.dp else 560.dp)
                    .fillMaxSize()
                    .nestedScroll(heroNestedScroll),
                content = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(listState, collapseController, decaySpec, reducedMotion) {
                            val touchSlop = viewConfiguration.touchSlop
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val velocityTracker = VelocityTracker()
                                velocityTracker.addPosition(down.uptimeMillis, down.position)
                                var dx = 0f
                                var dy = 0f
                                var verticalDrag = false
                                var cancelledByHorizontal = false

                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (change.isConsumed || event.changes.any { it.id != down.id && it.pressed }) {
                                        break
                                    }
                                    if (!change.pressed) {
                                        if (verticalDrag) {
                                            change.consume()
                                            val vy = velocityTracker.calculateVelocity().y
                                            scope.launch {
                                                if (vy < -120f && !collapseController.isCollapsed) {
                                                    val consumedY = collapseController.flingCollapse(
                                                        availableVelocityY = vy,
                                                        decaySpec = decaySpec,
                                                        reducedMotion = reducedMotion,
                                                    )
                                                    val leftoverY = vy - consumedY
                                                    if (leftoverY < -120f && collapseController.isCollapsed) {
                                                        var lastVal = 0f
                                                        AnimationState(
                                                            initialValue = 0f,
                                                            initialVelocity = -leftoverY,
                                                        ).animateDecay(decaySpec) {
                                                            val step = value - lastVal
                                                            lastVal = value
                                                            val consumedList = listState.dispatchRawDelta(step)
                                                            if (abs(consumedList) < 0.1f) cancelAnimation()
                                                        }
                                                    } else if (!collapseController.isCollapsed &&
                                                        listState.firstVisibleItemIndex == 0 &&
                                                        listState.firstVisibleItemScrollOffset == 0
                                                    ) {
                                                        collapseController.launchSettle(
                                                            scope = scope,
                                                            targetCollapsed = collapseController.fraction >= 0.4f,
                                                            reducedMotion = reducedMotion,
                                                        )
                                                    }
                                                } else if (vy > 120f) {
                                                    collapseController.flingExpand(
                                                        availableVelocityY = vy,
                                                        decaySpec = decaySpec,
                                                        reducedMotion = reducedMotion,
                                                    )
                                                    if (collapseController.offsetPx > 0.5f &&
                                                        !collapseController.isCollapsed &&
                                                        listState.firstVisibleItemIndex == 0 &&
                                                        listState.firstVisibleItemScrollOffset == 0
                                                    ) {
                                                        collapseController.launchSettle(
                                                            scope = scope,
                                                            targetCollapsed = collapseController.fraction >= 0.65f,
                                                            reducedMotion = reducedMotion,
                                                        )
                                                    }
                                                } else if (listState.firstVisibleItemIndex == 0 &&
                                                    listState.firstVisibleItemScrollOffset == 0 &&
                                                    collapseController.offsetPx > 0.5f &&
                                                    !collapseController.isCollapsed
                                                ) {
                                                    collapseController.launchSettle(
                                                        scope = scope,
                                                        targetCollapsed = collapseController.fraction >= 0.45f,
                                                        reducedMotion = reducedMotion,
                                                    )
                                                }
                                            }
                                        }
                                        break
                                    }

                                    val delta = change.positionChange()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    dx += delta.x
                                    dy += delta.y
                                    if (!verticalDrag) {
                                        if (abs(dx) > touchSlop && abs(dx) >= abs(dy)) {
                                            cancelledByHorizontal = true
                                        } else if (abs(dy) > touchSlop && abs(dy) > abs(dx)) {
                                            verticalDrag = true
                                            collapseController.cancelAnimation()
                                        }
                                    }
                                    if (cancelledByHorizontal) break
                                    if (verticalDrag && delta.y != 0f) {
                                        change.consume()
                                        if (delta.y < 0f) {
                                            val consumedHero = collapseController.consumeCollapseDelta(delta.y)
                                            val remaining = delta.y - consumedHero
                                            if (remaining < -0.1f) {
                                                listState.dispatchRawDelta(-remaining)
                                            }
                                        } else {
                                            val isListScrolled = listState.firstVisibleItemIndex > 0 ||
                                                listState.firstVisibleItemScrollOffset > 0
                                            val consumedByList = if (isListScrolled) {
                                                -listState.dispatchRawDelta(-delta.y)
                                            } else {
                                                0f
                                            }
                                            val remaining = (delta.y - consumedByList).coerceAtLeast(0f)
                                            if (remaining > 0.1f) {
                                                collapseController.consumeCollapseDelta(remaining)
                                            }
                                        }
                                    }
                                }
                            }
                        },
                ) {
                    DashboardHeroSection(
                        firstName = firstName,
                        profileName = profileName,
                        avatarFile = avatarFile,
                        balanceCents = totalBalance,
                        currencyCode = ledger.currencyCode,
                        formatAmount = ledger::formatAmount,
                        reducedMotion = reducedMotion,
                        collapseController = collapseController,
                        onOpenProfile = { onOpen(HomeDestination.Profile) },
                        modifier = Modifier.padding(bottom = 14.dp),
                    )
                    HomeSectionTabBar(
                        activeTab = activeTab,
                        enabled = !saving,
                        reducedMotion = reducedMotion,
                        onSelectTab = selectTab,
                        modifier = Modifier.zIndex(2f).padding(horizontal = 24.dp),
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .matchAppRefreshRate()
                        .clipToBounds()
                        .pointerInput(saving, categoriesState.reordering) {
                            if (saving || categoriesState.reordering) return@pointerInput
                            val touchSlop = viewConfiguration.touchSlop
                            val swipeThreshold = maxOf(50f, touchSlop * 1.5f)
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var dx = 0f
                                var dy = 0f
                                var horizontalDrag = false
                                while (true) {
                                    // Let nested horizontal controls claim the drag first.
                                    // Once Home owns the drag, intercept the release before child taps.
                                    val pass = if (horizontalDrag) PointerEventPass.Initial else PointerEventPass.Main
                                    val event = awaitPointerEvent(pass)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (change.isConsumed || event.changes.any { it.id != down.id && it.pressed }) break

                                    if (!change.pressed) {
                                        if (horizontalDrag) {
                                            change.consume()
                                            if (abs(dx) >= swipeThreshold) {
                                                val offset = if (dx < 0f) 1 else -1
                                                HomeSectionTab.entries.getOrNull(currentTab.ordinal + offset)
                                                    ?.let(currentSelectTab)
                                            }
                                        }
                                        break
                                    }

                                    val delta = change.positionChange()
                                    dx += delta.x
                                    dy += delta.y
                                    if (!horizontalDrag) {
                                        if (abs(dy) > touchSlop && abs(dy) >= abs(dx)) break
                                        horizontalDrag = abs(dx) > touchSlop && abs(dx) > abs(dy) * 1.35f
                                    }
                                    if (horizontalDrag) change.consume()
                                }
                            }
                        },
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        bottom = 24.dp + LocalFloatingNavClearance.current,
                    ),
                ) {
                    item(key = HomeSectionGapKey) {
                        Spacer(Modifier.height(20.dp))
                    }
                    when (activeTab) {
                        HomeSectionTab.Analytics -> analyticsSectionItems(
                            reportState = analytics.takeIf { queryStore != null },
                            state = analyticsState,
                            ledger = ledger,
                            currentMonth = month,
                            zone = zone,
                            showInlineFilter = true,
                            onAddTransaction = onAdd,
                            onOpenCategory = onOpenCategory,
                        )
                        HomeSectionTab.Categories -> categoriesSectionItems(
                            groups = (categories as? LedgerReportState.Ready)?.value,
                            state = categoriesState,
                            ledger = ledger,
                            listState = listState,
                            baseItemIndex = FirstSectionItemIndex,
                            saving = saving,
                            error = error,
                            showInlineAdd = true,
                            onRestoreDefaults = onRestoreDefaultCategories,
                            onSaveOrder = onSaveCategoryOrder,
                            onClearOrder = onClearCategoryOrder,
                        )
                        HomeSectionTab.Budgets -> budgetsSectionItems(
                            reportState = budgets.takeIf { queryStore != null },
                            state = budgetsState,
                            ledger = ledger,
                            currentMonth = month,
                            zone = zone,
                            saving = saving,
                            error = error,
                            showInlineActions = true,
                        )
                        HomeSectionTab.Subscriptions -> subscriptionsSectionItems(
                            state = subscriptionsState,
                            ledger = ledger,
                            currentMonth = month,
                            zone = zone,
                            saving = saving,
                            error = error,
                            showInlineActions = true,
                        )
                    }
                }
                },
            ) { children, constraints ->
                val width = constraints.maxWidth
                val height = constraints.maxHeight
                val gap = if (wide) 24.dp.roundToPx() else 0
                val heroWidth = if (wide) (width - gap) * 38 / 100 else width
                val hero = children[0].measure(Constraints.fixedWidth(heroWidth).copy(maxHeight = height))
                val section = children[1].measure(
                    Constraints.fixed(
                        if (wide) width - heroWidth - gap else width,
                        if (wide) height else (height - hero.height).coerceAtLeast(0),
                    ),
                )
                layout(width, height) {
                    hero.placeRelative(0, 0)
                    section.placeRelative(if (wide) heroWidth + gap else 0, if (wide) 0 else hero.height)
                }
            }
        }
    }

    when (activeTab) {
        HomeSectionTab.Analytics -> AnalyticsSectionOverlays(
            state = analyticsState,
            ledger = ledger,
        )
        HomeSectionTab.Categories -> CategoriesSectionOverlays(
            state = categoriesState,
            ledger = ledger,
            saving = saving,
            onSaveCategory = onSaveCategory,
            onDeleteCategory = onDeleteCategory,
        )
        HomeSectionTab.Budgets -> BudgetsSectionOverlays(
            state = budgetsState,
            ledger = ledger,
            saving = saving,
            onSaveBudget = onSaveBudget,
            onDeleteBudget = onDeleteBudget,
        )
        HomeSectionTab.Subscriptions -> SubscriptionsSectionOverlays(
            state = subscriptionsState,
            ledger = ledger,
            saving = saving,
            onSaveSubscription = onSaveSubscription,
            onDeleteSubscription = onDeleteSubscription,
        )
    }
}

@Composable
internal fun TransactionRow(
    transaction: Transaction,
    ledger: Ledger,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    onClick: () -> Unit,
) {
    val (glyph, sign) = when (transaction.type) {
        TransactionType.Income -> HomeGlyph.Income to "+"
        TransactionType.Expense -> HomeGlyph.Expense to "−"
        TransactionType.Transfer -> HomeGlyph.Transfer to ""
    }
    val dateFormat = remember { DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()) }
    val date = remember(transaction.date, dateFormat) {
        transaction.date.atZone(ZoneId.systemDefault()).format(dateFormat)
    }
    val interactionSource = remember { MutableInteractionSource() }

    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(DashboardCard)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = DashboardInk.copy(alpha = 0.45f)),
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(horizontal = 10.dp),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HomeIcon(glyph, DashboardInk, Modifier.size(20.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(transaction.title, style = dashboardType(14, medium = true), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${transaction.category} · $date", style = dashboardType(12, color = DashboardMuted))
                }
                Text(sign + ledger.formatAmount(transaction.amount), style = dashboardType(14, medium = true))
            }
            TransactionInlineActions(
                visible = expanded,
                startIndent = 0.dp,
                endIndent = 0.dp,
                onEdit = onEdit,
                onDelete = onDelete,
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 10.dp),
            color = DashboardBorder,
        )
    }
}

@Composable
internal fun EmptyDashboardCard(title: String, message: String, glyph: HomeGlyph) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        HomeIcon(glyph, DashboardInk, Modifier.size(24.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = dashboardType(14, medium = true))
            Text(message, style = dashboardType(12, color = DashboardMuted))
        }
    }
}

@Preview(name = "Empty dashboard", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun DashboardPreview() {
    DashboardStatePreview(Ledger("USD", emptyList(), emptyList()))
}

@Preview(name = "Populated dashboard", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun PopulatedDashboardPreview() {
    val date = YearMonth.now().atDay(1).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant()
    val wallets = listOf(Wallet(1, "Everyday", WalletType.Bank, 125_000))
    val activity = listOf(
        Transaction(1, "Salary", 320_000, TransactionType.Income, "Salary", date, 1),
        Transaction(2, "Groceries", 8_460, TransactionType.Expense, "Food & drink", date.plusSeconds(3600), 1),
        Transaction(3, "Train pass", 4_200, TransactionType.Expense, "Transport", date.plusSeconds(7200), 1),
    )
    DashboardStatePreview(Ledger("USD", calculateBalances(wallets, activity), activity))
}

@Preview(name = "Large balance dashboard", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun LargeBalanceDashboardPreview() {
    val wallets = listOf(Wallet(1, "Treasury", WalletType.Bank, 123_456_789_00))
    DashboardStatePreview(Ledger("INR", wallets, emptyList()))
}

@Composable
private fun DashboardStatePreview(ledger: Ledger) {
    var activeTab by remember { mutableStateOf(HomeSectionTab.Analytics) }
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(
            containerColor = DashboardCanvas,
            contentColor = DashboardInk,
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                Dashboard(
                    profileName = "Aman",
                    ledger = ledger,
                    onOpen = {},
                    onAdd = {},
                    activeTab = activeTab,
                    onSelectTab = { activeTab = it },
                )
                FloatingNavOverlay(
                    visible = true,
                    active = HomeDestination.Home,
                    destinations = listOf(
                        HomeDestination.Home,
                        HomeDestination.History,
                        HomeDestination.Wallets,
                    ),
                    backdropLayer = null,
                    onSelect = {},
                    modifier = Modifier.align(Alignment.BottomCenter),
                    trailingButton = { AddTransactionButton(enabled = true, onClick = {}) },
                )
            }
        }
    }
}
