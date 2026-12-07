package com.buildsbyaman.spendsense.ui.analytics

import com.buildsbyaman.spendsense.ui.components.AppBackHandler as BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.buildsbyaman.spendsense.finance.AnalyticsCategorySlice
import com.buildsbyaman.spendsense.finance.AnalyticsFlowType
import com.buildsbyaman.spendsense.finance.AnalyticsReport
import com.buildsbyaman.spendsense.finance.AnalyticsScope
import com.buildsbyaman.spendsense.finance.AnalyticsSnapshot
import com.buildsbyaman.spendsense.finance.AnalyticsTrendBucket
import com.buildsbyaman.spendsense.finance.AnalyticsTrendChartStyle
import com.buildsbyaman.spendsense.finance.AnalyticsTrendRange
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.finance.analyticsSnapshot
import com.buildsbyaman.spendsense.finance.analyticsTrendBuckets
import com.buildsbyaman.spendsense.finance.calculateBalances
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.ui.components.EmptyFilteredState
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.PillSelector
import com.buildsbyaman.spendsense.ui.components.LedgerDatePickerDialog
import com.buildsbyaman.spendsense.ui.components.LedgerEditorHeader
import com.buildsbyaman.spendsense.ui.components.LedgerReportIndicator
import com.buildsbyaman.spendsense.ui.components.LedgerReportState
import com.buildsbyaman.spendsense.ui.components.LoadingLine
import com.buildsbyaman.spendsense.ui.components.LoadingSkeleton
import com.buildsbyaman.spendsense.ui.components.LoadingSummarySkeleton
import com.buildsbyaman.spendsense.ui.components.SkeletonBlock
import com.buildsbyaman.spendsense.ui.components.MonthHeadingRow
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialog
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.components.resolveCategoryColorArgb
import com.buildsbyaman.spendsense.ui.home.LocalFloatingNavClearance
import com.buildsbyaman.spendsense.ui.home.tabParallax
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardLavender
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardOrange
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import com.buildsbyaman.spendsense.ui.transactions.formatApproximateSpend
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

private data class DonutSliceRender(
    val label: String,
    val amount: Long,
    val shareFraction: Float,
    val percentInt: Int,
    val color: Color,
    val startAngle: Float,
    val sweepAngle: Float,
    val isAggregatedOther: Boolean,
)


@Composable
internal fun AnalyticsScreen(
    ledger: Ledger,
    month: YearMonth,
    zone: ZoneId,
    onBack: () -> Unit,
    onAddTransaction: () -> Unit,
    onOpenCategory: (category: String, type: TransactionType, filterMonth: YearMonth?) -> Unit,
    modifier: Modifier = Modifier,
    initialScope: AnalyticsScope = AnalyticsScope.ByMonth,
    initialFlowType: AnalyticsFlowType = AnalyticsFlowType.Expenses,
    initialTrendRange: AnalyticsTrendRange = AnalyticsTrendRange.OneMonth,
    initialTrendChartStyle: AnalyticsTrendChartStyle = AnalyticsTrendChartStyle.Line,
) {
    val state = rememberAnalyticsSectionState(
        month = month,
        zone = zone,
        initialScope = initialScope,
        initialFlowType = initialFlowType,
        initialTrendRange = initialTrendRange,
        initialTrendChartStyle = initialTrendChartStyle,
    )
    val walletIdSet = remember(state.selectedWalletIds) { state.selectedWalletIds.toSet() }
    val validWalletIdSet = remember(ledger.wallets, walletIdSet) {
        val existingIds = ledger.wallets.mapTo(mutableSetOf()) { it.id }
        walletIdSet.filterTo(mutableSetOf()) { it in existingIds }
    }
    val hasAnyActivity = remember(ledger.transactions) {
        ledger.transactions.any { it.type != TransactionType.Transfer }
    }

    BackHandler(enabled = state.hasBackAction) {
        state.handleBack()
    }

    Box(
        modifier = modifier.fillMaxSize().background(DashboardCanvas),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            LedgerEditorHeader(
                title = "Analytics",
                onBack = onBack,
                enabled = true,
                trailing = {
                    if (hasAnyActivity && ledger.wallets.isNotEmpty()) {
                        AnalyticsFilterHeaderButton(
                            activeCount = validWalletIdSet.size,
                            onClick = { state.filterDialogOpen = true },
                        )
                    }
                },
            )

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().matchAppRefreshRate(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 8.dp,
                    bottom = 28.dp + LocalFloatingNavClearance.current,
                ),
            ) {
                analyticsSectionItems(
                    state = state,
                    ledger = ledger,
                    currentMonth = month,
                    zone = zone,
                    showInlineFilter = false,
                    onAddTransaction = onAddTransaction,
                    onOpenCategory = onOpenCategory,
                )
            }
        }
    }

    AnalyticsSectionOverlays(state = state, ledger = ledger)
}

