package com.buildsbyaman.spendsense.finance

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal data class AnalyticsReport(
    val snapshot: AnalyticsSnapshot,
    val trendBuckets: List<AnalyticsTrendBucket>,
    val trendAnchorMonth: YearMonth,
)

internal val ReportingTypes = setOf(TransactionType.Expense, TransactionType.Income)

internal fun EntryQuery.during(start: LocalDate, end: LocalDate, zone: ZoneId): EntryQuery = copy(
    fromMillis = start.atStartOfDay(zone).toInstant().toEpochMilli(),
    untilMillis = end.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),
)

internal fun EntryQuery.inReportingMonth(ledger: Ledger, month: YearMonth, zone: ZoneId): EntryQuery {
    val (start, end) = ledger.reportingMonthRange(month)
    return during(start, end, zone)
}

internal suspend fun LedgerStore.analyticsReport(
    ledger: Ledger,
    selectedMonth: YearMonth,
    currentMonth: YearMonth,
    flowType: AnalyticsFlowType,
    selectedWalletIds: Set<Long>,
    zone: ZoneId,
    trendRange: AnalyticsTrendRange,
    customStartDate: LocalDate,
    customEndDate: LocalDate,
): AnalyticsReport = withContext(Dispatchers.IO) {
    val activity = EntryQuery(types = ReportingTypes)
    val query = activity.copy(walletIds = selectedWalletIds, includeDestination = false)
    val period = ledger.analyticsPeriod(trendRange, selectedMonth, customStartDate, customEndDate)
    val groups = entryGroups(if (period != null) query.during(period.first, period.second, zone) else query)
    val income = groups.filter { it.type == TransactionType.Income }.sumOf(EntryGroup::amount)
    val expenses = groups.filter { it.type == TransactionType.Expense }.sumOf(EntryGroup::amount)
    val flowGroups = groups.filter { it.type == flowType.transactionType }
    val flowAmount = flowGroups.sumOf(EntryGroup::amount)
    val prevTotal = period?.takeIf { trendRange == AnalyticsTrendRange.OneMonth }?.let {
        sumEntryPeriod(
            query.copy(types = setOf(flowType.transactionType)).inReportingMonth(ledger, selectedMonth.minusMonths(1), zone),
        ).let { (inc, exp) -> inc + exp }
    }

    val allMonths = activityMonths(activity, ledger, zone)
    val walletMonths = if (selectedWalletIds.isEmpty()) allMonths else activityMonths(query, ledger, zone)
    val anchorMonth = if (period != null) selectedMonth else maxOf(allMonths.firstOrNull() ?: currentMonth, currentMonth)
    val snapshot = AnalyticsSnapshot(
        scope = if (trendRange == AnalyticsTrendRange.OneMonth) AnalyticsScope.ByMonth else AnalyticsScope.AllTime,
        selectedMonth = selectedMonth,
        periodStart = period?.first,
        periodEnd = period?.second,
        flowType = flowType,
        totalIncome = income,
        totalExpenses = expenses,
        netFlow = income - expenses,
        activeFlowTotal = flowAmount,
        activeTransactionCount = flowGroups.sumOf(EntryGroup::count).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
        totalNonTransferCount = if (allMonths.isEmpty()) 0 else 1,
        previousPeriodTotal = prevTotal,
        deltaPercent = prevTotal?.takeIf { it > 0 }?.let { ((flowAmount - it).toDouble() / it * 100).roundToInt() },
        slices = if (flowAmount <= 0) emptyList() else flowGroups.groupBy { it.category.ifBlank { Ledger.FallbackCategory } }
            .map { (name, categoryGroups) ->
                val amount = categoryGroups.sumOf(EntryGroup::amount)
                val share = (amount.toDouble() / flowAmount.toDouble()).toFloat().coerceIn(0f, 1f)
                AnalyticsCategorySlice(
                    name, flowType.transactionType, amount,
                    categoryGroups.sumOf(EntryGroup::count).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                    share, (share * 100f).roundToInt().coerceIn(0, 100),
                )
            }.sortedWith(compareByDescending<AnalyticsCategorySlice> { it.amount }.thenBy { it.category.lowercase(Locale.ROOT) }),
        quickJumpMonths = (allMonths + selectedMonth + (-6L..1L).map(currentMonth::plusMonths)).distinct().sortedDescending(),
        allTimeMonthCount = walletMonths.size,
    )
    val buckets = ledger.analyticsTrendBuckets(
        range = trendRange,
        anchorMonth = anchorMonth,
        currentMonth = currentMonth,
        customStartDate = customStartDate,
        customEndDate = customEndDate,
        selectedWalletIds = selectedWalletIds,
        zone = zone,
        activityBounds = walletMonths.firstOrNull()?.let { walletMonths.last() to it },
        periodTotals = { start, end ->
            ensureActive()
            sumEntryPeriod(query.during(start, end, zone))
        },
    )
    AnalyticsReport(snapshot, buckets, anchorMonth)
}

private suspend fun LedgerStore.activityMonths(query: EntryQuery, ledger: Ledger, zone: ZoneId): List<YearMonth> = buildList {
    var before: Long? = null
    while (true) {
        val latest = latestEntryDate(query.copy(untilMillis = before)) ?: break
        val month = ledger.reportingMonth(latest.atZone(zone).toLocalDate())
        add(month)
        before = ledger.reportingMonthRange(month).first.atStartOfDay(zone).toInstant().toEpochMilli()
    }
}
