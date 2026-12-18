package com.buildsbyaman.spendsense.ui.budgets

import com.buildsbyaman.spendsense.ui.components.AppBackHandler as BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.finance.Budget
import com.buildsbyaman.spendsense.finance.BudgetProgress
import com.buildsbyaman.spendsense.finance.BudgetReport
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.ui.components.PillSelector
import com.buildsbyaman.spendsense.ui.components.DismissibleFilterChip
import com.buildsbyaman.spendsense.ui.components.EmptyFilteredState
import com.buildsbyaman.spendsense.ui.components.ExpandableActionPill
import com.buildsbyaman.spendsense.ui.components.FilterHeaderButton
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.InlineAddPill
import com.buildsbyaman.spendsense.ui.components.InlineFilterPill
import com.buildsbyaman.spendsense.ui.components.LedgerEditorHeader
import com.buildsbyaman.spendsense.ui.components.LedgerReportIndicator
import com.buildsbyaman.spendsense.ui.components.LedgerReportState
import com.buildsbyaman.spendsense.ui.components.LoadingLine
import com.buildsbyaman.spendsense.ui.components.LoadingRowsSkeleton
import com.buildsbyaman.spendsense.ui.components.LoadingSummarySkeleton
import com.buildsbyaman.spendsense.ui.components.MonthHeadingRow
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialog
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.components.TransactionIconButton
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.components.resolveCategoryColorArgb
import com.buildsbyaman.spendsense.ui.components.transactionCategoryGlyph
import com.buildsbyaman.spendsense.ui.home.LocalFloatingNavClearance
import com.buildsbyaman.spendsense.ui.home.tabParallax
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardLavender
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardNegative
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardOrange
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale


private data class GlobalBudgetRowModel(
    val budget: Budget,
    val status: BudgetLifecycleStatus,
    val progress: BudgetProgress?,
    val progressCaption: String?,
)


@Composable
internal fun BudgetsScreen(
    ledger: Ledger,
    month: YearMonth,
    zone: ZoneId,
    saving: Boolean,
    error: String?,
    onBack: () -> Unit,
    onSaveBudget: (Budget) -> Unit,
    onDeleteBudget: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = rememberBudgetsSectionState(month)
    val canAdd = remember(ledger) { availableBudgetCategories(ledger).isNotEmpty() }

    BackHandler(enabled = state.hasBackAction) {
        state.handleBack(saving)
    }

    Box(
        modifier = modifier.fillMaxSize().background(DashboardCanvas),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            LedgerEditorHeader(
                title = "Budgets",
                onBack = onBack,
                enabled = !saving,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (ledger.budgets.isNotEmpty()) {
                            FilterHeaderButton(
                                activeCount = state.activeFilterCount,
                                enabled = !saving,
                                onClick = { state.filterDialogOpen = true },
                            )
                        }
                        TransactionIconButton(
                            glyph = HomeGlyph.Add,
                            label = "Add budget",
                            onClick = { state.openAddDialog(ledger, month) },
                            enabled = canAdd && !saving,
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
                    bottom = 24.dp + LocalFloatingNavClearance.current,
                ),
            ) {
                budgetsSectionItems(
                    state = state,
                    ledger = ledger,
                    currentMonth = month,
                    zone = zone,
                    saving = saving,
                    error = error,
                    showInlineActions = false,
                )
            }
        }
    }

    BudgetsSectionOverlays(
        state = state,
        ledger = ledger,
        saving = saving,
        onSaveBudget = onSaveBudget,
        onDeleteBudget = onDeleteBudget,
    )
}

