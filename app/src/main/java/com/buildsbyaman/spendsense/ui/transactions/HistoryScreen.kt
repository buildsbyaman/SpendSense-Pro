package com.buildsbyaman.spendsense.ui.transactions

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import com.buildsbyaman.spendsense.ui.components.AppBackHandler as BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.buildsbyaman.spendsense.finance.EntryGroup
import com.buildsbyaman.spendsense.finance.EntryOrder
import com.buildsbyaman.spendsense.finance.EntryPage
import com.buildsbyaman.spendsense.finance.EntryQuery
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.LedgerStore
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.finance.entryCategories
import com.buildsbyaman.spendsense.finance.entryCount
import com.buildsbyaman.spendsense.finance.entryGroups
import com.buildsbyaman.spendsense.finance.entryPage
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import androidx.compose.ui.graphics.graphicsLayer
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.LedgerDatePickerDialog
import com.buildsbyaman.spendsense.ui.components.rememberPressScale
import com.buildsbyaman.spendsense.ui.components.LedgerReportIndicator
import com.buildsbyaman.spendsense.ui.components.LedgerReportState
import com.buildsbyaman.spendsense.ui.components.LoadingLine
import com.buildsbyaman.spendsense.ui.components.LoadingRowsSkeleton
import com.buildsbyaman.spendsense.ui.components.LoadingSummarySkeleton
import com.buildsbyaman.spendsense.ui.components.rememberLedgerReport
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialog
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.components.TransactionIconButton
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.components.resolveCategoryColorArgb
import com.buildsbyaman.spendsense.ui.components.transactionCategoryGlyph
import com.buildsbyaman.spendsense.ui.guide.GuideAnchor
import com.buildsbyaman.spendsense.ui.guide.guideAnchor
import com.buildsbyaman.spendsense.ui.home.AddTransactionButton
import com.buildsbyaman.spendsense.ui.home.EmptyDashboardCard
import com.buildsbyaman.spendsense.ui.home.FloatingNavOverlay
import com.buildsbyaman.spendsense.ui.home.HomeDestination
import com.buildsbyaman.spendsense.ui.home.LocalFloatingNavClearance
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardLavender
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardNegative
import com.buildsbyaman.spendsense.ui.theme.DashboardOnAccent
import com.buildsbyaman.spendsense.ui.theme.DashboardOrange
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay


@Composable
internal fun HistoryScreen(
    ledger: Ledger,
    modifier: Modifier = Modifier,
    categoryFilter: String? = null,
    categoryType: TransactionType? = null,
    categoryMonth: YearMonth? = null,
    categoryAllTime: Boolean = false,
    onBack: (() -> Unit)? = null,
    onAdd: () -> Unit,
    onTransaction: (Transaction) -> Unit,
    showAddInHeader: Boolean = true,
    onDeleteTransaction: (Transaction) -> Unit = {},
    queryStore: LedgerStore? = null,
    dataVersion: Long = 0L,
    firstPage: EntryPage? = null,
) {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val month = ledger.reportingMonth(today)
    val isCategoryFiltered = categoryFilter != null && categoryType != null

    val listState = rememberLazyListState()
    var filterState by rememberSaveable(stateSaver = HistoryFilterStateSaver) {
        mutableStateOf(HistoryFilterState())
    }
    var filterDialogOpen by remember { mutableStateOf(false) }
    var expandedTransactionId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<Transaction?>(null) }
    val walletNames = remember(ledger.wallets) { ledger.wallets.associateBy({ it.id }) { it.name } }

    BackHandler(enabled = expandedTransactionId != null && !filterDialogOpen && pendingDelete == null) {
        expandedTransactionId = null
    }
    BackHandler(enabled = filterDialogOpen) {
        filterDialogOpen = false
    }

    val baseTransactions = remember(
        ledger.transactions,
        categoryFilter,
        categoryType,
        categoryMonth,
        categoryAllTime,
        month,
        zone,
        queryStore,
    ) {
        if (queryStore != null) emptyList()
        else if (isCategoryFiltered) {
            val targetMonth = categoryMonth ?: month
            ledger.transactions.filter {
                it.category == categoryFilter &&
                    it.type == categoryType &&
                    (categoryAllTime || ledger.reportingMonth(it.date.atZone(zone).toLocalDate()) == targetMonth)
            }
        } else {
            ledger.transactions
        }
    }

    val query = remember(filterState, ledger, categoryFilter, categoryType, categoryAllTime, categoryMonth, month, today, zone) {
        if (categoryFilter != null && categoryType != null) {
            val range = ledger.reportingMonthRange(categoryMonth ?: month)
            EntryQuery(
                types = setOf(categoryType),
                categories = setOf(categoryFilter),
                fromMillis = range.first.atStartOfDay(zone).toInstant().toEpochMilli().takeUnless { categoryAllTime },
                untilMillis = range.second.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli().takeUnless { categoryAllTime },
            )
        } else historyEntryQuery(ledger, filterState, today, zone)
    }
    val page = if (queryStore != null) {
        val prefetched = firstPage.takeIf { !isCategoryFiltered && filterState.isDefault }
        rememberHistoryWindow(queryStore, query, dataVersion, listState, prefetched)
    } else null
    val summaryReport = rememberLedgerReport(queryStore != null, queryStore, query, dataVersion) {
        checkNotNull(queryStore).entryGroups(query)
    }
    val groups = (summaryReport as? LedgerReportState.Ready)?.value
    val localTransactions = remember(baseTransactions, ledger, filterState, isCategoryFiltered, today, zone, queryStore) {
        if (queryStore != null) return@remember emptyList()
        if (isCategoryFiltered) {
            baseTransactions.sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id })
        } else {
            applyHistoryFilters(baseTransactions, ledger, filterState, today, zone)
        }
    }

    val filteredTransactions = page?.entries ?: localTransactions
    val isAmountSorted = !isCategoryFiltered &&
        (filterState.sortOrder == HistorySortOrder.HighestAmount || filterState.sortOrder == HistorySortOrder.LowestAmount)

    val groupedByDay = remember(filteredTransactions, zone, isAmountSorted) {
        if (isAmountSorted) {
            emptyList()
        } else {
            filteredTransactions.groupBy { it.date.atZone(zone).toLocalDate() }.entries.toList()
        }
    }

    val hasWallets = ledger.wallets.isNotEmpty()
    val addLabel = if (hasWallets) "Add transaction" else "Add wallet"
    val historyLocale = LocalConfiguration.current.locales[0]
    val sameYearFormat = remember(historyLocale) { DateTimeFormatter.ofPattern("d MMM", historyLocale) }
    val otherYearFormat = remember(historyLocale) { DateTimeFormatter.ofPattern("d MMM yyyy", historyLocale) }

    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {

        val wide = maxWidth >= 840.dp
        val summary: @Composable () -> Unit = {
            val summaryModifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 8.dp)
            if (queryStore == null || groups != null) {
                HistorySummary(
                    ledger = ledger,
                    groups = groups,
                    transactions = filteredTransactions,
                    filter = if (isCategoryFiltered) null else filterState.type,
                    categoryLabel = categoryFilter,
                    categoryMonth = categoryMonth,
                    categoryAllTime = categoryAllTime,
                    modifier = summaryModifier,
                )
            } else {
                LedgerReportIndicator(summaryReport) {
                    LoadingSummarySkeleton("Loading history summary", summaryModifier)
                }
            }
        }
        Row(
            modifier = Modifier.widthIn(max = if (wide) 1120.dp else 560.dp).fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(if (wide) 24.dp else 0.dp),
        ) {
            if (wide) {
                Column(
                    modifier = Modifier.width(320.dp).fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 18.dp, top = 28.dp, bottom = LocalFloatingNavClearance.current),
                ) {
                    summary()
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Column(Modifier.padding(horizontal = 14.dp).padding(top = 12.dp)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                            .heightIn(min = 48.dp)
                            .guideAnchor(GuideAnchor.HistoryFilterAction, cornerRadiusDp = 20f, paddingDp = 6f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (onBack != null) {
                            TransactionIconButton(HomeGlyph.Back, "Back", onBack)
                        }
                        Text(
                            "History.",
                            modifier = Modifier.weight(1f).semantics { heading() },
                            style = dashboardType(26, medium = true),
                        )
                        if (!isCategoryFiltered) {
                            HistoryFilterHeaderButton(
                                activeCount = filterState.activeCount,
                                onClick = { filterDialogOpen = true },
                            )
                        } else if (showAddInHeader) {
                            IconButton(
                                onClick = onAdd,
                                modifier = Modifier.size(48.dp).semantics { contentDescription = addLabel },
                            ) {
                                Box(
                                    Modifier.size(40.dp).background(DashboardOrange, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    HomeIcon(HomeGlyph.Add, DashboardOnAccent, Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                    if (!wide) {
                        val availableHeight = this@BoxWithConstraints.maxHeight
                        val constrained = availableHeight < 480.dp || LocalDensity.current.fontScale >= 1.5f
                        val summaryModifier = if (constrained) {
                            Modifier.heightIn(max = availableHeight * 0.45f).verticalScroll(rememberScrollState())
                        } else {
                            Modifier
                        }
                        Box(Modifier.padding(top = 12.dp).then(summaryModifier)) {
                            summary()
                        }
                    }
                }
                val sectionSpacing = 12.dp
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth().matchAppRefreshRate(),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 12.dp,
                        bottom = 16.dp + LocalFloatingNavClearance.current,
                    ),
                ) {
                    item(key = "history-section-title", contentType = "section-title") {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            color = DashboardBorder,
                        )
                        AnimatedVisibility(
                            visible = !isCategoryFiltered && !filterState.isDefault,
                            enter = expandVertically(spring(dampingRatio = 0.92f, stiffness = 420f)) + fadeIn(),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
                        ) {
                            ActiveFilterStrip(
                                state = filterState,
                                ledger = ledger,
                                walletNames = walletNames,
                                onUpdate = { filterState = it },
                                onReset = { filterState = HistoryFilterState() },
                                modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 14.dp, bottom = 2.dp),
                            )
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = 10.dp,
                                    end = 10.dp,
                                    top = if (isCategoryFiltered || filterState.isDefault) 16.dp else 10.dp,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                categoryFilter ?: "Activity",
                                modifier = Modifier.weight(1f).semantics { heading() },
                                style = dashboardType(18, medium = true),
                            )
                            val count = if (queryStore == null) filteredTransactions.size.toLong() else groups?.sumOf(EntryGroup::count)
                            if (count != null) {
                                val quantity = if (count == 1L) "1 entry" else "$count entries"
                                Text(quantity, style = dashboardType(12, color = DashboardMuted))
                            }
                        }
                    }

                    if (page?.loadError == true) {
                        item(key = "history-retry", contentType = "status") {
                            TextButton(onClick = page.retry, modifier = Modifier.padding(top = sectionSpacing)) {
                                Text("Retry loading activity")
                            }
                        }
                    } else if (page != null && !page.initialized) {
                        item(key = "history-loading", contentType = "status") {
                            LoadingRowsSkeleton("Loading activity", Modifier.padding(start = 10.dp, end = 10.dp, top = sectionSpacing))
                        }
                    } else if (filteredTransactions.isEmpty()) {
                        item(key = "history-empty", contentType = "empty") {
                            val emptyTitle = when {
                                !hasWallets -> "No wallets yet"
                                (queryStore == null && baseTransactions.isEmpty()) || filterState.isDefault -> "No transactions yet"
                                !filterState.isDefault -> "No matching transactions"
                                else -> "No ${filterState.type.label.lowercase(LocalConfiguration.current.locales[0])} yet"
                            }
                            val emptyMessage = when {
                                !hasWallets -> "Add a wallet first to start recording transactions."
                                (queryStore == null && baseTransactions.isEmpty()) || filterState.isDefault -> "Your income, expenses, and transfers will appear here."
                                !filterState.isDefault -> "Try adjusting or clearing your filters to see more entries."
                                else -> "Try switching filters or add a new transaction."
                            }
                            Box(Modifier.padding(start = 10.dp, end = 10.dp, top = sectionSpacing)) {
                                EmptyDashboardCard(emptyTitle, emptyMessage, HomeGlyph.History)
                            }
                        }
                    }

                    if (page?.loadingDirection == -1) {
                        item(key = "history-loading-earlier", contentType = "status") {
                            LoadingRowsSkeleton("Loading more activity", Modifier.padding(start = 10.dp, end = 10.dp, top = sectionSpacing), rows = 1)
                        }
                    }

                    if (isAmountSorted) {
                        itemsIndexed(
                            items = filteredTransactions,
                            key = { _, tx -> tx.id },
                            contentType = { _, _ -> "tx-row" },
                        ) { index, transaction ->
                            val entryDate = formatHistoryDate(
                                date = transaction.date.atZone(zone).toLocalDate(),
                                today = today,
                                sameYearFormat = sameYearFormat,
                                otherYearFormat = otherYearFormat,
                            )
                            val expanded = expandedTransactionId == transaction.id
                            HistoryTransactionRow(
                                transaction = transaction,
                                ledger = ledger,
                                walletNames = walletNames,
                                showDivider = index > 0,
                                expanded = expanded,
                                dateBadge = entryDate,
                                modifier = Modifier.animateItem(placementSpec = null)
                                    .padding(top = if (index == 0) sectionSpacing else 0.dp),
                                onClick = {
                                    expandedTransactionId = if (expanded) null else transaction.id
                                },
                                onEdit = {
                                    expandedTransactionId = null
                                    onTransaction(transaction)
                                },
                                onDelete = {
                                    expandedTransactionId = null
                                    pendingDelete = transaction
                                },
                            )
                        }
                    } else {
                        groupedByDay.forEach { (date, dayEntries) ->
                            item(key = "header-$date", contentType = "day-header") {
                                Text(
                                    formatHistoryDate(date, today, sameYearFormat, otherYearFormat),
                                    modifier = Modifier
                                        .padding(start = 10.dp, end = 10.dp, top = sectionSpacing + 4.dp)
                                        .semantics { heading() },
                                    style = dashboardType(12, medium = true, color = DashboardMuted),
                                )
                            }
                            itemsIndexed(
                                items = dayEntries,
                                key = { _, tx -> tx.id },
                                contentType = { _, _ -> "tx-row" },
                            ) { index, transaction ->
                                val expanded = expandedTransactionId == transaction.id
                                HistoryTransactionRow(
                                    transaction = transaction,
                                    ledger = ledger,
                                    walletNames = walletNames,
                                    showDivider = index > 0,
                                    expanded = expanded,
                                    modifier = Modifier.animateItem(placementSpec = null)
                                        .padding(top = if (index == 0) sectionSpacing else 0.dp),
                                    onClick = {
                                        expandedTransactionId = if (expanded) null else transaction.id
                                    },
                                    onEdit = {
                                        expandedTransactionId = null
                                        onTransaction(transaction)
                                    },
                                    onDelete = {
                                        expandedTransactionId = null
                                        pendingDelete = transaction
                                    },
                                )
                            }
                        }
                    }

                    if (page?.loadingDirection == 1) {
                        item(key = "history-loading-later", contentType = "status") {
                            LoadingRowsSkeleton("Loading more activity", Modifier.padding(start = 10.dp, end = 10.dp, top = sectionSpacing), rows = 1)
                        }
                    }

                    item(key = "history-footer", contentType = "footer") {
                        Box(
                            Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = sectionSpacing + 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            TextButton(onClick = onAdd) {
                                HomeIcon(HomeGlyph.Add, DashboardOrange, Modifier.size(16.dp))
                                Text(
                                    addLabel,
                                    modifier = Modifier.padding(start = 8.dp),
                                    style = dashboardType(14, medium = true),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    SpendSenseDialogHost(
        visible = filterDialogOpen,
        onDismissRequest = { filterDialogOpen = false },
    ) {
        HistoryFilterDialog(
            ledger = ledger,
            transactions = baseTransactions,
            queryStore = queryStore,
            dataVersion = dataVersion,
            initialState = filterState,
            today = today,
            zone = zone,
            onDismiss = { filterDialogOpen = false },
            onApply = { updated ->
                filterState = updated
                filterDialogOpen = false
            },
        )
    }

    SpendSenseDialogHost(
        targetState = pendingDelete,
        onDismissRequest = { pendingDelete = null },
    ) { target ->
        DeleteTransactionDialog(
            transaction = target,
            ledger = ledger,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                pendingDelete = null
                onDeleteTransaction(target)
            },
        )
    }
}

@Composable
private fun HistoryFilterHeaderButton(
    activeCount: Int,
    onClick: () -> Unit,
) {
    val active = activeCount > 0
    val description = if (active) "Filters, $activeCount active" else "Filters"
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp).semantics { contentDescription = description },
    ) {
        Box(Modifier.size(40.dp)) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(if (active) DashboardInk else DashboardSurface, CircleShape),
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
private fun ActiveFilterStrip(
    state: HistoryFilterState,
    ledger: Ledger,
    walletNames: Map<Long, String>,
    onUpdate: (HistoryFilterState) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.type != HistoryTypeFilter.All) {
            ActiveFilterChip(state.type.label) { onUpdate(state.copy(type = HistoryTypeFilter.All)) }
        }
        if (state.date != HistoryDateFilter.ThisMonth) {
            val dateLabel = if (state.date == HistoryDateFilter.Custom) {
                val (start, end) = resolveCustomRange(state, today)
                val dateLocale = LocalConfiguration.current.locales[0]
                val fmt = remember(dateLocale) { DateTimeFormatter.ofPattern("d MMM", dateLocale) }
                "${start.format(fmt)} – ${end.format(fmt)}"
            } else {
                state.date.label
            }
            ActiveFilterChip(dateLabel) {
                onUpdate(state.copy(date = HistoryDateFilter.ThisMonth, customStartEpochDay = null, customEndEpochDay = null))
            }
        }
        if (state.categories.isNotEmpty()) {
            val label = if (state.categories.size == 1) state.categories.first() else "${state.categories.size} categories"
            ActiveFilterChip(label) { onUpdate(state.copy(categories = emptySet())) }
        }
        if (state.spend != HistorySpendFilter.All) {
            ActiveFilterChip(spendFilterLabel(state.spend, ledger)) {
                onUpdate(state.copy(spend = HistorySpendFilter.All, minAmountInput = "", maxAmountInput = ""))
            }
        }
        if (state.walletIds.isNotEmpty()) {
            val label = if (state.walletIds.size == 1) {
                walletNames[state.walletIds.first()] ?: "1 wallet"
            } else {
                "${state.walletIds.size} wallets"
            }
            ActiveFilterChip(label) { onUpdate(state.copy(walletIds = emptySet())) }
        }
        if (state.query.isNotBlank()) {
            ActiveFilterChip("“${state.query.trim()}”") { onUpdate(state.copy(query = "")) }
        }
        if (state.sortOrder != HistorySortOrder.NewestFirst) {
            ActiveFilterChip(state.sortOrder.label) { onUpdate(state.copy(sortOrder = HistorySortOrder.NewestFirst)) }
        }
        Box(
            modifier = Modifier
                .heightIn(min = 34.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onReset)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Clear all", style = dashboardType(12, medium = true, color = DashboardOrange))
        }
    }
}

internal const val HistoryPageSize = 60

private data class HistoryWindow(
    val entries: List<Transaction> = emptyList(),
    val hasBefore: Boolean = false,
    val hasAfter: Boolean = false,
    val initialized: Boolean = false,
    val loadingDirection: Int = 0,
    val loadError: Boolean = false,
    val retry: () -> Unit = {},
)

@Composable
private fun rememberHistoryWindow(
    store: LedgerStore,
    query: EntryQuery,
    dataVersion: Long,
    listState: LazyListState,
    firstPage: EntryPage?,
): HistoryWindow {
    var window by remember(store, query, dataVersion) {
        mutableStateOf(firstPage?.let {
            HistoryWindow(entries = it.entries, hasAfter = it.next != null, initialized = true)
        } ?: HistoryWindow())
    }
    var attempt by remember(store, query, dataVersion) { mutableIntStateOf(0) }
    LaunchedEffect(store, query, dataVersion, listState, attempt) {
        val maxRows = HistoryPageSize * 6
        suspend fun load(backwards: Boolean) {
            val anchor = if (backwards) window.entries.firstOrNull() else window.entries.lastOrNull()
            if (window.initialized) window = window.copy(loadingDirection = if (backwards) -1 else 1)
            val page = store.entryPage(query, anchor, HistoryPageSize, backwards)
            val combined = if (backwards) page.entries + window.entries else window.entries + page.entries
            val trim = combined.size > maxRows
            window = HistoryWindow(
                entries = if (backwards) combined.take(maxRows) else combined.takeLast(maxRows),
                hasBefore = if (backwards) page.next != null else window.hasBefore || trim,
                hasAfter = if (backwards) window.hasAfter || trim else page.next != null,
                initialized = true,
            )
        }
        try {
            if (!window.initialized) load(backwards = false)
            if (window.loadError) window = window.copy(loadError = false)
            snapshotFlow {
                val layout = listState.layoutInfo
                val first = layout.visibleItemsInfo.firstOrNull()?.index ?: 0
                val last = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
                when {
                    window.hasBefore && first < 14 -> -1
                    window.hasAfter && last >= layout.totalItemsCount - 15 -> 1
                    else -> 0
                }
            }.collect { direction ->
                if (direction != 0) load(backwards = direction < 0)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            window = window.copy(loadingDirection = 0, loadError = true, retry = { attempt++ })
        }
    }
    return window
}

@Composable
private fun ActiveFilterChip(label: String, onClear: () -> Unit) {
    Row(
        modifier = Modifier
            .heightIn(min = 34.dp)
            .clip(CircleShape)
            .background(DashboardInk)
            .clickable(role = Role.Button, onClick = onClear)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            label,
            style = dashboardType(12, medium = true, color = DashboardCanvas),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text("×", style = dashboardType(12, medium = true, color = DashboardCanvas.copy(alpha = 0.78f)))
    }
}

private enum class CustomDateRangePickerTarget { Start, End }

@Composable
private fun DateRangePickerPill(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource, pressedScale = 0.97f)

    Surface(
        onClick = onClick,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        interactionSource = interactionSource,
        shape = CircleShape,
        color = DashboardSurface,
        border = BorderStroke(1.dp, DashboardBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HomeIcon(
                glyph = HomeGlyph.Calendar,
                color = DashboardInk,
                modifier = Modifier.size(20.dp),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(label, style = dashboardType(12, color = DashboardMuted))
                Text(
                    value,
                    style = dashboardType(15, medium = true, color = DashboardInk),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HistoryFilterDialog(
    ledger: Ledger,
    transactions: List<Transaction>,
    queryStore: LedgerStore? = null,
    dataVersion: Long = 0L,
    initialState: HistoryFilterState,
    today: LocalDate,
    zone: ZoneId,
    onDismiss: () -> Unit,
    onApply: (HistoryFilterState) -> Unit,
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        HistoryFilterDialogContent(
            ledger = ledger,
            transactions = transactions,
            queryStore = queryStore,
            dataVersion = dataVersion,
            initialState = initialState,
            today = today,
            zone = zone,
            onDismiss = onDismiss,
            onApply = onApply,
        )
    }
}

@Composable
private fun HistoryFilterDialogContent(
    ledger: Ledger,
    transactions: List<Transaction>,
    queryStore: LedgerStore? = null,
    dataVersion: Long = 0L,
    initialState: HistoryFilterState,
    today: LocalDate,
    zone: ZoneId,
    onDismiss: () -> Unit,
    onApply: (HistoryFilterState) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var draft by remember(initialState) { mutableStateOf(initialState) }
    var activeDatePicker by remember { mutableStateOf<CustomDateRangePickerTarget?>(null) }

    var persistedCategories by remember(queryStore, dataVersion) { mutableStateOf(emptyList<String>()) }
    LaunchedEffect(queryStore, dataVersion) {
        if (queryStore != null) {
            try {
                persistedCategories = queryStore.entryCategories()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                persistedCategories = emptyList()
            }
        }
    }
    val availableCategories = remember(transactions, ledger, persistedCategories) {
        linkedSetOf<String>().apply {
            transactions.forEach { if (it.category.isNotBlank()) add(it.category) }
            addAll(persistedCategories)
            addAll(ledger.categoryOptions(TransactionType.Expense))
            addAll(ledger.categoryOptions(TransactionType.Income))
            add("Transfer")
        }.toList()
    }

    val countQuery = remember(ledger, draft, today, zone) { historyEntryQuery(ledger, draft, today, zone) }
    val countReport = rememberLedgerReport(queryStore != null, queryStore, countQuery, dataVersion) {
        delay(180)
        checkNotNull(queryStore).entryCount(countQuery)
    }
    val previewCount = if (queryStore != null) {
        (countReport as? LedgerReportState.Ready)?.value
    } else remember(transactions, ledger, draft, today, zone) {
        applyHistoryFilters(transactions, ledger, draft, today, zone).size.toLong()
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 24.dp)
            .widthIn(max = 460.dp)
            .imePadding(),
        shape = RoundedCornerShape(26.dp),
        color = DashboardCanvas,
        border = BorderStroke(1.dp, DashboardBorder),
        shadowElevation = 16.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 16.dp, top = 20.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .background(DashboardSurface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    HomeIcon(HomeGlyph.Filter, DashboardInk, Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Filter history",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(20, medium = true),
                    )
                    when {
                        previewCount != null -> {
                            val matchLabel = if (previewCount == 1L) "1 matching entry" else "$previewCount matching entries"
                            Text(matchLabel, style = dashboardType(12, color = DashboardMuted))
                        }
                        countReport == LedgerReportState.Loading -> LoadingLine("Loading matching entry count")
                        else -> Text("Entry count unavailable", style = dashboardType(12, color = DashboardMuted))
                    }
                }
                if (!draft.isDefault) {
                    TextButton(onClick = { draft = HistoryFilterState() }) {
                        Text("Reset", style = dashboardType(12, medium = true, color = DashboardOrange))
                    }
                }
            }

            HorizontalDivider(color = DashboardBorder)

            // Scrollable filters body
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Search
                FilterSectionBlock(title = "Search") {
                    OutlinedTextField(
                        value = draft.query,
                        onValueChange = { draft = draft.copy(query = it.take(60)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = DashboardCard,
                        placeholder = {
                            Text("Title, category, or wallet", style = dashboardType(14, color = DashboardMuted))
                        },
                        trailingIcon = {
                            if (draft.query.isNotEmpty()) {
                                TextButton(onClick = { draft = draft.copy(query = "") }) {
                                    Text("Clear", style = dashboardType(12, medium = true))
                                }
                            }
                        },
                        textStyle = dashboardType(14, medium = true),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DashboardInk,
                            unfocusedBorderColor = DashboardBorder,
                            cursorColor = DashboardInk,
                        ),
                    )
                }

                // Type wise
                FilterSectionBlock(title = "Type") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HistoryTypeFilter.entries.forEach { option ->
                            FilterOptionChip(
                                label = option.label,
                                selected = draft.type == option,
                                onClick = { draft = draft.copy(type = option) },
                            )
                        }
                    }
                }

                // Date wise
                FilterSectionBlock(title = "Date range") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HistoryDateFilter.entries.forEach { option ->
                                FilterOptionChip(
                                    label = option.label,
                                    selected = draft.date == option,
                                    onClick = {
                                        draft = if (option == HistoryDateFilter.Custom && (draft.customStartEpochDay == null || draft.customEndEpochDay == null)) {
                                            val (start, end) = resolveCustomRange(draft, today)
                                            draft.copy(
                                                date = option,
                                                customStartEpochDay = start.toEpochDay(),
                                                customEndEpochDay = end.toEpochDay(),
                                            )
                                        } else {
                                            draft.copy(date = option)
                                        }
                                    },
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = draft.date == HistoryDateFilter.Custom,
                            enter = expandVertically(spring(dampingRatio = 0.88f, stiffness = 400f)) + fadeIn(tween(180)),
                            exit = shrinkVertically(spring(dampingRatio = 0.92f, stiffness = 460f)) + fadeOut(tween(120)),
                        ) {
                            val (startDate, endDate) = resolveCustomRange(draft, today)
                            val dateLocale = LocalConfiguration.current.locales[0]
                            val dateFormat = remember(dateLocale) { DateTimeFormatter.ofPattern("d MMM yyyy", dateLocale) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DateRangePickerPill(
                                    label = "From",
                                    value = startDate.format(dateFormat),
                                    modifier = Modifier.weight(1f),
                                    onClick = { activeDatePicker = CustomDateRangePickerTarget.Start },
                                )
                                DateRangePickerPill(
                                    label = "To",
                                    value = endDate.format(dateFormat),
                                    modifier = Modifier.weight(1f),
                                    onClick = { activeDatePicker = CustomDateRangePickerTarget.End },
                                )
                            }
                        }
                    }
                }

                // Category wise
                FilterSectionBlock(
                    title = "Category",
                    trailingAction = if (draft.categories.isNotEmpty()) "All" else null,
                    onTrailingAction = { draft = draft.copy(categories = emptySet()) },
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        availableCategories.forEach { category ->
                            val selected = category in draft.categories
                            FilterOptionChip(
                                label = category,
                                selected = selected,
                                onClick = {
                                    val next = if (selected) draft.categories - category else draft.categories + category
                                    draft = draft.copy(categories = next)
                                },
                            )
                        }
                    }
                }

                // Spend wise
                FilterSectionBlock(title = "Spend amount") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HistorySpendFilter.entries.forEach { option ->
                            FilterOptionChip(
                                label = spendFilterLabel(option, ledger),
                                selected = draft.spend == option,
                                onClick = {
                                    draft = if (option == HistorySpendFilter.Custom) {
                                        draft.copy(spend = option)
                                    } else {
                                        draft.copy(spend = option, minAmountInput = "", maxAmountInput = "")
                                    }
                                },
                            )
                        }
                    }
                    if (draft.spend == HistorySpendFilter.Custom) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = draft.minAmountInput,
                                onValueChange = { draft = draft.copy(minAmountInput = it.take(12)) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = DashboardCard,
                                label = { Text("Min (${ledger.unit.symbol})", style = dashboardType(12)) },
                                textStyle = dashboardType(14, medium = true),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Next,
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = DashboardInk,
                                    unfocusedBorderColor = DashboardBorder,
                                    cursorColor = DashboardInk,
                                ),
                            )
                            OutlinedTextField(
                                value = draft.maxAmountInput,
                                onValueChange = { draft = draft.copy(maxAmountInput = it.take(12)) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = DashboardCard,
                                label = { Text("Max (${ledger.unit.symbol})", style = dashboardType(12)) },
                                textStyle = dashboardType(14, medium = true),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = DashboardInk,
                                    unfocusedBorderColor = DashboardBorder,
                                    cursorColor = DashboardInk,
                                ),
                            )
                        }
                    }
                }

                // Wallet wise
                if (ledger.wallets.isNotEmpty()) {
                    FilterSectionBlock(
                        title = "Wallet",
                        trailingAction = if (draft.walletIds.isNotEmpty()) "All" else null,
                        onTrailingAction = { draft = draft.copy(walletIds = emptySet()) },
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ledger.wallets.forEach { wallet ->
                                val selected = wallet.id in draft.walletIds
                                FilterOptionChip(
                                    label = wallet.name,
                                    selected = selected,
                                    onClick = {
                                        val next = if (selected) draft.walletIds - wallet.id else draft.walletIds + wallet.id
                                        draft = draft.copy(walletIds = next)
                                    },
                                )
                            }
                        }
                    }
                }

                // Sort order
                FilterSectionBlock(title = "Sort by") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HistorySortOrder.entries.forEach { option ->
                            FilterOptionChip(
                                label = option.label,
                                selected = draft.sortOrder == option,
                                onClick = { draft = draft.copy(sortOrder = option) },
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = DashboardBorder)

            // Footer buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(DashboardInk.copy(alpha = 0.06f))
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", style = dashboardType(14, medium = true))
                }
                Button(
                    onClick = { onApply(draft) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardInk,
                        contentColor = DashboardCanvas,
                    ),
                ) {
                    val cta = when (previewCount) {
                        null -> "Show results"
                        1L -> "Show 1 entry"
                        else -> "Show $previewCount"
                    }
                    Text(cta, style = dashboardType(14, medium = true, color = Color.Unspecified))
                }
            }
        }
    }

    activeDatePicker?.let { target ->
        val (startDate, endDate) = resolveCustomRange(draft, today)
        val chosenDate = if (target == CustomDateRangePickerTarget.Start) startDate else endDate
        LedgerDatePickerDialog(
            chosenDate = chosenDate,
            onDismiss = { activeDatePicker = null },
            onSelect = { picked ->
                activeDatePicker = null
                draft = if (target == CustomDateRangePickerTarget.Start) {
                    val nextEnd = if (picked.isAfter(endDate)) picked else endDate
                    draft.copy(
                        customStartEpochDay = picked.toEpochDay(),
                        customEndEpochDay = nextEnd.toEpochDay(),
                    )
                } else {
                    val nextStart = if (picked.isBefore(startDate)) picked else startDate
                    draft.copy(
                        customStartEpochDay = nextStart.toEpochDay(),
                        customEndEpochDay = picked.toEpochDay(),
                    )
                }
            },
        )
    }
}