internal fun LazyListScope.analyticsSectionItems(
    state: AnalyticsSectionState,
    ledger: Ledger,
    currentMonth: YearMonth,
    zone: ZoneId,
    showInlineFilter: Boolean,
    onAddTransaction: () -> Unit,
    onOpenCategory: (category: String, type: TransactionType, filterMonth: YearMonth?) -> Unit,
    reportState: LedgerReportState<AnalyticsReport>? = null,
) {
    val selectedMonth = state.selectedMonth
    val customStartDate = state.customStartDate
    val customEndDate = state.customEndDate
    val validWalletIdSet = state.selectedWalletIds.toSet().let { raw ->
        val existingIds = ledger.wallets.mapTo(mutableSetOf()) { it.id }
        raw.filterTo(mutableSetOf()) { it in existingIds }
    }
    val report = (reportState as? LedgerReportState.Ready)?.value
    val snapshot = report?.snapshot ?: ledger.analyticsSnapshot(
        scope = state.scope,
        selectedMonth = selectedMonth,
        currentMonth = currentMonth,
        flowType = state.flowType,
        selectedWalletIds = validWalletIdSet,
        zone = zone,
    )

    if (snapshot.totalNonTransferCount == 0) {
        item(key = "analytics-empty-ledger", contentType = "empty") {
            EmptyAnalyticsState(
                hasWallets = ledger.wallets.isNotEmpty(),
                onAddTransaction = onAddTransaction,
                modifier = Modifier
                    .fillParentMaxWidth()
                    .then(if (showInlineFilter) Modifier.fillParentMaxHeight() else Modifier)
                    .tabParallax(order = 0, distance = 24.dp),
            )
        }
        return
    }

    val activeFilters: @Composable (Modifier) -> Unit = { modifier ->
        val walletNames = remember(ledger.wallets) { ledger.wallets.associateBy({ it.id }) { it.name } }
        AnalyticsActiveFilterStrip(
            walletIds = validWalletIdSet,
            walletNames = walletNames,
            onRemoveWallet = { id ->
                state.selectedWalletIds = state.selectedWalletIds.filterNot { it == id }
                state.selectedChartCategory = null
            },
            onResetAll = state::clearFilters,
            modifier = modifier,
        )
    }
    if (!showInlineFilter) {
        item(key = "analytics-active-filters", contentType = "filters") {
            AnimatedVisibility(
                visible = validWalletIdSet.isNotEmpty(),
                enter = expandVertically(spring(dampingRatio = 0.92f, stiffness = 420f)) + fadeIn(),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
            ) {
                activeFilters(Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
        }
    }

    item(key = "analytics-period-summary", contentType = "period-summary") {
        val monthTitleFormat = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
        val shortMonthFormat = remember { DateTimeFormatter.ofPattern("MMM", Locale.getDefault()) }
        val positiveColor = if (LocalDashboardDark.current) Color(0xFF4ADE80) else Color(0xFF28965A)

        AnalyticsPeriodSummarySection(
            ledger = ledger,
            snapshot = snapshot,
            scope = state.scope,
            selectedMonth = selectedMonth,
            flowType = state.flowType,
            loading = reportState == LedgerReportState.Loading && report == null && ledger.transactions.isEmpty(),
            positiveColor = positiveColor,
            monthTitleFormat = monthTitleFormat,
            shortMonthFormat = shortMonthFormat,
            showFilterPill = showInlineFilter && ledger.wallets.isNotEmpty(),
            activeFilterCount = validWalletIdSet.size,
            activeFilters = activeFilters.takeIf { showInlineFilter },
            onOpenFilter = { state.filterDialogOpen = true },
            onSelectScope = { nextScope ->
                if (state.scope != nextScope) {
                    state.scope = nextScope
                    state.selectedChartCategory = null
                }
            },
            onSelectFlow = { nextFlow ->
                if (state.flowType != nextFlow) {
                    state.flowType = nextFlow
                    state.selectedChartCategory = null
                }
            },
            onPreviousMonth = { state.selectMonth(selectedMonth.minusMonths(1)) },
            onNextMonth = { state.selectMonth(selectedMonth.plusMonths(1)) },
        )
    }

    if (reportState == LedgerReportState.Loading && report == null && ledger.transactions.isEmpty()) {
        if (reportState != null) {
            item(key = "analytics-loading", contentType = "status") {
                LedgerReportIndicator(reportState) {
                    LoadingSkeleton(
                        "Loading analytics chart",
                        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 16.dp),
                    ) {
                        Box(
                            Modifier.size(192.dp).align(Alignment.CenterHorizontally)
                                .border(22.dp, DashboardInk.copy(alpha = 0.12f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            SkeletonBlock(Modifier.size(width = 64.dp, height = 20.dp))
                        }
                        SkeletonBlock(Modifier.fillMaxWidth(0.42f).height(14.dp))
                        SkeletonBlock(Modifier.fillMaxWidth().height(132.dp), DashboardCard)
                    }
                }
            }
        }
        return
    }

    val trendAnchorMonth = report?.trendAnchorMonth ?: if (state.scope == AnalyticsScope.ByMonth) {
        selectedMonth
    } else {
        val latestTxMonth = ledger.transactions
            .asSequence()
            .filter { it.type != TransactionType.Transfer }
            .map { ledger.reportingMonth(it.date.atZone(zone).toLocalDate()) }
            .maxOrNull()
        if (latestTxMonth != null && latestTxMonth.isAfter(currentMonth)) latestTxMonth else currentMonth
    }
    val trendBuckets = report?.trendBuckets ?: ledger.analyticsTrendBuckets(
        range = state.trendRange,
        anchorMonth = trendAnchorMonth,
        currentMonth = currentMonth,
        customStartDate = customStartDate,
        customEndDate = customEndDate,
        selectedWalletIds = validWalletIdSet,
        zone = zone,
    )
    val resolvedBucketId = state.inspectedBucketId?.takeIf { id -> trendBuckets.any { it.id == id } }
        ?: trendBuckets.lastOrNull { it.income > 0L || it.expense > 0L }?.id
        ?: trendBuckets.lastOrNull()?.id

    if (snapshot.slices.isEmpty() && snapshot.totalIncome == 0L && snapshot.totalExpenses == 0L) {
        item(key = "analytics-empty-period", contentType = "empty") {
            val monthTitleFormat = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
            val title = when {
                validWalletIdSet.isNotEmpty() -> "No matching activity"
                state.scope == AnalyticsScope.ByMonth -> "No activity for ${selectedMonth.format(monthTitleFormat)}"
                else -> "No activity to analyze"
            }
            val message = when {
                validWalletIdSet.isNotEmpty() ->
                    "Try clearing your wallet filter to view analytics across all wallets."
                state.scope == AnalyticsScope.ByMonth && selectedMonth != currentMonth ->
                    "No income or expenses were recorded in this reporting period."
                else ->
                    "Add income or expenses to see charts and breakdowns."
            }
            val actionLabel = when {
                validWalletIdSet.isNotEmpty() -> "Clear filters"
                state.scope == AnalyticsScope.ByMonth && selectedMonth != currentMonth -> "Back to current month"
                else -> "View all time"
            }
            EmptyFilteredState(
                glyph = HomeGlyph.Analytics,
                title = title,
                message = message,
                primaryLabel = actionLabel,
                onPrimary = {
                    when {
                        validWalletIdSet.isNotEmpty() -> state.clearFilters()
                        state.scope == AnalyticsScope.ByMonth && selectedMonth != currentMonth -> state.selectMonth(currentMonth)
                        else -> state.scope = AnalyticsScope.AllTime
                    }
                },
                modifier = Modifier.tabParallax(order = 3, distance = 20.dp),
            )
        }
    } else if (snapshot.slices.isNotEmpty()) {
        item(key = "analytics-donut-chart", contentType = "donut") {
            AnalyticsCategoryDonutSection(
                ledger = ledger,
                snapshot = snapshot,
                selectedCategory = state.selectedChartCategory,
                animationKey = "${state.scope.name}-$selectedMonth-${state.flowType.name}-${validWalletIdSet.joinToString(",")}",
                onSelectCategory = { clicked ->
                    state.selectedChartCategory = if (state.selectedChartCategory == clicked) null else clicked
                },
                onInspectInHistory = { category ->
                    val filterMonth = if (state.scope == AnalyticsScope.ByMonth) selectedMonth else null
                    onOpenCategory(category, state.flowType.transactionType, filterMonth)
                },
            )
        }
    } else {
        item(key = "analytics-empty-flow-slice", contentType = "empty") {
            val oppositeFlow = if (state.flowType == AnalyticsFlowType.Expenses) {
                AnalyticsFlowType.Income
            } else {
                AnalyticsFlowType.Expenses
            }
            EmptyFilteredState(
                glyph = HomeGlyph.Analytics,
                title = "No ${state.flowType.label.lowercase()} recorded",
                message = "There is activity in the opposite flow for this period.",
                primaryLabel = "Switch to ${oppositeFlow.label}",
                onPrimary = {
                    state.flowType = oppositeFlow
                    state.selectedChartCategory = null
                },
                modifier = Modifier.tabParallax(order = 3, distance = 20.dp),
            )
        }
    }

    item(key = "analytics-cash-flow-trend", contentType = "trend") {
        val dateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
        val monthTitleFormat = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
        AnalyticsTrendSection(
            ledger = ledger,
            snapshot = snapshot,
            trendRange = state.trendRange,
            chartStyle = state.trendChartStyle,
            trendBuckets = trendBuckets,
            inspectedBucketId = resolvedBucketId,
            customStartDate = minOf(customStartDate, customEndDate),
            customEndDate = maxOf(customStartDate, customEndDate),
            dateFormat = dateFormat,
            monthTitleFormat = monthTitleFormat,
            onSelectTrendRange = { nextRange ->
                state.trendRange = nextRange
                state.inspectedBucketId = null
            },
            onSelectChartStyle = { nextStyle ->
                state.trendChartStyle = nextStyle
            },
            onPickCustomStart = { state.customPickerTarget = CustomRangePickerTarget.Start },
            onPickCustomEnd = { state.customPickerTarget = CustomRangePickerTarget.End },
            onInspectBucket = { bucketId -> state.inspectedBucketId = bucketId },
            onJumpToMonth = state::selectMonth,
        )
    }
}

@Composable
internal fun AnalyticsSectionOverlays(
    state: AnalyticsSectionState,
    ledger: Ledger,
) {
    val validWalletIdSet = remember(ledger.wallets, state.selectedWalletIds) {
        val existingIds = ledger.wallets.mapTo(mutableSetOf()) { it.id }
        state.selectedWalletIds.filterTo(mutableSetOf()) { it in existingIds }
    }

    SpendSenseDialogHost(
        visible = state.filterDialogOpen,
        onDismissRequest = { state.filterDialogOpen = false },
    ) {
        AnalyticsFilterDialog(
            wallets = ledger.wallets,
            initialFlowType = state.flowType,
            initialWalletIds = validWalletIdSet,
            onDismiss = { state.filterDialogOpen = false },
            onApply = { nextFlow, nextWallets ->
                state.flowType = nextFlow
                state.selectedWalletIds = nextWallets.toList().sorted()
                state.selectedChartCategory = null
                state.filterDialogOpen = false
            },
        )
    }

    SpendSenseDialogHost(
        targetState = state.customPickerTarget,
        onDismissRequest = { state.customPickerTarget = null },
    ) { target ->
        val customStartDate = state.customStartDate
        val customEndDate = state.customEndDate
        val initialDate = when (target) {
            CustomRangePickerTarget.Start -> customStartDate
            CustomRangePickerTarget.End -> customEndDate
        }
        LedgerDatePickerDialog(
            chosenDate = initialDate,
            onDismiss = { state.customPickerTarget = null },
            onSelect = { picked ->
                when (target) {
                    CustomRangePickerTarget.Start -> {
                        state.customStartEpochDay = picked.toEpochDay()
                        if (picked.isAfter(customEndDate)) {
                            state.customEndEpochDay = picked.toEpochDay()
                        }
                    }
                    CustomRangePickerTarget.End -> {
                        state.customEndEpochDay = picked.toEpochDay()
                        if (picked.isBefore(customStartDate)) {
                            state.customStartEpochDay = picked.toEpochDay()
                        }
                    }
                }
                state.customPickerTarget = null
            },
        )
    }
}

@Composable
private fun AnalyticsFilterHeaderButton(
    activeCount: Int,
    onClick: () -> Unit,
) {
    val active = activeCount > 0
    val description = if (active) "Filters, $activeCount active" else "Filters"
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp).semantics { contentDescription = description },
    ) {
        Box(Modifier.size(44.dp)) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        if (active) DashboardInk else DashboardInk.copy(alpha = 0.05f),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                HomeIcon(
                    glyph = HomeGlyph.Filter,
                    color = if (active) DashboardCanvas else DashboardInk,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (active) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(11.dp)
                        .background(DashboardOrange, CircleShape)
                        .border(1.5.dp, DashboardCanvas, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun AnalyticsInlineFilterPill(
    activeCount: Int,
    onClick: () -> Unit,
    compact: Boolean,
) {
    val active = activeCount > 0
    Row(
        modifier = Modifier
            .heightIn(min = 34.dp)
            .clip(CircleShape)
            .background(if (active) DashboardInk else DashboardInk.copy(alpha = 0.055f))
            .border(1.dp, if (active) DashboardInk else DashboardBorder, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = if (compact) 8.dp else 11.dp, vertical = 6.dp)
            .semantics {
                contentDescription = if (active) "Filters, $activeCount active" else "Filters"
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        HomeIcon(
            glyph = HomeGlyph.Filter,
            color = if (active) DashboardCanvas else DashboardInk,
            modifier = Modifier.size(13.dp),
        )
        Text(
            if (active) "Filter ($activeCount)" else "Filter",
            style = dashboardType(12, medium = true, color = if (active) DashboardCanvas else DashboardInk),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun AnalyticsPeriodSummarySection(
    ledger: Ledger,
    snapshot: AnalyticsSnapshot?,
    scope: AnalyticsScope,
    selectedMonth: YearMonth,
    flowType: AnalyticsFlowType,
    loading: Boolean,
    positiveColor: Color,
    monthTitleFormat: DateTimeFormatter,
    shortMonthFormat: DateTimeFormatter,
    showFilterPill: Boolean,
    activeFilterCount: Int,
    activeFilters: (@Composable (Modifier) -> Unit)?,
    onOpenFilter: () -> Unit,
    onSelectScope: (AnalyticsScope) -> Unit,
    onSelectFlow: (AnalyticsFlowType) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (scope == AnalyticsScope.ByMonth) {
            MonthHeadingRow(
                selectedMonth = selectedMonth,
                monthTitleFormat = monthTitleFormat,
                animationLabel = "AnalyticsMonthTitle",
                onPrevious = onPreviousMonth,
                onNext = onNextMonth,
                modifier = Modifier.tabParallax(order = 0, distance = 24.dp),
            )
        } else {
            Column(
                modifier = Modifier.tabParallax(order = 0, distance = 24.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    "All time",
                    modifier = Modifier.semantics { heading() },
                    style = dashboardType(18, medium = true),
                )
                if (snapshot != null) {
                    val monthCount = snapshot.allTimeMonthCount
                    val txCount = snapshot.totalNonTransferCount
                    Text(
                        "$txCount ${if (txCount == 1) "transaction" else "transactions"} · $monthCount ${if (monthCount == 1) "month" else "months"}",
                        style = dashboardType(12, color = DashboardMuted),
                    )
                } else if (loading) {
                    LoadingLine("Loading transaction count", Modifier.fillMaxWidth(0.65f))
                }
            }
        }

        BoxWithConstraints(Modifier.fillMaxWidth().tabParallax(order = 1, distance = 16.dp)) {
            val compact = maxWidth < 344.dp
            val gap = if (compact) 5.dp else 8.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PillSelector(
                        label = scope.label,
                        glyph = when (scope) {
                            AnalyticsScope.ByMonth -> HomeGlyph.Calendar
                            AnalyticsScope.AllTime -> HomeGlyph.Analytics
                        },
                        options = AnalyticsScope.entries,
                        selected = scope,
                        optionLabel = { it.label },
                        optionGlyph = { option ->
                            when (option) {
                                AnalyticsScope.ByMonth -> HomeGlyph.Calendar
                                AnalyticsScope.AllTime -> HomeGlyph.Analytics
                            }
                        },
                        onSelect = onSelectScope,
                        modifier = Modifier.weight(1f, fill = false),
                        compact = compact,
                    )
                    PillSelector(
                        label = flowType.label,
                        glyph = if (flowType == AnalyticsFlowType.Expenses) HomeGlyph.Expense else HomeGlyph.Income,
                        options = AnalyticsFlowType.entries,
                        selected = flowType,
                        optionLabel = { it.label },
                        optionGlyph = { option ->
                            if (option == AnalyticsFlowType.Expenses) HomeGlyph.Expense else HomeGlyph.Income
                        },
                        onSelect = onSelectFlow,
                        modifier = Modifier.weight(1f, fill = false),
                        compact = compact,
                    )
                }
                if (showFilterPill) {
                    AnalyticsInlineFilterPill(
                        activeCount = activeFilterCount,
                        onClick = onOpenFilter,
                        compact = compact,
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = activeFilters != null && activeFilterCount > 0,
            enter = expandVertically(spring(dampingRatio = 0.92f, stiffness = 420f)) + fadeIn(),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
        ) {
            activeFilters?.invoke(Modifier.tabParallax(order = 1, distance = 16.dp))
        }

        if (loading) {
            LoadingSummarySkeleton("Loading analytics totals")
        } else if (snapshot != null && (snapshot.totalIncome > 0L || snapshot.totalExpenses > 0L)) {
            Column(
                modifier = Modifier.tabParallax(order = 2, distance = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    ledger.formatAmount(snapshot.activeFlowTotal),
                    style = dashboardType(34, medium = true),
                )
                val countLabel = "${snapshot.activeTransactionCount} " +
                    if (snapshot.activeTransactionCount == 1) "transaction" else "transactions"
                val prevMonthName = snapshot.selectedMonth.minusMonths(1).format(shortMonthFormat)
                val delta = snapshot.deltaPercent
                val prevTotal = snapshot.previousPeriodTotal

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(countLabel, style = dashboardType(13, color = DashboardMuted))
                    if (snapshot.scope == AnalyticsScope.ByMonth && prevTotal != null) {
                        Text("·", style = dashboardType(13, color = DashboardMuted))
                        when {
                            delta != null && delta > 0 -> {
                                val deltaColor = if (snapshot.flowType == AnalyticsFlowType.Expenses) {
                                    DashboardOrange
                                } else {
                                    positiveColor
                                }
                                Text(
                                    "+$delta% vs $prevMonthName",
                                    style = dashboardType(13, medium = true, color = deltaColor),
                                )
                            }
                            delta != null && delta < 0 -> {
                                val deltaColor = if (snapshot.flowType == AnalyticsFlowType.Expenses) {
                                    positiveColor
                                } else {
                                    DashboardOrange
                                }
                                Text(
                                    "−${-delta}% vs $prevMonthName",
                                    style = dashboardType(13, medium = true, color = deltaColor),
                                )
                            }
                            delta == 0 -> {
                                Text(
                                    "Same as $prevMonthName",
                                    style = dashboardType(13, color = DashboardMuted),
                                )
                            }
                            else -> {
                                Text(
                                    "No ${snapshot.flowType.label.lowercase()} in $prevMonthName",
                                    style = dashboardType(13, color = DashboardMuted),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 10.dp),
        color = DashboardBorder,
    )
}

@Composable
private fun AnalyticsCategoryDonutSection(
    ledger: Ledger,
    snapshot: AnalyticsSnapshot,
    selectedCategory: String?,
    animationKey: String,
    onSelectCategory: (String?) -> Unit,
    onInspectInHistory: (String) -> Unit,
) {
    val slices = snapshot.slices
    val customColors = remember(slices, ledger.customCategories, snapshot.flowType) {
        slices.associate { slice ->
            slice.category to Color(
                resolveCategoryColorArgb(
                    slice.category,
                    ledger.categoryColorArgb(slice.category, slice.type),
                ),
            )
        }
    }
    val mutedOtherColor = DashboardInk.copy(alpha = 0.28f)
    val renderSlices = remember(slices, customColors, mutedOtherColor) {
        buildDonutRenderSlices(slices, customColors, mutedOtherColor)
    }

    val reducedMotion = rememberReducedMotion()
    var composedOnce by remember { mutableStateOf(false) }
    val sweepProgress = remember { Animatable(1f) }
    LaunchedEffect(animationKey, reducedMotion) {
        if (!reducedMotion && composedOnce) {
            sweepProgress.snapTo(0.15f)
            sweepProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            )
        } else {
            sweepProgress.snapTo(1f)
        }
        composedOnce = true
    }

    val selectedRender = renderSlices.firstOrNull { it.label == selectedCategory }
    val density = LocalDensity.current
    val baseStrokeDp = 24.dp
    val selectedStrokeDp = 29.dp
    val donutSizeDp = 196.dp
    val baseStrokePx = with(density) { baseStrokeDp.toPx() }
    val selectedStrokePx = with(density) { selectedStrokeDp.toPx() }
    val touchSlopPx = with(density) { 12.dp.toPx() }
    val baseStroke = remember(baseStrokePx) { Stroke(width = baseStrokePx, cap = StrokeCap.Butt) }
    val selectedStroke = remember(selectedStrokePx) { Stroke(width = selectedStrokePx, cap = StrokeCap.Butt) }
    val sliceAnimations: Map<String, Pair<State<Float>, State<Float>>> = renderSlices.associate { slice ->
        val isSelected = selectedRender?.label == slice.label
        val hasSelection = selectedRender != null
        val targetAlpha = if (!hasSelection || isSelected) 1f else 0.24f
        val targetStroke = if (isSelected) selectedStrokePx else baseStrokePx
        val animAlphaState = key(slice.label) {
            animateFloatAsState(
                targetValue = targetAlpha,
                animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 1f, stiffness = 440f),
                label = "DonutSliceAlpha-${slice.label}",
            )
        }
        val animStrokeState = key(slice.label) {
            animateFloatAsState(
                targetValue = targetStroke,
                animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.88f, stiffness = 420f),
                label = "DonutSliceStroke-${slice.label}",
            )
        }
        slice.label to (animAlphaState to animStrokeState)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, top = 16.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(donutSizeDp)
                .matchAppRefreshRate()
                .tabParallax(order = 3, distance = 24.dp)
                .semantics {
                    contentDescription = "${snapshot.flowType.label} breakdown chart"
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(renderSlices, baseStrokePx, touchSlopPx) {
                        detectTapGestures { tapOffset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = tapOffset.x - cx
                            val dy = tapOffset.y - cy
                            val dist = hypot(dx, dy)
                            val radius = (minOf(size.width, size.height) - selectedStrokePx) / 2f
                            val innerRadius = radius - baseStrokePx / 2f - touchSlopPx
                            val outerRadius = radius + selectedStrokePx / 2f + touchSlopPx

                            if (dist < innerRadius) {
                                onSelectCategory(null)
                                return@detectTapGestures
                            }
                            if (dist <= outerRadius) {
                                val rawDeg = atan2(dy.toDouble(), dx.toDouble()) * (180.0 / PI)
                                val clockDeg = ((rawDeg + 360.0 + 90.0) % 360.0).toFloat()
                                val hit = renderSlices.firstOrNull { slice ->
                                    val startFromTop = (slice.startAngle + 90f + 360f) % 360f
                                    val end = startFromTop + slice.sweepAngle
                                    if (end <= 360f) {
                                        clockDeg in startFromTop..end
                                    } else {
                                        clockDeg >= startFromTop || clockDeg <= (end - 360f)
                                    }
                                }
                                if (hit != null && !hit.isAggregatedOther) {
                                    onSelectCategory(hit.label)
                                } else {
                                    onSelectCategory(null)
                                }
                            }
                        }
                    },
            ) {
                val diameter = minOf(size.width, size.height) - selectedStrokePx
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)
                val progress = sweepProgress.value

                renderSlices.forEach { slice ->
                    val animPair = sliceAnimations[slice.label]
                    val alpha = animPair?.first?.value ?: 1f
                    val strokeWidth = animPair?.second?.value ?: baseStrokePx
                    val animatedSweep = slice.sweepAngle * progress
                    if (animatedSweep > 0.2f) {
                        val strokeStyle = when (strokeWidth) {
                            baseStrokePx -> baseStroke
                            selectedStrokePx -> selectedStroke
                            else -> Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        }
                        drawArc(
                            color = slice.color.copy(alpha = slice.color.alpha * alpha),
                            startAngle = slice.startAngle,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = strokeStyle,
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = selectedRender,
                contentKey = { it?.label },
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else {
                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(200)))
                            .togetherWith(fadeOut(tween(130)))
                    }
                },
                label = "DonutCenterReadout",
            ) { activeRender ->
                Column(
                    modifier = Modifier
                        .widthIn(max = 128.dp)
                        .padding(horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (activeRender != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(Modifier.size(7.dp).background(activeRender.color, CircleShape))
                            Text(
                                activeRender.label,
                                style = dashboardType(12, medium = true),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            ledger.formatAmount(activeRender.amount),
                            style = dashboardType(18, medium = true),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            "${activeRender.percentInt}% of ${snapshot.flowType.label.lowercase()}",
                            style = dashboardType(11, color = DashboardMuted),
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        Text(
                            snapshot.flowType.label,
                            style = dashboardType(12, color = DashboardMuted),
                        )
                        Text(
                            formatApproximateSpend(snapshot.activeFlowTotal, ledger),
                            style = dashboardType(22, medium = true),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        val count = snapshot.slices.size
                        Text(
                            "$count ${if (count == 1) "category" else "categories"}",
                            style = dashboardType(11, color = DashboardMuted),
                        )
                    }
                }
            }
        }

        // Pie chart legend showing color dot, category name, share %, and total amount spent/received
        Column(
            modifier = Modifier.fillMaxWidth().tabParallax(order = 4, distance = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            slices.forEach { slice ->
                val sliceColor = customColors[slice.category] ?: mutedOtherColor
                val isSelected = selectedCategory == slice.category
                val dimmed = selectedCategory != null && !isSelected
                val rowBg by animateColorAsState(
                    targetValue = if (isSelected) DashboardLavender.copy(alpha = 0.45f) else Color.Transparent,
                    animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 1f, stiffness = 460f),
                    label = "DonutLegendRowBg-${slice.category}",
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(rowBg)
                        .clickable(role = Role.Button) { onSelectCategory(slice.category) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .background(
                                sliceColor.copy(alpha = sliceColor.alpha * if (dimmed) 0.35f else 1f),
                                CircleShape,
                            ),
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            slice.category,
                            modifier = Modifier.weight(1f, fill = false),
                            style = dashboardType(
                                14,
                                medium = isSelected,
                                color = if (dimmed) DashboardMuted else DashboardInk,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${slice.percentInt}%",
                            style = dashboardType(12, color = DashboardMuted),
                        )
                    }
                    Text(
                        ledger.formatAmount(slice.amount),
                        style = dashboardType(
                            14,
                            medium = true,
                            color = if (dimmed) DashboardMuted else DashboardInk,
                        ),
                    )
                }
            }
        }

        var lastActionableCategory by remember { mutableStateOf<String?>(null) }
        val showInspectPill = selectedRender != null && !selectedRender.isAggregatedOther
        if (selectedRender != null && !selectedRender.isAggregatedOther) {
            lastActionableCategory = selectedRender.label
        }
        AnimatedVisibility(
            visible = showInspectPill,
            enter = expandVertically(spring(dampingRatio = 0.92f, stiffness = 440f)) + fadeIn(),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
        ) {
            val actionCategory = lastActionableCategory ?: return@AnimatedVisibility
            Row(
                modifier = Modifier.fillMaxWidth().tabParallax(order = 4, distance = 16.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(DashboardInk.copy(alpha = 0.055f))
                        .clickable(role = Role.Button) { onInspectInHistory(actionCategory) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        "View $actionCategory entries",
                        style = dashboardType(12, medium = true),
                    )
                    HomeIcon(HomeGlyph.Chevron, DashboardInk, Modifier.size(12.dp))
                }
            }
        }
    }
}

@Composable
private fun AnalyticsTrendSection(
    ledger: Ledger,
    snapshot: AnalyticsSnapshot,
    trendRange: AnalyticsTrendRange,
    chartStyle: AnalyticsTrendChartStyle,
    trendBuckets: List<AnalyticsTrendBucket>,
    inspectedBucketId: String?,
    customStartDate: LocalDate,
    customEndDate: LocalDate,
    dateFormat: DateTimeFormatter,
    monthTitleFormat: DateTimeFormatter,
    onSelectTrendRange: (AnalyticsTrendRange) -> Unit,
    onSelectChartStyle: (AnalyticsTrendChartStyle) -> Unit,
    onPickCustomStart: () -> Unit,
    onPickCustomEnd: () -> Unit,
    onInspectBucket: (String) -> Unit,
    onJumpToMonth: (YearMonth) -> Unit,
) {
    val activeBucket = trendBuckets.firstOrNull { it.id == inspectedBucketId } ?: trendBuckets.lastOrNull()

    Column(modifier = Modifier.fillMaxWidth().tabParallax(order = 4, distance = 12.dp)) {
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 10.dp),
            color = DashboardBorder,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 18.dp, bottom = 18.dp),
        ) {
            AnalyticsFlexibleTrendChart(
                ledger = ledger,
                trendRange = trendRange,
                chartStyle = chartStyle,
                buckets = trendBuckets,
                activeBucket = activeBucket,
                scope = snapshot.scope,
                selectedMonth = snapshot.selectedMonth,
                customStartDate = customStartDate,
                customEndDate = customEndDate,
                dateFormat = dateFormat,
                monthTitleFormat = monthTitleFormat,
                onSelectTrendRange = onSelectTrendRange,
                onSelectChartStyle = onSelectChartStyle,
                onPickCustomStart = onPickCustomStart,
                onPickCustomEnd = onPickCustomEnd,
                onInspectBucket = onInspectBucket,
                onJumpToMonth = onJumpToMonth,
            )
        }
    }
}

@Composable
private fun AnalyticsFlexibleTrendChart(
    ledger: Ledger,
    trendRange: AnalyticsTrendRange,
    chartStyle: AnalyticsTrendChartStyle,
    buckets: List<AnalyticsTrendBucket>,
    activeBucket: AnalyticsTrendBucket?,
    scope: AnalyticsScope,
    selectedMonth: YearMonth,
    customStartDate: LocalDate,
    customEndDate: LocalDate,
    dateFormat: DateTimeFormatter,
    monthTitleFormat: DateTimeFormatter,
    onSelectTrendRange: (AnalyticsTrendRange) -> Unit,
    onSelectChartStyle: (AnalyticsTrendChartStyle) -> Unit,
    onPickCustomStart: () -> Unit,
    onPickCustomEnd: () -> Unit,
    onInspectBucket: (String) -> Unit,
    onJumpToMonth: (YearMonth) -> Unit,
) {
    val maxVal = remember(buckets) {
        buckets.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1L) ?: 1L
    }
    val rangeIncome = remember(buckets) { buckets.sumOf { it.income } }
    val rangeExpense = remember(buckets) { buckets.sumOf { it.expense } }
    val ink = DashboardInk
    val canvasColor = DashboardCanvas
    val border = DashboardBorder
    val density = LocalDensity.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Section title + In/Out legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Trend",
                modifier = Modifier.semantics { heading() },
                style = dashboardType(18, medium = true),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(Modifier.size(8.dp).background(ink, CircleShape))
                    Text("In", style = dashboardType(12, color = DashboardMuted))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(Modifier.size(8.dp).background(DashboardOrange, CircleShape))
                    Text("Out", style = dashboardType(12, color = DashboardMuted))
                }
            }
        }

        // Pill selectors for Trend range & Chart style (Line chart vs Bar chart)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillSelector(
                label = trendRange.displayName,
                glyph = HomeGlyph.Calendar,
                options = AnalyticsTrendRange.entries,
                selected = trendRange,
                optionLabel = { it.displayName },
                optionGlyph = { HomeGlyph.Calendar },
                onSelect = onSelectTrendRange,
            )
            PillSelector(
                label = chartStyle.label,
                glyph = when (chartStyle) {
                    AnalyticsTrendChartStyle.Line -> HomeGlyph.LineChart
                    AnalyticsTrendChartStyle.Bars -> HomeGlyph.Analytics
                },
                options = AnalyticsTrendChartStyle.entries,
                selected = chartStyle,
                optionLabel = { it.label },
                optionGlyph = { option ->
                    when (option) {
                        AnalyticsTrendChartStyle.Line -> HomeGlyph.LineChart
                        AnalyticsTrendChartStyle.Bars -> HomeGlyph.Analytics
                    }
                },
                onSelect = onSelectChartStyle,
            )
        }

        // Custom date range pickers when Custom is selected
        AnimatedVisibility(
            visible = trendRange == AnalyticsTrendRange.Custom,
            enter = expandVertically(spring(dampingRatio = 0.92f, stiffness = 420f)) + fadeIn(),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TrendCustomDatePill(
                    label = "From",
                    value = customStartDate.format(dateFormat),
                    onClick = onPickCustomStart,
                    modifier = Modifier.weight(1f),
                )
                TrendCustomDatePill(
                    label = "To",
                    value = customEndDate.format(dateFormat),
                    onClick = onPickCustomEnd,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Active bucket & range summary
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (activeBucket != null) {
                val inText = if (activeBucket.income == 0L) ledger.formatAmount(0L) else formatApproximateSpend(activeBucket.income, ledger)
                val outText = if (activeBucket.expense == 0L) ledger.formatAmount(0L) else formatApproximateSpend(activeBucket.expense, ledger)
                Text(
                    "${activeBucket.fullLabel} · In $inText · Out $outText",
                    style = dashboardType(12, color = DashboardMuted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (trendRange != AnalyticsTrendRange.OneMonth) {
                val rangeInText = if (rangeIncome == 0L) ledger.formatAmount(0L) else formatApproximateSpend(rangeIncome, ledger)
                val rangeOutText = if (rangeExpense == 0L) ledger.formatAmount(0L) else formatApproximateSpend(rangeExpense, ledger)
                Text(
                    "Range total · In $rangeInText · Out $rangeOutText",
                    style = dashboardType(11, color = DashboardMuted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        val scrollableBars = buckets.size > 7
        val horizontalScrollState = rememberScrollState()
        val reducedMotion = rememberReducedMotion()
        var trendComposedOnce by remember { mutableStateOf(false) }
        val chartReveal = remember { Animatable(1f) }
        LaunchedEffect(trendRange, chartStyle, customStartDate, customEndDate, reducedMotion) {
            if (!reducedMotion && trendComposedOnce) {
                chartReveal.snapTo(0.15f)
                chartReveal.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                )
            } else {
                chartReveal.snapTo(1f)
            }
            trendComposedOnce = true
        }
        LaunchedEffect(trendRange, buckets.size, customStartDate, customEndDate) {
            if (scrollableBars) {
                horizontalScrollState.scrollTo(horizontalScrollState.maxValue)
            }
        }

        val barWidthPx = with(density) { if (buckets.size <= 3) 14.dp.toPx() else 10.dp.toPx() }
        val pairGapPx = with(density) { 4.dp.toPx() }
        val cornerPx = with(density) { 5.dp.toPx() }
        val minTickPx = with(density) { 3.dp.toPx() }
        val topPadPx = with(density) { 8.dp.toPx() }
        val lineBottomPadPx = with(density) { 8.dp.toPx() }
        val lineStrokePx = with(density) { 2.5.dp.toPx() }
        val dotRadiusPx = with(density) { 3.5.dp.toPx() }
        val activeDotOuterPx = with(density) { 5.5.dp.toPx() }
        val activeDotInnerPx = with(density) { 2.5.dp.toPx() }
        val expenseAccent = DashboardOrange
        val columnDp = 54.dp

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val containerWidth = maxWidth
            val chartWidthModifier = if (scrollableBars) {
                Modifier.width(maxOf(containerWidth, columnDp * buckets.size))
            } else {
                Modifier.fillMaxWidth()
            }

            Column(
                modifier = if (scrollableBars) {
                    Modifier.fillMaxWidth().horizontalScroll(horizontalScrollState)
                } else {
                    Modifier.fillMaxWidth()
                },
            ) {
                Spacer(
                    modifier = chartWidthModifier
                        .height(140.dp)
                        .matchAppRefreshRate()
                        .pointerInput(buckets) {
                            detectTapGestures { offset ->
                                if (buckets.isEmpty()) return@detectTapGestures
                                val colWidth = size.width / buckets.size.toFloat()
                                val idx = (offset.x / colWidth).toInt().coerceIn(0, buckets.lastIndex)
                                onInspectBucket(buckets[idx].id)
                            }
                        }
                        .drawWithCache {
                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                            val lineStroke = Stroke(
                                width = lineStrokePx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            )
                            val strokePath = Path()
                            val fillPath = Path()
                            val expenseFillBrush = Brush.verticalGradient(
                                colors = listOf(
                                    expenseAccent.copy(alpha = 0.12f),
                                    expenseAccent.copy(alpha = 0.0f),
                                ),
                                startY = topPadPx,
                                endY = size.height,
                            )
                            val incomeFillBrush = Brush.verticalGradient(
                                colors = listOf(
                                    ink.copy(alpha = 0.12f),
                                    ink.copy(alpha = 0.0f),
                                ),
                                startY = topPadPx,
                                endY = size.height,
                            )

                            onDrawBehind {
                                val colCount = buckets.size.coerceAtLeast(1)
                                val colWidth = size.width / colCount.toFloat()
                                val chartHeight = (size.height - topPadPx).coerceAtLeast(1f)
                                val midY = topPadPx + chartHeight / 2f
                                val reveal = chartReveal.value

                                drawLine(
                                    color = border.copy(alpha = 0.7f),
                                    start = Offset(0f, midY),
                                    end = Offset(size.width, midY),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = dashEffect,
                                )
                                drawLine(
                                    color = border,
                                    start = Offset(0f, size.height),
                                    end = Offset(size.width, size.height),
                                    strokeWidth = 1.dp.toPx(),
                                )

                                val activeIndex = buckets.indexOfFirst { it.id == activeBucket?.id }
                                if (activeIndex >= 0) {
                                    val colLeft = activeIndex * colWidth
                                    drawRoundRect(
                                        color = ink.copy(alpha = 0.05f),
                                        topLeft = Offset(colLeft + 4.dp.toPx(), 0f),
                                        size = Size((colWidth - 8.dp.toPx()).coerceAtLeast(1f), size.height),
                                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                                    )
                                }

                                when (chartStyle) {
                                    AnalyticsTrendChartStyle.Bars -> {
                                        buckets.forEachIndexed { index, point ->
                                            val isFocused = index == activeIndex
                                            val colLeft = index * colWidth
                                            val centerX = colLeft + colWidth / 2f

                                            val incomeHeight = if (point.income == 0L) {
                                                minTickPx
                                            } else {
                                                (((point.income.toDouble() / maxVal.toDouble()).toFloat() * chartHeight) * reveal)
                                                    .coerceAtLeast(minTickPx)
                                            }
                                            val expenseHeight = if (point.expense == 0L) {
                                                minTickPx
                                            } else {
                                                (((point.expense.toDouble() / maxVal.toDouble()).toFloat() * chartHeight) * reveal)
                                                    .coerceAtLeast(minTickPx)
                                            }

                                            val incomeColor = when {
                                                point.income == 0L -> border
                                                isFocused -> ink
                                                else -> ink.copy(alpha = 0.28f)
                                            }
                                            val expenseColor = when {
                                                point.expense == 0L -> border
                                                isFocused -> expenseAccent
                                                else -> expenseAccent.copy(alpha = 0.45f)
                                            }

                                            val totalPairWidth = barWidthPx * 2f + pairGapPx
                                            val incomeLeft = centerX - totalPairWidth / 2f
                                            val expenseLeft = incomeLeft + barWidthPx + pairGapPx

                                            drawRoundRect(
                                                color = incomeColor,
                                                topLeft = Offset(incomeLeft, size.height - incomeHeight),
                                                size = Size(barWidthPx, incomeHeight),
                                                cornerRadius = CornerRadius(cornerPx, cornerPx),
                                            )
                                            drawRoundRect(
                                                color = expenseColor,
                                                topLeft = Offset(expenseLeft, size.height - expenseHeight),
                                                size = Size(barWidthPx, expenseHeight),
                                                cornerRadius = CornerRadius(cornerPx, cornerPx),
                                            )
                                        }
                                    }

                                    AnalyticsTrendChartStyle.Line -> {
                                        if (buckets.isNotEmpty()) {
                                            val baselineY = size.height - lineBottomPadPx
                                            val usableHeight = (baselineY - topPadPx).coerceAtLeast(1f)
                                            if (activeIndex >= 0) {
                                                val activeX = activeIndex * colWidth + colWidth / 2f
                                                drawLine(
                                                    color = ink.copy(alpha = 0.16f),
                                                    start = Offset(activeX, topPadPx),
                                                    end = Offset(activeX, size.height),
                                                    strokeWidth = 1.dp.toPx(),
                                                )
                                            }

                                            fun seriesOffsets(valueOf: (AnalyticsTrendBucket) -> Long): List<Offset> =
                                                buckets.mapIndexed { index, bucket ->
                                                    val x = index * colWidth + colWidth / 2f
                                                    val ratio = (valueOf(bucket).toDouble() / maxVal.toDouble())
                                                        .toFloat()
                                                        .coerceIn(0f, 1f)
                                                    Offset(x, baselineY - ratio * usableHeight * reveal)
                                                }

                                            fun drawSmoothSeries(
                                                points: List<Offset>,
                                                color: Color,
                                                fillBrush: Brush,
                                            ) {
                                                if (points.size >= 2) {
                                                    strokePath.rewind()
                                                    strokePath.moveTo(points.first().x, points.first().y)
                                                    for (i in 0 until points.lastIndex) {
                                                        val p0 = points[i]
                                                        val p1 = points[i + 1]
                                                        val midX = (p0.x + p1.x) / 2f
                                                        strokePath.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                                                    }
                                                    fillPath.rewind()
                                                    fillPath.addPath(strokePath)
                                                    fillPath.lineTo(points.last().x, size.height)
                                                    fillPath.lineTo(points.first().x, size.height)
                                                    fillPath.close()
                                                    drawPath(path = fillPath, brush = fillBrush)
                                                    drawPath(path = strokePath, color = color, style = lineStroke)
                                                }

                                                points.forEachIndexed { index, pt ->
                                                    if (index == activeIndex) {
                                                        drawCircle(color = color, radius = activeDotOuterPx, center = pt)
                                                        drawCircle(color = canvasColor, radius = activeDotInnerPx, center = pt)
                                                    } else if (points.size <= 16) {
                                                        drawCircle(color = color, radius = dotRadiusPx, center = pt)
                                                    }
                                                }
                                            }

                                            drawSmoothSeries(
                                                seriesOffsets { it.expense },
                                                expenseAccent,
                                                expenseFillBrush,
                                            )
                                            drawSmoothSeries(
                                                seriesOffsets { it.income },
                                                ink,
                                                incomeFillBrush,
                                            )
                                        }
                                    }
                                }
                            }
                        },
                )

                Row(modifier = chartWidthModifier) {
                    buckets.forEach { point ->
                        val isFocused = activeBucket?.id == point.id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { onInspectBucket(point.id) }
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                point.shortLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = dashboardType(
                                    11,
                                    medium = isFocused,
                                    color = if (isFocused) DashboardInk else DashboardMuted,
                                ),
                            )
                        }
                    }
                }
            }
        }

        val targetMonth = activeBucket?.targetMonth
        var lastJumpMonth by remember { mutableStateOf<YearMonth?>(null) }
        val showJumpPill = scope == AnalyticsScope.ByMonth && targetMonth != null && targetMonth != selectedMonth
        if (showJumpPill && targetMonth != null) {
            lastJumpMonth = targetMonth
        }
        AnimatedVisibility(
            visible = showJumpPill,
            enter = expandVertically(spring(dampingRatio = 0.92f, stiffness = 440f)) + fadeIn(),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
        ) {
            val jumpMonth = lastJumpMonth ?: return@AnimatedVisibility
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(DashboardSurface)
                        .border(1.dp, DashboardBorder, CircleShape)
                        .clickable(role = Role.Button) { onJumpToMonth(jumpMonth) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        "View ${jumpMonth.format(monthTitleFormat)}",
                        style = dashboardType(12, medium = true),
                    )
                    HomeIcon(HomeGlyph.Chevron, DashboardInk, Modifier.size(12.dp))
                }
            }
        }
    }
}

@Composable
private fun TrendCustomDatePill(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(DashboardCanvas)
            .border(1.dp, DashboardBorder, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HomeIcon(HomeGlyph.Calendar, DashboardInk, Modifier.size(15.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(label, style = dashboardType(10, color = DashboardMuted))
            Text(
                value,
                style = dashboardType(12, medium = true),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AnalyticsActiveFilterStrip(
    walletIds: Set<Long>,
    walletNames: Map<Long, String>,
    onRemoveWallet: (Long) -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        walletIds.forEach { walletId ->
            val name = walletNames[walletId] ?: "Wallet"
            AnalyticsDismissibleChip(name) { onRemoveWallet(walletId) }
        }
        Box(
            modifier = Modifier
                .heightIn(min = 32.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onResetAll)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Clear", style = dashboardType(12, medium = true, color = DashboardOrange))
        }
    }
}

@Composable
private fun AnalyticsDismissibleChip(label: String, onClear: () -> Unit) {
    Row(
        modifier = Modifier
            .heightIn(min = 32.dp)
            .clip(CircleShape)
            .background(DashboardInk)
            .clickable(role = Role.Button, onClick = onClear)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            label,
            style = dashboardType(12, medium = true, color = DashboardCanvas),
            maxLines = 1,
        )
        Text("×", style = dashboardType(13, medium = true, color = DashboardCanvas.copy(alpha = 0.78f)))
    }
}

@Composable
private fun AnalyticsFilterDialog(
    wallets: List<Wallet>,
    initialFlowType: AnalyticsFlowType,
    initialWalletIds: Set<Long>,
    onDismiss: () -> Unit,
    onApply: (AnalyticsFlowType, Set<Long>) -> Unit,
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        var flow by remember(initialFlowType) { mutableStateOf(initialFlowType) }
        var walletSelection by remember(initialWalletIds) { mutableStateOf(initialWalletIds) }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(26.dp),
            color = DashboardCanvas,
            border = BorderStroke(1.dp, DashboardBorder),
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .background(DashboardInk.copy(alpha = 0.055f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(HomeGlyph.Filter, DashboardInk, Modifier.size(19.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Filter analytics",
                            modifier = Modifier.semantics { heading() },
                            style = dashboardType(20, medium = true),
                        )
                        Text(
                            "Choose flow and wallets",
                            style = dashboardType(13, color = DashboardMuted),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Flow", style = dashboardType(13, medium = true))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AnalyticsFlowType.entries.forEach { option ->
                            AnalyticsFilterOptionPill(
                                label = option.label,
                                selected = flow == option,
                                onClick = { flow = option },
                            )
                        }
                    }
                }

                if (wallets.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Wallets", style = dashboardType(13, medium = true))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AnalyticsFilterOptionPill(
                                label = "All wallets",
                                selected = walletSelection.isEmpty(),
                                onClick = { walletSelection = emptySet() },
                            )
                            wallets.forEach { wallet ->
                                val selected = wallet.id in walletSelection
                                AnalyticsFilterOptionPill(
                                    label = wallet.name,
                                    selected = selected,
                                    onClick = {
                                        walletSelection = if (selected) {
                                            walletSelection - wallet.id
                                        } else {
                                            walletSelection + wallet.id
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .background(DashboardInk.copy(alpha = 0.06f))
                            .clickable(role = Role.Button) {
                                onApply(AnalyticsFlowType.Expenses, emptySet())
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Reset", style = dashboardType(14, medium = true))
                    }
                    Button(
                        onClick = { onApply(flow, walletSelection) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DashboardInk,
                            contentColor = DashboardCanvas,
                        ),
                    ) {
                        Text("Apply", style = dashboardType(14, medium = true, color = Color.Unspecified))
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsFilterOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val ink = if (selected) DashboardCanvas else DashboardInk
    Box(
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(CircleShape)
            .background(if (selected) DashboardInk else DashboardCanvas)
            .border(1.dp, if (selected) DashboardInk else DashboardBorder, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = dashboardType(13, medium = true, color = ink))
    }
}

@Composable
private fun EmptyAnalyticsState(
    hasWallets: Boolean,
    onAddTransaction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(56.dp)
                .background(DashboardInk.copy(alpha = 0.055f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            HomeIcon(HomeGlyph.Analytics, DashboardInk, Modifier.size(24.dp))
        }
        Text(
            "No activity to analyze",
            modifier = Modifier.padding(top = 4.dp).semantics { heading() },
            textAlign = TextAlign.Center,
            style = dashboardType(18, medium = true),
        )
        Text(
            "Add income or expenses to view spending breakdowns and cash flow trends.",
            modifier = Modifier.widthIn(max = 272.dp),
            textAlign = TextAlign.Center,
            style = dashboardType(13, color = DashboardMuted),
        )
        TextButton(
            onClick = onAddTransaction,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Box(
                Modifier.size(22.dp).background(DashboardSurface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                HomeIcon(HomeGlyph.Add, DashboardInk, Modifier.size(13.dp))
            }
            Text(
                if (hasWallets) "Add transaction" else "Add wallet",
                modifier = Modifier.padding(start = 8.dp),
                style = dashboardType(13, medium = true),
            )
        }
    }
}

private fun buildDonutRenderSlices(
    slices: List<AnalyticsCategorySlice>,
    categoryColors: Map<String, Color>,
    otherColor: Color,
): List<DonutSliceRender> {
    if (slices.isEmpty()) return emptyList()

    val maxDirectSlices = 7
    val chartItems: List<DonutSliceRenderInput> = if (slices.size <= maxDirectSlices) {
        slices.map { slice ->
            DonutSliceRenderInput(
                label = slice.category,
                amount = slice.amount,
                shareFraction = slice.shareFraction,
                percentInt = slice.percentInt,
                color = categoryColors[slice.category] ?: otherColor,
                isAggregatedOther = false,
            )
        }
    } else {
        val top = slices.take(maxDirectSlices - 1)
        val rest = slices.drop(maxDirectSlices - 1)
        val totalAmount = slices.sumOf { it.amount }.coerceAtLeast(1L)
        val otherAmount = rest.sumOf { it.amount }
        val otherShare = (otherAmount.toDouble() / totalAmount.toDouble()).toFloat().coerceIn(0f, 1f)
        top.map { slice ->
            DonutSliceRenderInput(
                label = slice.category,
                amount = slice.amount,
                shareFraction = slice.shareFraction,
                percentInt = slice.percentInt,
                color = categoryColors[slice.category] ?: otherColor,
                isAggregatedOther = false,
            )
        } + DonutSliceRenderInput(
            label = if (top.any { it.category == "Others" }) "Other categories" else "Others",
            amount = otherAmount,
            shareFraction = otherShare,
            percentInt = kotlin.math.round(otherShare * 100f).toInt().coerceIn(0, 100),
            color = otherColor,
            isAggregatedOther = true,
        )
    }

    if (chartItems.size == 1) {
        val single = chartItems.single()
        return listOf(
            DonutSliceRender(
                label = single.label,
                amount = single.amount,
                shareFraction = 1f,
                percentInt = 100,
                color = single.color,
                startAngle = -90f,
                sweepAngle = 360f,
                isAggregatedOther = single.isAggregatedOther,
            ),
        )
    }

    val gapDegrees = 2.6f
    val availableSweep = 360f - gapDegrees * chartItems.size
    val minSweep = 5f
    val rawSweeps = chartItems.map { it.shareFraction * availableSweep }
    val fixedMask = rawSweeps.map { it < minSweep }
    val fixedCount = fixedMask.count { it }
    val fixedTotal = fixedCount * minSweep
    val remainingSweep = (availableSweep - fixedTotal).coerceAtLeast(0f)
    val unfixedSum = rawSweeps.filterIndexed { index, _ -> !fixedMask[index] }.sum().coerceAtLeast(0.001f)

    var cursor = -90f
    return chartItems.mapIndexed { index, item ->
        val sweep = if (fixedMask[index]) {
            minSweep
        } else {
            (rawSweeps[index] / unfixedSum) * remainingSweep
        }
        val slice = DonutSliceRender(
            label = item.label,
            amount = item.amount,
            shareFraction = item.shareFraction,
            percentInt = item.percentInt,
            color = item.color,
            startAngle = cursor,
            sweepAngle = sweep,
            isAggregatedOther = item.isAggregatedOther,
        )
        cursor += sweep + gapDegrees
        slice
    }
}

private data class DonutSliceRenderInput(
    val label: String,
    val amount: Long,
    val shareFraction: Float,
    val percentInt: Int,
    val color: Color,
    val isAggregatedOther: Boolean,
)

@Preview(name = "Analytics empty light", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun AnalyticsEmptyPreviewLight() {
    val ledger = Ledger("INR", emptyList(), emptyList(), currencySymbol = "₹")
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(containerColor = DashboardCanvas) { padding ->
            AnalyticsScreen(
                ledger = ledger,
                month = YearMonth.of(2026, 12),
                zone = ZoneId.systemDefault(),
                onBack = {},
                onAddTransaction = {},
                onOpenCategory = { _, _, _ -> },
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Preview(name = "Analytics populated light", widthDp = 393, heightDp = 1280, showBackground = true)
@Composable
private fun AnalyticsPopulatedPreviewLight() {
    val ledger = sampleAnalyticsLedger()
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(containerColor = DashboardCanvas) { padding ->
            AnalyticsScreen(
                ledger = ledger,
                month = YearMonth.of(2026, 12),
                zone = ZoneId.systemDefault(),
                onBack = {},
                onAddTransaction = {},
                onOpenCategory = { _, _, _ -> },
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Preview(name = "Analytics custom trend dark", widthDp = 393, heightDp = 1280, showBackground = true)
@Composable
private fun AnalyticsCustomTrendPreviewDark() {
    val ledger = sampleAnalyticsLedger(currencyCode = "USD", symbol = "$")
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Scaffold(containerColor = DashboardCanvas) { padding ->
                AnalyticsScreen(
                    ledger = ledger,
                    month = YearMonth.of(2026, 12),
                    zone = ZoneId.systemDefault(),
                    onBack = {},
                    onAddTransaction = {},
                    onOpenCategory = { _, _, _ -> },
                    initialTrendRange = AnalyticsTrendRange.Custom,
                    initialTrendChartStyle = AnalyticsTrendChartStyle.Bars,
                    modifier = Modifier.fillMaxSize().padding(padding),
                )
            }
        }
    }
}

@Preview(name = "Analytics line trend light", widthDp = 393, heightDp = 1280, showBackground = true)
@Composable
private fun AnalyticsLineTrendPreviewLight() {
    val ledger = sampleAnalyticsLedger()
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(containerColor = DashboardCanvas) { padding ->
            AnalyticsScreen(
                ledger = ledger,
                month = YearMonth.of(2026, 12),
                zone = ZoneId.systemDefault(),
                onBack = {},
                onAddTransaction = {},
                onOpenCategory = { _, _, _ -> },
                initialTrendRange = AnalyticsTrendRange.SixMonths,
                initialTrendChartStyle = AnalyticsTrendChartStyle.Line,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Preview(name = "Analytics 1M line dark", widthDp = 393, heightDp = 1280, showBackground = true)
@Composable
private fun AnalyticsOneMonthLinePreviewDark() {
    val ledger = sampleAnalyticsLedger()
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Scaffold(containerColor = DashboardCanvas) { padding ->
                AnalyticsScreen(
                    ledger = ledger,
                    month = YearMonth.of(2026, 12),
                    zone = ZoneId.systemDefault(),
                    onBack = {},
                    onAddTransaction = {},
                    onOpenCategory = { _, _, _ -> },
                    initialTrendRange = AnalyticsTrendRange.OneMonth,
                    initialTrendChartStyle = AnalyticsTrendChartStyle.Line,
                    modifier = Modifier.fillMaxSize().padding(padding),
                )
            }
        }
    }
}

private fun sampleAnalyticsLedger(
    currencyCode: String = "INR",
    symbol: String = "₹",
): Ledger {
    val zone = ZoneId.systemDefault()
    fun instant(year: Int, month: Int, day: Int) =
        LocalDate.of(year, month, day).atTime(12, 0).atZone(zone).toInstant()

    val wallets = listOf(
        Wallet(1L, "Main Bank", WalletType.Bank, 500_000L),
        Wallet(2L, "Everyday Card", WalletType.Card, 0L),
        Wallet(3L, "UPI Wallet", WalletType.Digital, 50_000L),
    )
    val transactions = listOf(
        // Dec 2026
        Transaction(1L, "Salary", 320_000L, TransactionType.Income, "Salary", instant(2026, 12, 1), 1L),
        Transaction(2L, "Freelance", 75_000L, TransactionType.Income, "Freelance", instant(2026, 12, 2), 1L),
        Transaction(3L, "Rent", 95_000L, TransactionType.Expense, "Bills", instant(2026, 12, 1), 1L),
        Transaction(4L, "Groceries", 48_500L, TransactionType.Expense, "Food & drink", instant(2026, 12, 2), 2L),
        Transaction(5L, "Metro & cabs", 18_200L, TransactionType.Expense, "Transport", instant(2026, 12, 2), 3L),
        Transaction(6L, "Sneakers", 29_000L, TransactionType.Expense, "Shopping", instant(2026, 12, 1), 2L),
        Transaction(7L, "Cinema", 9_400L, TransactionType.Expense, "Entertainment", instant(2026, 12, 2), 3L),
        // Nov 2026
        Transaction(8L, "Salary", 320_000L, TransactionType.Income, "Salary", instant(2026, 11, 1), 1L),
        Transaction(9L, "Rent", 95_000L, TransactionType.Expense, "Bills", instant(2026, 11, 1), 1L),
        Transaction(10L, "Dining", 62_000L, TransactionType.Expense, "Food & drink", instant(2026, 11, 12), 2L),
        Transaction(11L, "Health", 22_000L, TransactionType.Expense, "Health", instant(2026, 11, 18), 2L),
        // Oct 2026
        Transaction(12L, "Salary", 310_000L, TransactionType.Income, "Salary", instant(2026, 10, 1), 1L),
        Transaction(13L, "Bills", 110_000L, TransactionType.Expense, "Bills", instant(2026, 10, 4), 1L),
        Transaction(14L, "Food", 54_000L, TransactionType.Expense, "Food & drink", instant(2026, 10, 14), 2L),
        // Sep 2026
        Transaction(15L, "Salary", 310_000L, TransactionType.Income, "Salary", instant(2026, 9, 1), 1L),
        Transaction(16L, "Shopping", 140_000L, TransactionType.Expense, "Shopping", instant(2026, 9, 9), 2L),
    )
    return Ledger(
        currencyCode = currencyCode,
        wallets = calculateBalances(wallets, transactions),
        transactions = transactions,
        currencySymbol = symbol,
    )
}