internal fun LazyListScope.budgetsSectionItems(
    state: BudgetsSectionState,
    ledger: Ledger,
    currentMonth: YearMonth,
    zone: ZoneId,
    saving: Boolean,
    error: String?,
    showInlineActions: Boolean,
    reportState: LedgerReportState<BudgetReport>? = null,
) {
    val report = (reportState as? LedgerReportState.Ready)?.value
    val awaitingReport = reportState != null && report == null && ledger.budgets.isEmpty()
    val loading = reportState == LedgerReportState.Loading && ledger.budgets.isEmpty()
    val selectedMonth = state.selectedMonth
    val (periodStart, periodEnd) = ledger.reportingMonthRange(selectedMonth)
    val (currentPeriodStart, currentPeriodEnd) = ledger.reportingMonthRange(currentMonth)

    val monthProgress = report?.selectedMonth ?: ledger.budgetProgressForMonth(selectedMonth, zone)
    val filteredMonthProgress = monthProgress.filter { entry ->
        val matchesSchedule = when (state.scheduleFilter) {
            BudgetScheduleFilter.All -> true
            BudgetScheduleFilter.Monthly -> entry.budget.repeatsMonthly
            BudgetScheduleFilter.Custom -> !entry.budget.repeatsMonthly
        }
        val matchesStatus = when (state.statusFilter) {
            BudgetStatusFilter.All -> true
            BudgetStatusFilter.OverBudget -> entry.isOverBudget
            BudgetStatusFilter.WithinLimit -> !entry.isOverBudget
        }
        matchesSchedule && matchesStatus
    }

    val currentMonthProgressById = (report?.currentMonth ?: ledger.budgetProgressForMonth(currentMonth, zone))
        .associateBy { it.budget.id }
    val globalRows = buildGlobalBudgetRows(
        ledger = ledger,
        currentMonth = currentMonth,
        currentPeriodStart = currentPeriodStart,
        currentPeriodEnd = currentPeriodEnd,
        currentMonthProgressById = currentMonthProgressById,
        zone = zone,
        endedProgress = report?.endedByBudget,
    )
    val filteredGlobalRows = globalRows.filter { row ->
        val matchesSchedule = when (state.scheduleFilter) {
            BudgetScheduleFilter.All -> true
            BudgetScheduleFilter.Monthly -> row.budget.repeatsMonthly
            BudgetScheduleFilter.Custom -> !row.budget.repeatsMonthly
        }
        val matchesLifecycle = state.lifecycleFilter == null || row.status == state.lifecycleFilter
        matchesSchedule && matchesLifecycle
    }

    val activeFilterCount = state.activeFilterCount
    val canAdd = availableBudgetCategories(ledger).isNotEmpty()
    val dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    val shortDateFormat = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())

    if (error != null) {
        item(key = "budgets-error-banner", contentType = "error") {
            Text(
                error,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                style = dashboardType(13, medium = true, color = DashboardDanger),
            )
        }
    }

    if (ledger.budgets.isEmpty()) {
        item(key = "budgets-empty", contentType = "empty") {
            EmptyBudgetsState(
                canAdd = canAdd && !saving,
                onAdd = { state.openAddDialog(ledger, currentMonth) },
                modifier = Modifier
                    .fillParentMaxWidth()
                    .then(if (showInlineActions) Modifier.fillParentMaxHeight() else Modifier)
                    .tabParallax(order = 0, distance = 24.dp),
            )
        }
        return
    }

    val activeFilters: @Composable (Modifier) -> Unit = { filterModifier ->
        BudgetActiveFilterStrip(
            scope = state.scope,
            scheduleFilter = state.scheduleFilter,
            statusFilter = state.statusFilter,
            lifecycleFilter = state.lifecycleFilter,
            onClearSchedule = { state.scheduleFilter = BudgetScheduleFilter.All },
            onClearStatus = { state.statusFilter = BudgetStatusFilter.All },
            onClearLifecycle = { state.lifecycleFilter = null },
            onResetAll = state::clearFilters,
            modifier = filterModifier,
        )
    }

    if (!showInlineActions) {
        item(key = "budgets-active-filters", contentType = "filters") {
            AnimatedVisibility(
                visible = activeFilterCount > 0,
                enter = expandVertically(spring(dampingRatio = 0.92f, stiffness = 420f)) + fadeIn(),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
            ) {
                activeFilters(
                    Modifier
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .tabParallax(order = 1, distance = 16.dp),
                )
            }
        }
    }

    item(key = "budgets-period-summary", contentType = "period-summary") {
        val monthTitleFormat = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (state.scope == BudgetViewScope.Monthly) {
                MonthHeadingRow(
                    selectedMonth = selectedMonth,
                    monthTitleFormat = monthTitleFormat,
                    animationLabel = "BudgetMonthTitle",
                    onPrevious = { state.selectMonth(selectedMonth.minusMonths(1)) },
                    onNext = { state.selectMonth(selectedMonth.plusMonths(1)) },
                    modifier = Modifier.tabParallax(order = 0, distance = 24.dp),
                )
            } else {
                val monthlyCount = filteredGlobalRows.count { it.budget.repeatsMonthly }
                val customCount = filteredGlobalRows.size - monthlyCount
                Column(
                    modifier = Modifier.tabParallax(order = 0, distance = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        "All budgets",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(18, medium = true),
                    )
                    val countSubtitle = buildString {
                        append("${filteredGlobalRows.size} ")
                        append(if (filteredGlobalRows.size == 1) "budget" else "budgets")
                        if (monthlyCount > 0) append(" · $monthlyCount monthly")
                        if (customCount > 0) append(" · $customCount custom")
                    }
                    if (loading) {
                        LoadingLine("Loading budget count", Modifier.fillMaxWidth(0.6f))
                    } else if (!awaitingReport) {
                        Text(countSubtitle, style = dashboardType(12, color = DashboardMuted))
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
                            label = state.scope.label,
                            glyph = state.scope.glyph,
                            options = BudgetViewScope.entries,
                            selected = state.scope,
                            optionLabel = { it.label },
                            optionGlyph = { it.glyph },
                            onSelect = { next ->
                                if (state.scope != next) {
                                    state.scope = next
                                    state.expandedBudgetId = null
                                }
                            },
                            modifier = Modifier.weight(1f, fill = false),
                            compact = compact,
                            enabled = !saving,
                        )
                    }
                    if (showInlineActions) {
                        InlineFilterPill(
                            activeCount = activeFilterCount,
                            enabled = !saving,
                            compact = compact,
                            onClick = { state.filterDialogOpen = true },
                        )
                        if (canAdd) {
                            InlineAddPill(
                                contentDescription = "Add budget",
                                enabled = !saving,
                                compact = compact,
                                onClick = { state.openAddDialog(ledger, currentMonth) },
                            )
                        }
                    }
                }
            }

            if (showInlineActions) {
                AnimatedVisibility(
                    visible = activeFilterCount > 0,
                    enter = expandVertically(spring(dampingRatio = 0.92f, stiffness = 420f)) + fadeIn(),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
                ) {
                    activeFilters(Modifier.tabParallax(order = 1, distance = 16.dp))
                }
            }

            if (loading) {
                LoadingSummarySkeleton("Loading budget totals")
            } else if (state.scope == BudgetViewScope.Monthly) {
                if (filteredMonthProgress.isNotEmpty()) {
                    val totalSpent = filteredMonthProgress.sumOf { it.spent }
                    val totalLimit = filteredMonthProgress.sumOf { it.budget.amount }
                    val netDiff = totalLimit - totalSpent
                    Column(
                        modifier = Modifier.tabParallax(order = 2, distance = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            ledger.formatAmount(totalSpent),
                            style = dashboardType(
                                34,
                                medium = true,
                                color = if (netDiff < 0L) DashboardNegative else DashboardInk,
                            ),
                        )
                        val annotatedSummary = buildAnnotatedString {
                            append("of ${ledger.formatAmount(totalLimit)} · ")
                            when {
                                netDiff < 0L -> {
                                    withStyle(SpanStyle(color = DashboardNegative)) {
                                        append("${ledger.formatAmount(-netDiff)} over limit")
                                    }
                                }
                                netDiff == 0L -> append("limit reached")
                                else -> append("${ledger.formatAmount(netDiff)} left")
                            }
                        }
                        Text(
                            text = annotatedSummary,
                            style = dashboardType(13, color = DashboardMuted),
                        )
                    }
                }
            } else if (filteredGlobalRows.isNotEmpty()) {
                val totalLimit = filteredGlobalRows.sumOf { it.budget.amount }
                Column(
                    modifier = Modifier.tabParallax(order = 2, distance = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        ledger.formatAmount(totalLimit),
                        style = dashboardType(34, medium = true),
                    )
                    Text(
                        "Combined budget limit",
                        style = dashboardType(13, color = DashboardMuted),
                    )
                }
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 10.dp),
            color = DashboardBorder,
        )
    }

    if (awaitingReport && reportState != null) {
        item(key = "budgets-loading", contentType = "status") {
            LedgerReportIndicator(reportState) {
                LoadingRowsSkeleton("Loading budgets", Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
            }
        }
        return
    }

    if (state.scope == BudgetViewScope.Monthly) {

        if (monthProgress.isEmpty()) {
            item(key = "budgets-no-in-period", contentType = "empty") {
                val monthTitleFormat = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
                EmptyFilteredState(
                    glyph = HomeGlyph.Budget,
                    modifier = Modifier.tabParallax(order = 3, distance = 16.dp),
                    title = "No budgets for ${selectedMonth.format(monthTitleFormat)}",
                    message = if (selectedMonth.isBefore(currentMonth)) {
                        "No budgets were active in this period."
                    } else {
                        "No budgets apply to this period."
                    },
                    primaryLabel = if (selectedMonth != currentMonth) "Back to current month" else "View all budgets",
                    onPrimary = {
                        if (selectedMonth != currentMonth) {
                            state.selectMonth(currentMonth)
                        } else {
                            state.scope = BudgetViewScope.Global
                        }
                    },
                )
            }
        } else if (filteredMonthProgress.isEmpty()) {
            item(key = "budgets-no-matching-month", contentType = "empty") {
                val monthTitleFormat = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
                EmptyFilteredState(
                    glyph = HomeGlyph.Budget,
                    modifier = Modifier.tabParallax(order = 3, distance = 16.dp),
                    title = "No matching budgets",
                    message = "Try clearing your filters to see all budgets in ${selectedMonth.format(monthTitleFormat)}.",
                    primaryLabel = "Clear filters",
                    onPrimary = state::clearFilters,
                )
            }
        } else {
            itemsIndexed(
                items = filteredMonthProgress,
                key = { _, entry -> "budget-month-$selectedMonth-${entry.budget.id}" },
                contentType = { _, _ -> "budget-month-row" },
            ) { index, entry ->
                val expanded = state.expandedBudgetId == entry.budget.id
                val scheduleText = if (entry.budget.repeatsMonthly) {
                    null
                } else {
                    budgetCompactDates(entry.budget, shortDateFormat, dateFormat)
                }
                BudgetItemRow(
                    ledger = ledger,
                    budget = entry.budget,
                    progress = entry,
                    progressCaption = null,
                    statusTag = null,
                    scheduleLabel = scheduleText,
                    expanded = expanded,
                    showDivider = index < filteredMonthProgress.lastIndex,
                    modifier = Modifier.animateItem(placementSpec = null)
                        .tabParallax(order = 3 + index.coerceAtMost(1), distance = 16.dp),
                    onClick = {
                        state.expandedBudgetId = if (expanded) null else entry.budget.id
                    },
                    onEdit = {
                        state.expandedBudgetId = null
                        state.editorTarget = BudgetEditorTarget(
                            existing = entry.budget,
                            defaultStartDate = periodStart,
                            defaultEndDate = periodEnd,
                        )
                    },
                    onDelete = {
                        state.expandedBudgetId = null
                        state.pendingDelete = entry.budget
                    },
                )
            }
        }
    } else {
        if (filteredGlobalRows.isEmpty()) {
            item(key = "budgets-no-matching-global", contentType = "empty") {
                EmptyFilteredState(
                    glyph = HomeGlyph.Budget,
                    modifier = Modifier.tabParallax(order = 3, distance = 16.dp),
                    title = "No matching budgets",
                    message = "Try clearing your filters to see all configured budgets.",
                    primaryLabel = "Clear filters",
                    onPrimary = state::clearFilters,
                )
            }
        } else {
            itemsIndexed(
                items = filteredGlobalRows,
                key = { _, row -> "budget-global-${row.budget.id}" },
                contentType = { _, _ -> "budget-global-row" },
            ) { index, row ->
                val expanded = state.expandedBudgetId == row.budget.id
                BudgetItemRow(
                    ledger = ledger,
                    budget = row.budget,
                    progress = row.progress,
                    progressCaption = row.progressCaption,
                    statusTag = row.status.label.takeIf { row.status != BudgetLifecycleStatus.Active },
                    scheduleLabel = budgetScheduleSummary(row.budget, dateFormat),
                    expanded = expanded,
                    showDivider = index < filteredGlobalRows.lastIndex,
                    modifier = Modifier.animateItem(placementSpec = null)
                        .tabParallax(order = 3 + index.coerceAtMost(1), distance = 16.dp),
                    onClick = {
                        state.expandedBudgetId = if (expanded) null else row.budget.id
                    },
                    onEdit = {
                        state.expandedBudgetId = null
                        state.editorTarget = BudgetEditorTarget(
                            existing = row.budget,
                            defaultStartDate = currentPeriodStart,
                            defaultEndDate = currentPeriodEnd,
                        )
                    },
                    onDelete = {
                        state.expandedBudgetId = null
                        state.pendingDelete = row.budget
                    },
                )
            }
        }
    }

    item(key = "budgets-footer-actions", contentType = "footer") {
        Column(
            Modifier
                .fillMaxWidth()
                .tabParallax(order = 4, distance = 12.dp)
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (canAdd) {
                TextButton(
                    enabled = !saving,
                    onClick = { state.openAddDialog(ledger, currentMonth) },
                ) {
                    Box(
                        Modifier.size(22.dp).background(DashboardSurface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(HomeGlyph.Add, DashboardInk, Modifier.size(13.dp))
                    }
                    Text(
                        "Add budget",
                        modifier = Modifier.padding(start = 8.dp),
                        style = dashboardType(13, medium = true),
                    )
                }
            } else {
                Text(
                    "All expense categories already have a budget.",
                    style = dashboardType(12, color = DashboardMuted),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
internal fun BudgetsSectionOverlays(
    state: BudgetsSectionState,
    ledger: Ledger,
    saving: Boolean,
    onSaveBudget: (Budget) -> Unit,
    onDeleteBudget: (Long) -> Unit,
) {
    SpendSenseDialogHost(
        visible = state.filterDialogOpen,
        onDismissRequest = { state.filterDialogOpen = false },
    ) {
        BudgetFilterDialog(
            scope = state.scope,
            initialSchedule = state.scheduleFilter,
            initialStatus = state.statusFilter,
            initialLifecycle = state.lifecycleFilter,
            onDismiss = { state.filterDialogOpen = false },
            onApply = { nextSchedule, nextStatus, nextLifecycle ->
                state.scheduleFilter = nextSchedule
                state.statusFilter = nextStatus
                state.lifecycleFilter = nextLifecycle
                state.expandedBudgetId = null
                state.filterDialogOpen = false
            },
        )
    }

    SpendSenseDialogHost(
        targetState = state.editorTarget,
        onDismissRequest = { if (!saving) state.editorTarget = null },
    ) { target ->
        BudgetEditorDialog(
            ledger = ledger,
            existing = target.existing,
            saving = saving,
            onDismiss = { if (!saving) state.editorTarget = null },
            onSave = { budget ->
                state.editorTarget = null
                onSaveBudget(budget)
            },
            defaultStartDate = target.defaultStartDate,
            defaultEndDate = target.defaultEndDate,
        )
    }

    SpendSenseDialogHost(
        targetState = state.pendingDelete,
        onDismissRequest = { if (!saving) state.pendingDelete = null },
    ) { target ->
        DeleteBudgetDialog(
            budget = target,
            ledger = ledger,
            saving = saving,
            onDismiss = { if (!saving) state.pendingDelete = null },
            onConfirm = {
                state.pendingDelete = null
                onDeleteBudget(target.id)
            },
        )
    }
}

@Composable
private fun BudgetActiveFilterStrip(
    scope: BudgetViewScope,
    scheduleFilter: BudgetScheduleFilter,
    statusFilter: BudgetStatusFilter,
    lifecycleFilter: BudgetLifecycleStatus?,
    onClearSchedule: () -> Unit,
    onClearStatus: () -> Unit,
    onClearLifecycle: () -> Unit,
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
        if (scheduleFilter != BudgetScheduleFilter.All) {
            DismissibleFilterChip(scheduleFilter.label, onClearSchedule)
        }
        if (scope == BudgetViewScope.Monthly && statusFilter != BudgetStatusFilter.All) {
            DismissibleFilterChip(statusFilter.label, onClearStatus)
        }
        if (scope == BudgetViewScope.Global && lifecycleFilter != null) {
            DismissibleFilterChip(lifecycleFilter.label, onClearLifecycle)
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
private fun BudgetFilterDialog(
    scope: BudgetViewScope,
    initialSchedule: BudgetScheduleFilter,
    initialStatus: BudgetStatusFilter,
    initialLifecycle: BudgetLifecycleStatus?,
    onDismiss: () -> Unit,
    onApply: (BudgetScheduleFilter, BudgetStatusFilter, BudgetLifecycleStatus?) -> Unit,
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss,
    ) {
        var schedule by remember(initialSchedule) { mutableStateOf(initialSchedule) }
        var status by remember(initialStatus) { mutableStateOf(initialStatus) }
        var lifecycle by remember(initialLifecycle) { mutableStateOf(initialLifecycle) }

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
                            "Filter budgets",
                            modifier = Modifier.semantics { heading() },
                            style = dashboardType(20, medium = true),
                        )
                        Text(
                            if (scope == BudgetViewScope.Monthly) "Monthly view" else "All budgets view",
                            style = dashboardType(13, color = DashboardMuted),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Schedule", style = dashboardType(13, medium = true))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BudgetScheduleFilter.entries.forEach { option ->
                            BudgetFilterOptionPill(
                                label = option.label,
                                selected = schedule == option,
                                onClick = { schedule = option },
                            )
                        }
                    }
                }

                if (scope == BudgetViewScope.Monthly) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Spending status", style = dashboardType(13, medium = true))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BudgetStatusFilter.entries.forEach { option ->
                                BudgetFilterOptionPill(
                                    label = option.label,
                                    selected = status == option,
                                    onClick = { status = option },
                                )
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Status", style = dashboardType(13, medium = true))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BudgetFilterOptionPill(
                                label = "All",
                                selected = lifecycle == null,
                                onClick = { lifecycle = null },
                            )
                            BudgetLifecycleStatus.entries.forEach { option ->
                                BudgetFilterOptionPill(
                                    label = option.label,
                                    selected = lifecycle == option,
                                    onClick = { lifecycle = option },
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
                                onApply(BudgetScheduleFilter.All, BudgetStatusFilter.All, null)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Reset", style = dashboardType(14, medium = true))
                    }
                    Button(
                        onClick = { onApply(schedule, status, lifecycle) },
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
private fun BudgetFilterOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(CircleShape)
            .background(
                if (selected) DashboardInk.copy(alpha = 0.12f) else DashboardInk.copy(alpha = 0.04f),
            )
            .border(
                1.dp,
                if (selected) DashboardInk.copy(alpha = 0.45f) else DashboardBorder,
                CircleShape,
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = dashboardType(
                13,
                medium = selected,
                color = if (selected) DashboardInk else DashboardMuted,
            ),
        )
    }
}

@Composable
private fun EmptyBudgetsState(
    canAdd: Boolean,
    onAdd: () -> Unit,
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
            HomeIcon(HomeGlyph.Budget, DashboardInk, Modifier.size(24.dp))
        }
        Text(
            "No budgets yet",
            modifier = Modifier.padding(top = 4.dp).semantics { heading() },
            textAlign = TextAlign.Center,
            style = dashboardType(18, medium = true),
        )
        Text(
            "Set a monthly or dated spending limit for an expense category to track what you spend.",
            modifier = Modifier.widthIn(max = 272.dp),
            textAlign = TextAlign.Center,
            style = dashboardType(13, color = DashboardMuted),
        )
        TextButton(
            onClick = onAdd,
            enabled = canAdd,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Box(
                Modifier.size(22.dp).background(DashboardSurface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                HomeIcon(HomeGlyph.Add, DashboardInk, Modifier.size(13.dp))
            }
            Text(
                "Add budget",
                modifier = Modifier.padding(start = 8.dp),
                style = dashboardType(13, medium = true),
            )
        }
    }
}

@Composable
private fun BudgetItemRow(
    ledger: Ledger,
    budget: Budget,
    progress: BudgetProgress?,
    progressCaption: String?,
    statusTag: String?,
    scheduleLabel: String?,
    expanded: Boolean,
    showDivider: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val color = Color(
        resolveCategoryColorArgb(
            budget.category,
            ledger.categoryColorArgb(budget.category, TransactionType.Expense),
        ),
    )
    val glyph = transactionCategoryGlyph(
        budget.category,
        ledger.categoryIconKey(budget.category, TransactionType.Expense),
    )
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
                    .heightIn(min = 76.dp)
                    .padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(DashboardInk.copy(alpha = 0.055f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    HomeIcon(glyph, color, Modifier.size(19.dp))
                }

                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            budget.category,
                            modifier = Modifier.weight(1f, fill = false),
                            style = dashboardType(15, medium = true),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (budget.repeatsMonthly) {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(DashboardInk.copy(alpha = 0.06f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    "Monthly",
                                    style = dashboardType(10, medium = true, color = DashboardMuted),
                                )
                            }
                        }
                        if (statusTag != null) {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(DashboardInk.copy(alpha = 0.08f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    statusTag,
                                    style = dashboardType(10, medium = true, color = DashboardInk),
                                )
                            }
                        }
                    }

                    if (progress == null) {
                        Text(
                            listOfNotNull("${ledger.formatAmount(budget.amount)} limit", scheduleLabel)
                                .joinToString(" · "),
                            style = dashboardType(12, color = DashboardMuted),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        val statusText = when {
                            progress.isOverBudget -> "${ledger.formatAmount(progress.overAmount)} over"
                            progress.remaining == 0L -> "Limit reached"
                            else -> "${ledger.formatAmount(progress.remaining)} left"
                        }
                        val statusColor = if (progress.isOverBudget) DashboardNegative else DashboardMuted
                        val spentPrefix = progressCaption?.let { "$it " }.orEmpty()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "$spentPrefix${ledger.formatAmount(progress.spent)} of ${ledger.formatAmount(budget.amount)}",
                                modifier = Modifier.weight(1f, fill = false).padding(end = 10.dp),
                                style = dashboardType(12, color = DashboardMuted),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                statusText,
                                style = dashboardType(
                                    12,
                                    medium = progress.isOverBudget,
                                    color = statusColor,
                                ),
                                maxLines = 1,
                            )
                        }

                        val reducedMotion = rememberReducedMotion()
                        val animatedFraction by animateFloatAsState(
                            targetValue = progress.progressFraction.coerceIn(0f, 1f),
                            animationSpec = if (reducedMotion) {
                                snap()
                            } else {
                                spring(dampingRatio = 0.92f, stiffness = 360f)
                            },
                            label = "BudgetProgressFraction",
                        )
                        val barColor by animateColorAsState(
                            targetValue = DashboardInk,
                            animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 1f, stiffness = 420f),
                            label = "BudgetProgressColor",
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(DashboardInk.copy(alpha = 0.10f))
                                .semantics {
                                    progressBarRangeInfo = ProgressBarRangeInfo(progress.progressFraction, 0f..1f)
                                },
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(animatedFraction)
                                    .height(6.dp)
                                    .background(barColor, CircleShape),
                            )
                        }

                        if (scheduleLabel != null) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                scheduleLabel,
                                style = dashboardType(11, color = DashboardMuted),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                val chevronRotation by animateFloatAsState(
                    targetValue = if (expanded) 180f else 0f,
                    animationSpec = if (rememberReducedMotion()) {
                        snap()
                    } else {
                        spring(dampingRatio = 0.88f, stiffness = 440f)
                    },
                    label = "BudgetRowChevron",
                )
                HomeIcon(
                    glyph = HomeGlyph.ChevronDown,
                    color = DashboardMuted,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = chevronRotation },
                )
            }

            BudgetInlineActions(
                visible = expanded,
                onEdit = onEdit,
                onDelete = onDelete,
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 10.dp),
                color = DashboardBorder,
            )
        }
    }
}

