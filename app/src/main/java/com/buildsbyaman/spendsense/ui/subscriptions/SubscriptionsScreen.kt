package com.buildsbyaman.spendsense.ui.subscriptions

import com.buildsbyaman.spendsense.ui.components.AppBackHandler as BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Subscription
import com.buildsbyaman.spendsense.finance.SubscriptionCycle
import com.buildsbyaman.spendsense.finance.SubscriptionMonthEntry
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
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardOrange
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale


private data class GlobalSubscriptionRowModel(
    val subscription: Subscription,
    val status: SubscriptionLifecycleStatus,
    val nextBillingDate: LocalDate?,
)


@Composable
internal fun SubscriptionsScreen(
    ledger: Ledger,
    month: YearMonth,
    zone: ZoneId,
    saving: Boolean,
    error: String?,
    onBack: () -> Unit,
    onSaveSubscription: (Subscription) -> Unit,
    onDeleteSubscription: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = rememberSubscriptionsSectionState(month)
    val today = remember(zone, month) { LocalDate.now(zone) }

    BackHandler(enabled = state.hasBackAction) {
        state.handleBack(saving)
    }

    Box(
        modifier = modifier.fillMaxSize().background(DashboardCanvas),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            LedgerEditorHeader(
                title = "Subscriptions",
                onBack = onBack,
                enabled = !saving,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (ledger.subscriptions.isNotEmpty()) {
                            FilterHeaderButton(
                                activeCount = state.activeFilterCount,
                                enabled = !saving,
                                onClick = { state.filterDialogOpen = true },
                            )
                        }
                        TransactionIconButton(
                            glyph = HomeGlyph.Add,
                            label = "Add subscription",
                            onClick = { state.openAddDialog(ledger, month, today) },
                            enabled = !saving,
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
                subscriptionsSectionItems(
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

    SubscriptionsSectionOverlays(
        state = state,
        ledger = ledger,
        saving = saving,
        onSaveSubscription = onSaveSubscription,
        onDeleteSubscription = onDeleteSubscription,
    )
}

internal fun LazyListScope.subscriptionsSectionItems(
    state: SubscriptionsSectionState,
    ledger: Ledger,
    currentMonth: YearMonth,
    zone: ZoneId,
    saving: Boolean,
    error: String?,
    showInlineActions: Boolean,
) {
    val today = LocalDate.now(zone)
    val selectedMonth = state.selectedMonth
    val (periodStart, _) = ledger.reportingMonthRange(selectedMonth)
    val walletNames = ledger.wallets.associateBy({ it.id }) { it.name }

    val monthSchedule = if (state.scope == SubscriptionViewScope.Monthly) {
        ledger.subscriptionScheduleForMonth(selectedMonth)
    } else emptyList()
    val filteredMonthSchedule = monthSchedule.filter { entry ->
        val matchesCycle = state.cycleFilter == null || entry.subscription.cycle == state.cycleFilter
        val hasUpcoming = entry.billingDates.any { !it.isBefore(today) }
        val matchesPeriod = when (state.periodFilter) {
            SubscriptionPeriodFilter.All -> true
            SubscriptionPeriodFilter.Upcoming -> hasUpcoming
            SubscriptionPeriodFilter.Billed -> !hasUpcoming
        }
        matchesCycle && matchesPeriod
    }

    val globalRows = if (state.scope == SubscriptionViewScope.Global) {
        buildGlobalSubscriptionRows(ledger.subscriptions, today)
    } else emptyList()
    val filteredGlobalRows = globalRows.filter { row ->
        val matchesCycle = state.cycleFilter == null || row.subscription.cycle == state.cycleFilter
        val matchesLifecycle = state.lifecycleFilter == null || row.status == state.lifecycleFilter
        matchesCycle && matchesLifecycle
    }

    val activeFilterCount = state.activeFilterCount
    val dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    val shortDateFormat = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())

    if (error != null) {
        item(key = "subscriptions-error-banner", contentType = "error") {
            Text(
                error,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                style = dashboardType(13, medium = true, color = DashboardDanger),
            )
        }
    }

    if (ledger.subscriptions.isEmpty()) {
        item(key = "subscriptions-empty", contentType = "empty") {
            EmptySubscriptionsState(
                enabled = !saving,
                onAdd = { state.openAddDialog(ledger, currentMonth, today) },
                modifier = Modifier
                    .fillParentMaxWidth()
                    .then(if (showInlineActions) Modifier.fillParentMaxHeight() else Modifier)
                    .tabParallax(order = 0, distance = 24.dp),
            )
        }
        return
    }

    val activeFilters: @Composable (Modifier) -> Unit = { filterModifier ->
        SubscriptionActiveFilterStrip(
            scope = state.scope,
            cycleFilter = state.cycleFilter,
            periodFilter = state.periodFilter,
            lifecycleFilter = state.lifecycleFilter,
            onClearCycle = { state.cycleFilter = null },
            onClearPeriod = { state.periodFilter = SubscriptionPeriodFilter.All },
            onClearLifecycle = { state.lifecycleFilter = null },
            onResetAll = state::clearFilters,
            modifier = filterModifier,
        )
    }

    if (!showInlineActions) {
        item(key = "subscriptions-active-filters", contentType = "filters") {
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

    item(key = "subscriptions-period-summary", contentType = "period-summary") {
        val monthTitleFormat = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (state.scope == SubscriptionViewScope.Monthly) {
                MonthHeadingRow(
                    selectedMonth = selectedMonth,
                    monthTitleFormat = monthTitleFormat,
                    animationLabel = "SubscriptionMonthTitle",
                    onPrevious = { state.selectMonth(selectedMonth.minusMonths(1)) },
                    onNext = { state.selectMonth(selectedMonth.plusMonths(1)) },
                    modifier = Modifier.tabParallax(order = 0, distance = 24.dp),
                )
            } else {
                val activeRows = filteredGlobalRows.filter { it.status == SubscriptionLifecycleStatus.Active }
                val pausedCount = filteredGlobalRows.count { it.status == SubscriptionLifecycleStatus.Paused }
                Column(
                    modifier = Modifier.tabParallax(order = 0, distance = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        "All subscriptions",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(18, medium = true),
                    )
                    val countSubtitle = buildString {
                        append("${filteredGlobalRows.size} ")
                        append(if (filteredGlobalRows.size == 1) "subscription" else "subscriptions")
                        if (activeRows.isNotEmpty()) append(" · ${activeRows.size} active")
                        if (pausedCount > 0) append(" · $pausedCount paused")
                    }
                    Text(countSubtitle, style = dashboardType(12, color = DashboardMuted))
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
                            options = SubscriptionViewScope.entries,
                            selected = state.scope,
                            optionLabel = { it.label },
                            optionGlyph = { it.glyph },
                            onSelect = { next ->
                                if (state.scope != next) {
                                    state.scope = next
                                    state.expandedSubscriptionId = null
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
                        InlineAddPill(
                            contentDescription = "Add subscription",
                            enabled = !saving,
                            compact = compact,
                            onClick = { state.openAddDialog(ledger, currentMonth, today) },
                        )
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

            if (state.scope == SubscriptionViewScope.Monthly) {
                if (filteredMonthSchedule.isNotEmpty()) {
                    val totalDue = filteredMonthSchedule.sumOf { it.totalAmount }
                    val upcomingDue = filteredMonthSchedule.sumOf { entry ->
                        val upcomingCount = entry.billingDates.count { !it.isBefore(today) }
                        entry.subscription.amount * upcomingCount.toLong()
                    }
                    Column(
                        modifier = Modifier.tabParallax(order = 2, distance = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            ledger.formatAmount(totalDue),
                            style = dashboardType(34, medium = true),
                        )
                        val countText = "${filteredMonthSchedule.size} ${if (filteredMonthSchedule.size == 1) "subscription" else "subscriptions"}"
                        val summaryTail = when {
                            selectedMonth == currentMonth && upcomingDue > 0L ->
                                "${ledger.formatAmount(upcomingDue)} upcoming"
                            selectedMonth == currentMonth -> "all billed"
                            selectedMonth.isBefore(currentMonth) -> "billed"
                            else -> "scheduled"
                        }
                        Text(
                            "$countText · $summaryTail",
                            style = dashboardType(13, color = DashboardMuted),
                        )
                    }
                }
            } else if (filteredGlobalRows.isNotEmpty()) {
                val activeRows = filteredGlobalRows.filter { it.status == SubscriptionLifecycleStatus.Active }
                val monthlyEquivalentTotal = activeRows.sumOf { it.subscription.monthlyEquivalentAmount() }
                Column(
                    modifier = Modifier.tabParallax(order = 2, distance = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        ledger.formatAmount(monthlyEquivalentTotal),
                        style = dashboardType(34, medium = true),
                    )
                    Text(
                        if (activeRows.isNotEmpty()) "Estimated monthly spend" else "No active subscriptions",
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

    if (state.scope == SubscriptionViewScope.Monthly) {

        if (monthSchedule.isEmpty()) {
            item(key = "subscriptions-no-in-period", contentType = "empty") {
                val monthTitleFormat = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
                EmptyFilteredState(
                    glyph = HomeGlyph.Subscriptions,
                    modifier = Modifier.tabParallax(order = 3, distance = 16.dp),
                    title = "No subscriptions for ${selectedMonth.format(monthTitleFormat)}",
                    message = if (selectedMonth.isBefore(currentMonth)) {
                        "No active subscriptions billed in this period."
                    } else {
                        "No subscriptions are scheduled in this period."
                    },
                    primaryLabel = if (selectedMonth != currentMonth) "Back to current month" else "View all subscriptions",
                    onPrimary = {
                        if (selectedMonth != currentMonth) {
                            state.selectMonth(currentMonth)
                        } else {
                            state.scope = SubscriptionViewScope.Global
                        }
                    },
                )
            }
        } else if (filteredMonthSchedule.isEmpty()) {
            item(key = "subscriptions-no-matching-month", contentType = "empty") {
                val monthTitleFormat = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
                EmptyFilteredState(
                    glyph = HomeGlyph.Subscriptions,
                    modifier = Modifier.tabParallax(order = 3, distance = 16.dp),
                    title = "No matching subscriptions",
                    message = "Try clearing your filters to see all subscriptions in ${selectedMonth.format(monthTitleFormat)}.",
                    primaryLabel = "Clear filters",
                    onPrimary = state::clearFilters,
                )
            }
        } else {
            itemsIndexed(
                items = filteredMonthSchedule,
                key = { _, entry -> "sub-month-$selectedMonth-${entry.subscription.id}" },
                contentType = { _, _ -> "sub-month-row" },
            ) { index, entry ->
                val expanded = state.expandedSubscriptionId == entry.subscription.id
                val (statusText, isDueToday) = monthSubscriptionStatus(
                    entry = entry,
                    today = today,
                    shortDateFormat = shortDateFormat,
                )
                val statusColor = if (isDueToday) DashboardOrange else DashboardMuted
                val walletName = entry.subscription.walletId?.let(walletNames::get)
                    ?: "Payment wallet required"
                val subtitleParts = buildList {
                    add(entry.subscription.category)
                    if (entry.billingDates.size > 1) {
                        add("${entry.billingDates.size}× · ${ledger.formatAmount(entry.subscription.amount)}")
                    }
                    add(walletName)
                }
                SubscriptionItemRow(
                    ledger = ledger,
                    subscription = entry.subscription,
                    amountText = ledger.formatAmount(entry.totalAmount),
                    amountDetailText = statusText,
                    amountDetailColor = statusColor,
                    subtitle = subtitleParts.joinToString(" · "),
                    cycleBadge = entry.subscription.cycle.label.takeIf {
                        entry.subscription.cycle != SubscriptionCycle.Monthly
                    },
                    statusTag = null,
                    expanded = expanded,
                    showDivider = index < filteredMonthSchedule.lastIndex,
                    modifier = Modifier.animateItem(placementSpec = null)
                        .tabParallax(order = 3 + index.coerceAtMost(1), distance = 16.dp),
                    onClick = {
                        state.expandedSubscriptionId = if (expanded) null else entry.subscription.id
                    },
                    onEdit = {
                        state.expandedSubscriptionId = null
                        state.editorTarget = SubscriptionEditorTarget(
                            existing = entry.subscription,
                            defaultStartDate = periodStart,
                        )
                    },
                    onDelete = {
                        state.expandedSubscriptionId = null
                        state.pendingDelete = entry.subscription
                    },
                )
            }
        }
    } else {
        if (filteredGlobalRows.isEmpty()) {
            item(key = "subscriptions-no-matching-global", contentType = "empty") {
                EmptyFilteredState(
                    glyph = HomeGlyph.Subscriptions,
                    modifier = Modifier.tabParallax(order = 3, distance = 16.dp),
                    title = "No matching subscriptions",
                    message = "Try clearing your filters to see all configured subscriptions.",
                    primaryLabel = "Clear filters",
                    onPrimary = state::clearFilters,
                )
            }
        } else {
            itemsIndexed(
                items = filteredGlobalRows,
                key = { _, row -> "sub-global-${row.subscription.id}" },
                contentType = { _, _ -> "sub-global-row" },
            ) { index, row ->
                val expanded = state.expandedSubscriptionId == row.subscription.id
                val walletName = row.subscription.walletId?.let(walletNames::get)
                    ?: "Payment wallet required"
                val scheduleInfo = when (row.status) {
                    SubscriptionLifecycleStatus.Active -> {
                        val nextDate = row.nextBillingDate
                        when {
                            nextDate == null -> null
                            nextDate == today -> "Due today"
                            nextDate.year == today.year -> "Next ${nextDate.format(shortDateFormat)}"
                            else -> "Next ${nextDate.format(dateFormat)}"
                        }
                    }
                    SubscriptionLifecycleStatus.Paused -> "Paused"
                    SubscriptionLifecycleStatus.Ended -> row.subscription.endDate?.let {
                        "Ended ${it.format(dateFormat)}"
                    } ?: "Ended"
                }
                val subtitleParts = listOfNotNull(
                    row.subscription.category,
                    walletName,
                    scheduleInfo,
                )
                val detailColor = if (row.nextBillingDate == today && row.status == SubscriptionLifecycleStatus.Active) {
                    DashboardOrange
                } else {
                    DashboardMuted
                }
                SubscriptionItemRow(
                    ledger = ledger,
                    subscription = row.subscription,
                    amountText = ledger.formatAmount(row.subscription.amount),
                    amountDetailText = row.subscription.cycle.shortUnit.removePrefix("/"),
                    amountDetailColor = detailColor,
                    subtitle = subtitleParts.joinToString(" · "),
                    cycleBadge = row.subscription.cycle.label,
                    statusTag = row.status.takeIf { it != SubscriptionLifecycleStatus.Active }?.label,
                    expanded = expanded,
                    showDivider = index < filteredGlobalRows.lastIndex,
                    modifier = Modifier.animateItem(placementSpec = null)
                        .tabParallax(order = 3 + index.coerceAtMost(1), distance = 16.dp),
                    onClick = {
                        state.expandedSubscriptionId = if (expanded) null else row.subscription.id
                    },
                    onEdit = {
                        state.expandedSubscriptionId = null
                        state.editorTarget = SubscriptionEditorTarget(
                            existing = row.subscription,
                            defaultStartDate = today,
                        )
                    },
                    onDelete = {
                        state.expandedSubscriptionId = null
                        state.pendingDelete = row.subscription
                    },
                )
            }
        }
    }

    item(key = "subscriptions-footer-actions", contentType = "footer") {
        Column(
            Modifier
                .fillMaxWidth()
                .tabParallax(order = 4, distance = 12.dp)
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TextButton(
                enabled = !saving,
                onClick = { state.openAddDialog(ledger, currentMonth, today) },
            ) {
                Box(
                    Modifier.size(22.dp).background(DashboardSurface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    HomeIcon(HomeGlyph.Add, DashboardInk, Modifier.size(13.dp))
                }
                Text(
                    "Add subscription",
                    modifier = Modifier.padding(start = 8.dp),
                    style = dashboardType(13, medium = true),
                )
            }
        }
    }
}

@Composable
internal fun SubscriptionsSectionOverlays(
    state: SubscriptionsSectionState,
    ledger: Ledger,
    saving: Boolean,
    onSaveSubscription: (Subscription) -> Unit,
    onDeleteSubscription: (Long) -> Unit,
) {
    SpendSenseDialogHost(
        visible = state.filterDialogOpen,
        onDismissRequest = { state.filterDialogOpen = false },
    ) {
        SubscriptionFilterDialog(
            scope = state.scope,
            initialCycle = state.cycleFilter,
            initialPeriod = state.periodFilter,
            initialLifecycle = state.lifecycleFilter,
            onDismiss = { state.filterDialogOpen = false },
            onApply = { nextCycle, nextPeriod, nextLifecycle ->
                state.cycleFilter = nextCycle
                state.periodFilter = nextPeriod
                state.lifecycleFilter = nextLifecycle
                state.expandedSubscriptionId = null
                state.filterDialogOpen = false
            },
        )
    }

    SpendSenseDialogHost(
        targetState = state.editorTarget,
        onDismissRequest = { if (!saving) state.editorTarget = null },
    ) { target ->
        SubscriptionEditorDialog(
            ledger = ledger,
            existing = target.existing,
            saving = saving,
            onDismiss = { if (!saving) state.editorTarget = null },
            onSave = { subscription ->
                state.editorTarget = null
                onSaveSubscription(subscription)
            },
            defaultStartDate = target.defaultStartDate,
        )
    }

    SpendSenseDialogHost(
        targetState = state.pendingDelete,
        onDismissRequest = { if (!saving) state.pendingDelete = null },
    ) { target ->
        DeleteSubscriptionDialog(
            subscription = target,
            ledger = ledger,
            saving = saving,
            onDismiss = { if (!saving) state.pendingDelete = null },
            onConfirm = {
                state.pendingDelete = null
                onDeleteSubscription(target.id)
            },
        )
    }
}

@Composable
private fun SubscriptionActiveFilterStrip(
    scope: SubscriptionViewScope,
    cycleFilter: SubscriptionCycle?,
    periodFilter: SubscriptionPeriodFilter,
    lifecycleFilter: SubscriptionLifecycleStatus?,
    onClearCycle: () -> Unit,
    onClearPeriod: () -> Unit,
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
        if (cycleFilter != null) {
            DismissibleFilterChip(cycleFilter.label, onClearCycle)
        }
        if (scope == SubscriptionViewScope.Monthly && periodFilter != SubscriptionPeriodFilter.All) {
            DismissibleFilterChip(periodFilter.label, onClearPeriod)
        }
        if (scope == SubscriptionViewScope.Global && lifecycleFilter != null) {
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
private fun SubscriptionFilterDialog(
    scope: SubscriptionViewScope,
    initialCycle: SubscriptionCycle?,
    initialPeriod: SubscriptionPeriodFilter,
    initialLifecycle: SubscriptionLifecycleStatus?,
    onDismiss: () -> Unit,
    onApply: (SubscriptionCycle?, SubscriptionPeriodFilter, SubscriptionLifecycleStatus?) -> Unit,
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss,
    ) {
        var cycle by remember(initialCycle) { mutableStateOf(initialCycle) }
        var period by remember(initialPeriod) { mutableStateOf(initialPeriod) }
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
                            "Filter subscriptions",
                            modifier = Modifier.semantics { heading() },
                            style = dashboardType(20, medium = true),
                        )
                        Text(
                            if (scope == SubscriptionViewScope.Monthly) "Monthly view" else "All subscriptions view",
                            style = dashboardType(13, color = DashboardMuted),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Billing cycle", style = dashboardType(13, medium = true))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SubscriptionFilterOptionPill(
                            label = "All",
                            selected = cycle == null,
                            onClick = { cycle = null },
                        )
                        SubscriptionCycle.entries.forEach { option ->
                            SubscriptionFilterOptionPill(
                                label = option.label,
                                selected = cycle == option,
                                onClick = { cycle = option },
                            )
                        }
                    }
                }

                if (scope == SubscriptionViewScope.Monthly) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Schedule status", style = dashboardType(13, medium = true))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SubscriptionPeriodFilter.entries.forEach { option ->
                                SubscriptionFilterOptionPill(
                                    label = option.label,
                                    selected = period == option,
                                    onClick = { period = option },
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
                            SubscriptionFilterOptionPill(
                                label = "All",
                                selected = lifecycle == null,
                                onClick = { lifecycle = null },
                            )
                            SubscriptionLifecycleStatus.entries.forEach { option ->
                                SubscriptionFilterOptionPill(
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
                                onApply(null, SubscriptionPeriodFilter.All, null)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Reset", style = dashboardType(14, medium = true))
                    }
                    Button(
                        onClick = { onApply(cycle, period, lifecycle) },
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
private fun SubscriptionFilterOptionPill(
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
private fun EmptySubscriptionsState(
    enabled: Boolean,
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
            HomeIcon(HomeGlyph.Subscriptions, DashboardInk, Modifier.size(24.dp))
        }
        Text(
            "No subscriptions yet",
            modifier = Modifier.padding(top = 4.dp).semantics { heading() },
            textAlign = TextAlign.Center,
            style = dashboardType(18, medium = true),
        )
        Text(
            "Track recurring memberships and bills with their billing cycle and renewal dates.",
            modifier = Modifier.widthIn(max = 272.dp),
            textAlign = TextAlign.Center,
            style = dashboardType(13, color = DashboardMuted),
        )
        TextButton(
            onClick = onAdd,
            enabled = enabled,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Box(
                Modifier.size(22.dp).background(DashboardSurface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                HomeIcon(HomeGlyph.Add, DashboardInk, Modifier.size(13.dp))
            }
            Text(
                "Add subscription",
                modifier = Modifier.padding(start = 8.dp),
                style = dashboardType(13, medium = true),
            )
        }
    }
}

@Composable
private fun SubscriptionItemRow(
    ledger: Ledger,
    subscription: Subscription,
    amountText: String,
    amountDetailText: String,
    amountDetailColor: Color,
    subtitle: String,
    cycleBadge: String?,
    statusTag: String?,
    expanded: Boolean,
    showDivider: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val color = Color(
        resolveCategoryColorArgb(
            subscription.category,
            ledger.categoryColorArgb(subscription.category, TransactionType.Expense),
        ),
    )
    val glyph = transactionCategoryGlyph(
        subscription.category,
        ledger.categoryIconKey(subscription.category, TransactionType.Expense),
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

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                subscription.name,
                                modifier = Modifier.weight(1f, fill = false),
                                style = dashboardType(15, medium = true),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (cycleBadge != null) {
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(DashboardInk.copy(alpha = 0.06f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        cycleBadge,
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

                        Text(
                            amountText,
                            style = dashboardType(15, medium = true),
                            maxLines = 1,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            subtitle,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(end = 12.dp),
                            style = dashboardType(12, color = DashboardMuted),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            amountDetailText,
                            style = dashboardType(
                                12,
                                medium = amountDetailColor == DashboardOrange,
                                color = amountDetailColor,
                            ),
                            maxLines = 1,
                        )
                    }
                }

                val chevronRotation by animateFloatAsState(
                    targetValue = if (expanded) 180f else 0f,
                    animationSpec = if (rememberReducedMotion()) {
                        snap()
                    } else {
                        spring(dampingRatio = 0.88f, stiffness = 440f)
                    },
                    label = "SubscriptionRowChevron",
                )
                HomeIcon(
                    glyph = HomeGlyph.ChevronDown,
                    color = DashboardMuted,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = chevronRotation },
                )
            }

            SubscriptionInlineActions(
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
private fun SubscriptionInlineActions(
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

private fun monthSubscriptionStatus(
    entry: SubscriptionMonthEntry,
    today: LocalDate,
    shortDateFormat: DateTimeFormatter,
): Pair<String, Boolean> {
    val nextUpcoming = entry.billingDates.firstOrNull { !it.isBefore(today) }
    return when {
        nextUpcoming == today -> "Due today" to true
        nextUpcoming != null -> "Due ${nextUpcoming.format(shortDateFormat)}" to false
        else -> {
            val lastDate = entry.billingDates.last()
            "Billed ${lastDate.format(shortDateFormat)}" to false
        }
    }
}

private fun buildGlobalSubscriptionRows(
    subscriptions: List<Subscription>,
    today: LocalDate,
): List<GlobalSubscriptionRowModel> {
    return subscriptions.map { subscription ->
        val status = when {
            !subscription.active -> SubscriptionLifecycleStatus.Paused
            subscription.endDate?.isBefore(today) == true -> SubscriptionLifecycleStatus.Ended
            else -> SubscriptionLifecycleStatus.Active
        }
        val nextDate = if (status == SubscriptionLifecycleStatus.Active) {
            subscription.nextBillingDate(today)
        } else {
            null
        }
        GlobalSubscriptionRowModel(
            subscription = subscription,
            status = status,
            nextBillingDate = nextDate,
        )
    }.sortedWith(
        compareBy<GlobalSubscriptionRowModel> { it.status.ordinal }
            .thenBy { it.nextBillingDate ?: LocalDate.MAX }
            .thenBy { it.subscription.name.lowercase(Locale.ROOT) },
    )
}

internal fun subscriptionScheduleSummary(subscription: Subscription, format: DateTimeFormatter): String {
    val start = subscription.startDate.format(format)
    val end = subscription.endDate?.format(format)
    val prefix = if (subscription.active) subscription.cycle.label else "${subscription.cycle.label} (Paused)"
    return when {
        end == null -> "$prefix · From $start"
        else -> "$prefix · $start – $end"
    }
}

@Preview(name = "Subscriptions empty light", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun SubscriptionsEmptyPreviewLight() {
    val ledger = Ledger("INR", emptyList(), emptyList(), currencySymbol = "₹")
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(containerColor = DashboardCanvas) { padding ->
            SubscriptionsScreen(
                ledger = ledger,
                month = YearMonth.of(2026, 12),
                zone = ZoneId.systemDefault(),
                saving = false,
                error = null,
                onBack = {},
                onSaveSubscription = {},
                onDeleteSubscription = {},
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Preview(name = "Subscriptions populated light", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun SubscriptionsPopulatedPreviewLight() {
    val monthStart = LocalDate.of(2026, 12, 1)
    val wallets = listOf(
        Wallet(1L, "Everyday Card", WalletType.Card, 0L),
        Wallet(2L, "Main Bank", WalletType.Bank, 500_000L),
    )
    val subscriptions = listOf(
        Subscription(
            id = 1L,
            name = "Streaming & cloud",
            amount = 64_900L,
            category = "Entertainment",
            cycle = SubscriptionCycle.Monthly,
            startDate = monthStart.minusMonths(3).withDayOfMonth(1),
            walletId = 1L,
        ),
        Subscription(
            id = 2L,
            name = "Fiber & mobile plan",
            amount = 99_900L,
            category = "Bills",
            cycle = SubscriptionCycle.Monthly,
            startDate = monthStart.minusMonths(2).withDayOfMonth(12),
            walletId = 2L,
        ),
        Subscription(
            id = 3L,
            name = "Gym membership",
            amount = 299_900L,
            category = "Health",
            cycle = SubscriptionCycle.Quarterly,
            startDate = monthStart.withDayOfMonth(18),
            walletId = 1L,
        ),
        Subscription(
            id = 4L,
            name = "Design suite",
            amount = 499_900L,
            category = "Others",
            cycle = SubscriptionCycle.Yearly,
            startDate = monthStart.withDayOfMonth(25),
            walletId = 1L,
        ),
    )
    val ledger = Ledger(
        currencyCode = "INR",
        wallets = wallets,
        transactions = emptyList(),
        currencySymbol = "₹",
        subscriptions = subscriptions,
    )
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(containerColor = DashboardCanvas) { padding ->
            SubscriptionsScreen(
                ledger = ledger,
                month = YearMonth.of(2026, 12),
                zone = ZoneId.systemDefault(),
                saving = false,
                error = null,
                onBack = {},
                onSaveSubscription = {},
                onDeleteSubscription = {},
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}