@Composable
private fun FilterSectionBlock(
    title: String,
    trailingAction: String? = null,
    onTrailingAction: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = dashboardType(14, medium = true))
            if (trailingAction != null && onTrailingAction != null) {
                Text(
                    trailingAction,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onTrailingAction)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    style = dashboardType(12, medium = true, color = DashboardOrange),
                )
            }
        }
        content()
    }
}

@Composable
private fun FilterOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) DashboardInk else DashboardCanvas,
        animationSpec = tween(150),
        label = "FilterChipBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) DashboardInk else DashboardBorder,
        animationSpec = tween(150),
        label = "FilterChipBorder",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) DashboardCanvas else DashboardInk,
        animationSpec = tween(150),
        label = "FilterChipText",
    )
    Box(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, borderColor, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = dashboardType(12, medium = selected, color = textColor),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HistorySummary(
    ledger: Ledger,
    transactions: List<Transaction>,
    filter: HistoryTypeFilter?,
    categoryLabel: String?,
    modifier: Modifier = Modifier,
    categoryMonth: YearMonth? = null,
    categoryAllTime: Boolean = false,
    groups: List<EntryGroup>? = null,
) {
    val incomeTotal = remember(transactions, groups) {
        groups?.filter { it.type == TransactionType.Income }?.sumOf(EntryGroup::amount)
            ?: transactions.asSequence().filter { it.type == TransactionType.Income }.sumOf { it.amount }
    }
    val expenseTotal = remember(transactions, groups) {
        groups?.filter { it.type == TransactionType.Expense }?.sumOf(EntryGroup::amount)
            ?: transactions.asSequence().filter { it.type == TransactionType.Expense }.sumOf { it.amount }
    }
    val transferTotal = remember(transactions, groups) {
        groups?.filter { it.type == TransactionType.Transfer }?.sumOf(EntryGroup::amount)
            ?: transactions.asSequence().filter { it.type == TransactionType.Transfer }.sumOf { it.amount }
    }

    val eyebrow: String
    val heroSign: String?
    val heroAmount: String
    var heroColor = DashboardInk
    when {
        categoryLabel != null -> {
            val periodLabel = when {
                categoryAllTime -> "All time"
                categoryMonth != null -> categoryMonth.format(
                    DateTimeFormatter.ofPattern("MMMM yyyy", LocalConfiguration.current.locales[0]),
                )
                else -> "This month"
            }
            eyebrow = "$categoryLabel · $periodLabel"
            val total = groups?.sumOf(EntryGroup::amount) ?: transactions.sumOf { it.amount }
            heroSign = null
            heroAmount = ledger.formatAmount(total)
        }
        filter == HistoryTypeFilter.Expense -> {
            eyebrow = "Total expenses"
            heroSign = null
            heroAmount = ledger.formatAmount(expenseTotal)
        }
        filter == HistoryTypeFilter.Income -> {
            eyebrow = "Total income"
            heroSign = null
            heroAmount = ledger.formatAmount(incomeTotal)
        }
        filter == HistoryTypeFilter.Transfer -> {
            eyebrow = "Total transferred"
            heroSign = null
            heroAmount = ledger.formatAmount(transferTotal)
        }
        else -> {
            eyebrow = "Net cash flow"
            val net = incomeTotal - expenseTotal
            when {
                net > 0L -> {
                    heroSign = "+"
                    heroAmount = ledger.formatAmount(net)
                }
                net < 0L -> {
                    heroSign = "−"
                    heroAmount = ledger.formatAmount(-net)
                    heroColor = DashboardNegative
                }
                else -> {
                    heroSign = null
                    heroAmount = ledger.formatAmount(0L)
                }
            }
        }
    }

    val ink = DashboardInk
    val othersColor = ink.copy(alpha = 0.30f)
    val palette = listOf(DashboardOrange, ink, ink.copy(alpha = 0.50f))
    val topCategories = remember(transactions, groups, filter, categoryLabel) {
        if (groups != null) {
            val type = if (categoryLabel != null) null else filter?.type ?: TransactionType.Expense
            val includeOthers = categoryLabel == null
            if (type == TransactionType.Transfer) emptyList() else {
                val totals = groups.asSequence()
                    .filter { type == null || it.type == type }
                    .groupingBy { it.category.ifBlank { "Others" } }
                    .fold(0L) { sum, group -> sum + group.amount }
                    .map { (category, amount) -> CategorySpendTotal(category, amount) }
                    .sortedWith(compareByDescending<CategorySpendTotal> { it.amount }.thenBy { it.category })
                limitCategoryTotals(totals, if (includeOthers) 3 else 1, includeOthers)
            }
        } else when {
            categoryLabel != null -> topHistoryCategories(
                transactions,
                limit = 1,
                allowedType = null,
                includeOthers = false,
            )
            filter == HistoryTypeFilter.Income -> topHistoryCategories(
                transactions,
                limit = 3,
                allowedType = TransactionType.Income,
                includeOthers = true,
            )
            filter == HistoryTypeFilter.Transfer -> emptyList()
            else -> topHistoryCategories(
                transactions,
                limit = 3,
                allowedType = TransactionType.Expense,
                includeOthers = true,
            )
        }
    }
    val segments = remember(topCategories, palette, othersColor) {
        var paletteIndex = 0
        topCategories.map { item ->
            val color = if (item.isOthers) {
                othersColor
            } else {
                palette[paletteIndex++ % palette.size]
            }
            Triple(item.category, item.amount, color)
        }
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(eyebrow, style = dashboardType(14, color = DashboardMuted))
            Text(
                text = "${heroSign.orEmpty()}$heroAmount",
                style = dashboardType(42, medium = true, color = heroColor),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (segments.isEmpty()) {
            Box(
                Modifier.fillMaxWidth().height(7.dp)
                    .background(ink.copy(alpha = 0.12f), CircleShape)
                    .border(0.75.dp, DashboardBorder, CircleShape),
            )
        } else {
            val total = segments.sumOf { it.second.toDouble() }
            val barDescription = if (filter == HistoryTypeFilter.Income) {
                "Top income categories"
            } else {
                "Top spending categories"
            }
            val reducedMotion = rememberReducedMotion()
            Row(
                modifier = Modifier.fillMaxWidth().height(7.dp).semantics {
                    contentDescription = barDescription
                },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                segments.forEach { (label, amount, color) ->
                    val targetWeight = (amount / total).toFloat().coerceAtLeast(0.015f)
                    val animatedWeight by animateFloatAsState(
                        targetValue = targetWeight,
                        animationSpec = if (reducedMotion) {
                            snap()
                        } else {
                            spring(dampingRatio = 0.92f, stiffness = 360f)
                        },
                        label = "historySummaryWeight-$label",
                    )
                    Box(
                        Modifier.weight(animatedWeight.coerceAtLeast(0.015f))
                            .height(7.dp)
                            .background(color, CircleShape),
                    )
                }
            }
        }

        if (segments.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                segments.forEach { (label, amount, color) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(Modifier.size(7.dp).background(color, CircleShape))
                        Text(
                            "$label ${formatApproximateSpend(amount, ledger)}",
                            style = dashboardType(12, color = DashboardMuted),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryTransactionRow(
    transaction: Transaction,
    ledger: Ledger,
    walletNames: Map<Long, String>,
    showDivider: Boolean,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    dateBadge: String? = null,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    onClick: () -> Unit,
) {
    val glyph = if (transaction.type == TransactionType.Transfer) {
        HomeGlyph.Transfer
    } else {
        transactionCategoryGlyph(
            transaction.category,
            ledger.categoryIconKey(transaction.category, transaction.type),
        )
    }
    val (sign, amountColor) = when (transaction.type) {
        TransactionType.Income -> "+" to DashboardInk
        TransactionType.Expense -> "−" to DashboardInk
        TransactionType.Transfer -> "" to DashboardMuted
    }
    val iconColor = if (transaction.type == TransactionType.Transfer) {
        DashboardInk
    } else {
        Color(
            resolveCategoryColorArgb(
                transaction.category,
                ledger.categoryColorArgb(transaction.category, transaction.type),
            ),
        )
    }
    val iconContainer = if (transaction.type == TransactionType.Transfer) {
        DashboardLavender.copy(alpha = 0.45f)
    } else {
        DashboardInk.copy(alpha = 0.055f)
    }
    val walletLabel = walletNames[transaction.walletId] ?: "Wallet"
    val baseSubtitle = if (transaction.type == TransactionType.Transfer) {
        val destination = transaction.destinationId?.let { walletNames[it] } ?: "Wallet"
        "$walletLabel → $destination"
    } else {
        "${transaction.category} · $walletLabel"
    }
    val subtitle = if (dateBadge != null) "$baseSubtitle · $dateBadge" else baseSubtitle
    val interactionSource = remember { MutableInteractionSource() }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 10.dp),
                color = DashboardBorder,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
        ) {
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
                    Box(
                        Modifier
                            .size(40.dp)
                            .background(iconContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(
                            glyph,
                            iconColor,
                            Modifier.size(18.dp),
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            transaction.title,
                            style = dashboardType(14, medium = true),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            subtitle,
                            style = dashboardType(12, color = DashboardMuted),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        sign + ledger.formatAmount(transaction.amount),
                        style = dashboardType(14, medium = true, color = amountColor),
                    )
                }
                TransactionInlineActions(
                    visible = expanded,
                    startIndent = 0.dp,
                    endIndent = 0.dp,
                    onEdit = onEdit,
                    onDelete = onDelete,
                )
            }
        }
    }
}

private fun formatHistoryDate(
    date: LocalDate,
    today: LocalDate,
    sameYearFormat: DateTimeFormatter,
    otherYearFormat: DateTimeFormatter,
): String = when (date) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> date.format(if (date.year == today.year) sameYearFormat else otherYearFormat)
}

@Preview(name = "Populated history", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun HistoryPreview() {
    val zone = ZoneId.systemDefault()
    val now = LocalDate.now(zone).atTime(14, 0).atZone(zone).toInstant()
    val yesterday = LocalDate.now(zone).minusDays(1).atTime(10, 30).atZone(zone).toInstant()
    val wallets = listOf(
        Wallet(1, "Cash", WalletType.Cash, 500_000),
        Wallet(2, "Everyday Bank", WalletType.Bank, 1_500_000),
    )
    val transactions = listOf(
        Transaction(1, "Salary", 320_000, TransactionType.Income, "Salary", now, 2),
        Transaction(2, "Rent", 125_000, TransactionType.Expense, "Bills", now, 2),
        Transaction(3, "Groceries", 38_460, TransactionType.Expense, "Food & drink", now, 1),
        Transaction(4, "ATM withdrawal", 25_000, TransactionType.Transfer, "Transfer", yesterday, 2, 1),
        Transaction(5, "Metro pass", 14_200, TransactionType.Expense, "Transport", yesterday, 1),
        Transaction(6, "Pharmacy", 9_500, TransactionType.Expense, "Health", yesterday, 1),
        Transaction(7, "Coffee", 650, TransactionType.Expense, "Food & drink", yesterday, 1),
        Transaction(8, "Movie tickets", 4_800, TransactionType.Expense, "Entertainment", yesterday, 1),
    )
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(containerColor = DashboardCanvas) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                HistoryScreen(
                    ledger = Ledger("USD", wallets, transactions),
                    onAdd = {},
                    onTransaction = {},
                )
                FloatingNavOverlay(
                    visible = true,
                    active = HomeDestination.History,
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

@Preview(name = "History filter dialog light", showBackground = true, backgroundColor = 0xFFF3F2F0)
@Composable
private fun HistoryFilterDialogPreviewLight() {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val now = today.atTime(14, 0).atZone(zone).toInstant()
    val wallets = listOf(
        Wallet(1, "Main Bank", WalletType.Bank, 100_000),
        Wallet(2, "Cash", WalletType.Cash, 20_000),
    )
    val transactions = listOf(
        Transaction(1, "Groceries", 14_200, TransactionType.Expense, "Food & drink", now, 1),
        Transaction(2, "Rent", 115_000, TransactionType.Expense, "Bills", now, 1),
    )
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        HistoryFilterDialogContent(
            ledger = Ledger("INR", wallets, transactions, currencySymbol = "₹"),
            transactions = transactions,
            initialState = HistoryFilterState(
                type = HistoryTypeFilter.Expense,
                categories = setOf("Food & drink"),
            ),
            today = today,
            zone = zone,
            onDismiss = {},
            onApply = {},
        )
    }
}

@Preview(name = "History filter dialog dark", showBackground = true, backgroundColor = 0xFF1C1B1C)
@Composable
private fun HistoryFilterDialogPreviewDark() {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val now = today.atTime(14, 0).atZone(zone).toInstant()
    val wallets = listOf(
        Wallet(1, "Main Bank", WalletType.Bank, 100_000),
        Wallet(2, "Cash", WalletType.Cash, 20_000),
    )
    val transactions = listOf(
        Transaction(1, "Groceries", 14_200, TransactionType.Expense, "Food & drink", now, 1),
        Transaction(2, "Rent", 115_000, TransactionType.Expense, "Bills", now, 1),
    )
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            HistoryFilterDialogContent(
                ledger = Ledger("USD", wallets, transactions, currencySymbol = "$"),
                transactions = transactions,
                initialState = HistoryFilterState(spend = HistorySpendFilter.Custom),
                today = today,
                zone = zone,
                onDismiss = {},
                onApply = {},
            )
        }
    }
}

@Preview(name = "History cash flow signs", showBackground = true, backgroundColor = 0xFFF8F7F5)
@Composable
private fun HistorySummaryCashFlowPreview() {
    val zone = ZoneId.systemDefault()
    val now = LocalDate.now(zone).atTime(14, 0).atZone(zone).toInstant()
    val posLedger = Ledger(
        "USD",
        listOf(Wallet(1, "Bank", WalletType.Bank, 100_000)),
        listOf(
            Transaction(1, "Salary", 320_000, TransactionType.Income, "Salary", now, 1),
            Transaction(2, "Rent", 192_610, TransactionType.Expense, "Bills", now, 1),
        ),
        currencySymbol = "$",
    )
    val negLedger = Ledger(
        "INR",
        listOf(Wallet(1, "Bank", WalletType.Bank, 100_000)),
        listOf(
            Transaction(1, "Salary", 50_000, TransactionType.Income, "Salary", now, 1),
            Transaction(2, "Rent", 174_500, TransactionType.Expense, "Bills", now, 1),
        ),
        currencySymbol = "₹",
    )
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Column(
            Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            HistorySummary(posLedger, posLedger.transactions, HistoryTypeFilter.All, null)
            HistorySummary(negLedger, negLedger.transactions, HistoryTypeFilter.All, null)
        }
    }
}