@Composable
private fun BudgetInlineActions(
    visible: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
            expandFrom = Alignment.Top,
        ) + fadeIn(
            animationSpec = tween(durationMillis = 180, delayMillis = 30),
        ),
        exit = shrinkVertically(
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
            shrinkTowards = Alignment.Top,
        ) + fadeOut(
            animationSpec = tween(durationMillis = 120),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExpandableActionPill(
                label = "Edit",
                glyph = HomeGlyph.Edit,
                containerColor = DashboardSurface,
                borderColor = DashboardBorder,
                contentColor = DashboardInk,
                onClick = onEdit,
                modifier = Modifier.weight(1f),
                horizontalPadding = 14.dp,
                overflow = TextOverflow.Ellipsis,
            )
            ExpandableActionPill(
                label = "Delete",
                glyph = HomeGlyph.Delete,
                containerColor = DashboardDanger.copy(alpha = 0.12f),
                borderColor = DashboardDanger.copy(alpha = 0.28f),
                contentColor = DashboardDanger,
                onClick = onDelete,
                modifier = Modifier.weight(1f),
                horizontalPadding = 14.dp,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun buildGlobalBudgetRows(
    ledger: Ledger,
    currentMonth: YearMonth,
    currentPeriodStart: LocalDate,
    currentPeriodEnd: LocalDate,
    currentMonthProgressById: Map<Long, BudgetProgress>,
    zone: ZoneId,
    endedProgress: Map<Long, BudgetProgress>? = null,
): List<GlobalBudgetRowModel> {
    val categoryOrder = ledger.categoryOptions(TransactionType.Expense)
        .withIndex()
        .associate { (index, name) -> name.lowercase(Locale.ROOT) to index }
    val sortedBudgets = ledger.budgets.sortedWith(
        compareBy<Budget> { categoryOrder[it.category.lowercase(Locale.ROOT)] ?: Int.MAX_VALUE }
            .thenBy { it.category.lowercase(Locale.ROOT) },
    )
    return sortedBudgets.map { budget ->
        val status = when {
            budget.overlapsPeriod(currentPeriodStart, currentPeriodEnd) -> BudgetLifecycleStatus.Active
            budget.startDate.isAfter(currentPeriodEnd) -> BudgetLifecycleStatus.Upcoming
            else -> BudgetLifecycleStatus.Ended
        }
        val (progress, caption) = when (status) {
            BudgetLifecycleStatus.Active -> {
                val activeProgress = currentMonthProgressById[budget.id]
                val label = if (budget.repeatsMonthly) "This month:" else null
                activeProgress to label
            }
            BudgetLifecycleStatus.Upcoming -> null to null
            BudgetLifecycleStatus.Ended -> {
                if (endedProgress != null) {
                    endedProgress[budget.id] to if (budget.repeatsMonthly) "Last period:" else "Used:"
                } else if (!budget.repeatsMonthly) {
                    val spent = ledger.transactions.asSequence()
                        .filter { it.type == TransactionType.Expense }
                        .filter { tx ->
                            val localDate = tx.date.atZone(zone).toLocalDate()
                            tx.category.ifBlank { Ledger.FallbackCategory }
                                .equals(budget.category, ignoreCase = true) &&
                                !localDate.isBefore(budget.startDate) &&
                                (budget.endDate == null || !localDate.isAfter(budget.endDate))
                        }
                        .sumOf { it.amount }
                    val remaining = budget.amount - spent
                    val overAmount = (spent - budget.amount).coerceAtLeast(0L)
                    val rawRatio = if (budget.amount > 0L) spent.toDouble() / budget.amount.toDouble() else 0.0
                    val rawPercent = kotlin.math.round(rawRatio * 100.0).toInt().coerceAtLeast(0)
                    BudgetProgress(
                        budget = budget,
                        spent = spent,
                        remaining = remaining,
                        overAmount = overAmount,
                        progressFraction = rawRatio.toFloat().coerceIn(0f, 1f),
                        percentCapped = rawPercent.coerceIn(0, 100),
                        actualPercent = rawPercent,
                        isOverBudget = spent > budget.amount,
                    ) to "Used:"
                } else {
                    val lastMonth = budget.endDate?.let(ledger::reportingMonth) ?: currentMonth.minusMonths(1)
                    val lastProgress = ledger.budgetProgressForMonth(lastMonth, zone)
                        .firstOrNull { it.budget.id == budget.id }
                    lastProgress to "Last period:"
                }
            }
        }
        GlobalBudgetRowModel(
            budget = budget,
            status = status,
            progress = progress,
            progressCaption = caption,
        )
    }
}

private fun budgetCompactDates(
    budget: Budget,
    shortFormat: DateTimeFormatter,
    fullFormat: DateTimeFormatter,
): String {
    val end = budget.endDate
    return when {
        end == null -> "From ${budget.startDate.format(fullFormat)}"
        budget.startDate.year == end.year -> "${budget.startDate.format(shortFormat)} – ${end.format(shortFormat)}"
        else -> "${budget.startDate.format(fullFormat)} – ${end.format(fullFormat)}"
    }
}

@Composable
internal fun BudgetCategoryIcon(category: String, ledger: Ledger) {
    val color = Color(resolveCategoryColorArgb(category, ledger.categoryColorArgb(category, TransactionType.Expense)))
    val glyph = transactionCategoryGlyph(category, ledger.categoryIconKey(category, TransactionType.Expense))
    Box(
        Modifier.size(38.dp).background(DashboardInk.copy(alpha = 0.055f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        HomeIcon(glyph, color, Modifier.size(19.dp))
    }
}

internal fun availableBudgetCategories(ledger: Ledger, existing: Budget? = null): List<String> {
    val available = ledger.categoryOptions(TransactionType.Expense).filter { category ->
        ledger.budgets.none { it.id != existing?.id && it.category.equals(category, ignoreCase = true) }
    }
    return if (existing != null && available.none { it.equals(existing.category, ignoreCase = true) }) {
        listOf(existing.category) + available
    } else {
        available
    }
}

internal fun budgetScheduleSummary(budget: Budget, format: DateTimeFormatter): String {
    val start = budget.startDate.format(format)
    val end = budget.endDate?.format(format)
    return when {
        budget.repeatsMonthly && end == null -> "Repeats monthly · From $start"
        budget.repeatsMonthly && end != null -> "Repeats monthly · $start – $end"
        end == null -> "From $start"
        else -> "$start – $end"
    }
}

@Preview(name = "Budgets empty light", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun BudgetsEmptyPreviewLight() {
    val ledger = Ledger("INR", emptyList(), emptyList(), currencySymbol = "₹")
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(containerColor = DashboardCanvas) { padding ->
            BudgetsScreen(
                ledger = ledger,
                month = YearMonth.of(2026, 12),
                zone = ZoneId.systemDefault(),
                saving = false,
                error = null,
                onBack = {},
                onSaveBudget = {},
                onDeleteBudget = {},
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Preview(name = "Budgets populated light", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun BudgetsPopulatedPreviewLight() {
    val monthStart = LocalDate.of(2026, 12, 1)
    val date = monthStart.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant()
    val ledger = Ledger(
        currencyCode = "INR",
        wallets = listOf(Wallet(1, "Everyday", WalletType.Bank, 500_000)),
        transactions = listOf(
            Transaction(1, "Groceries", 28_500, TransactionType.Expense, "Food & drink", date, 1),
            Transaction(2, "Electricity", 52_000, TransactionType.Expense, "Bills", date, 1),
            Transaction(3, "Sneakers", 12_000, TransactionType.Expense, "Shopping", date, 1),
        ),
        currencySymbol = "₹",
        budgets = listOf(
            Budget(1, "Food & drink", 45_000, monthStart.minusMonths(1), repeatsMonthly = true),
            Budget(2, "Bills", 40_000, monthStart.minusMonths(2), repeatsMonthly = true),
            Budget(3, "Shopping", 25_000, monthStart, monthStart.withDayOfMonth(31), repeatsMonthly = false),
        ),
    )
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(containerColor = DashboardCanvas) { padding ->
            BudgetsScreen(
                ledger = ledger,
                month = YearMonth.of(2026, 12),
                zone = ZoneId.systemDefault(),
                saving = false,
                error = null,
                onBack = {},
                onSaveBudget = {},
                onDeleteBudget = {},
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Preview(name = "Budgets populated dark", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun BudgetsPopulatedPreviewDark() {
    val monthStart = LocalDate.of(2026, 12, 1)
    val date = Instant.parse("2026-12-02T10:00:00Z")
    val ledger = Ledger(
        currencyCode = "USD",
        wallets = listOf(Wallet(1, "Bank", WalletType.Bank, 500_000)),
        transactions = listOf(
            Transaction(1, "Groceries", 28_500, TransactionType.Expense, "Food & drink", date, 1),
        ),
        currencySymbol = "$",
        budgets = listOf(
            Budget(1, "Food & drink", 45_000, monthStart, repeatsMonthly = true),
        ),
    )
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Scaffold(containerColor = DashboardCanvas) { padding ->
                BudgetsScreen(
                    ledger = ledger,
                    month = YearMonth.of(2026, 12),
                    zone = ZoneId.systemDefault(),
                    saving = false,
                    error = null,
                    onBack = {},
                    onSaveBudget = {},
                    onDeleteBudget = {},
                    modifier = Modifier.fillMaxSize().padding(padding),
                )
            }
        }
    }
}
