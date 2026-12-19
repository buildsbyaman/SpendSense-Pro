package com.buildsbyaman.spendsense.finance

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

enum class AnalyticsScope(val label: String) {
    ByMonth("By month"),
    AllTime("All time"),
}

enum class AnalyticsFlowType(val label: String, val transactionType: TransactionType) {
    Expenses("Expenses", TransactionType.Expense),
    Income("Income", TransactionType.Income),
}

enum class AnalyticsTrendRange(val label: String, val displayName: String, val monthsCount: Int?) {
    OneMonth("1M", "1 month", 1),
    TwoMonths("2M", "2 months", 2),
    ThreeMonths("3M", "3 months", 3),
    SixMonths("6M", "6 months", 6),
    OneYear("1Y", "1 year", 12),
    TwoYears("2Y", "2 years", 24),
    AllTime("All", "All time", null),
    Custom("Custom", "Custom range", null),
}

enum class AnalyticsTrendChartStyle(val label: String) {
    Line("Line chart"),
    Bars("Bar chart"),
}

data class AnalyticsCategorySlice(
    val category: String,
    val type: TransactionType,
    val amount: Long,
    val transactionCount: Int,
    val shareFraction: Float,
    val percentInt: Int,
)

data class AnalyticsTrendBucket(
    val id: String,
    val shortLabel: String,
    val fullLabel: String,
    val income: Long,
    val expense: Long,
    val targetMonth: YearMonth? = null,
) {
    val net: Long get() = income - expense
}

data class AnalyticsSnapshot(
    val scope: AnalyticsScope,
    val selectedMonth: YearMonth,
    val periodStart: LocalDate?,
    val periodEnd: LocalDate?,
    val flowType: AnalyticsFlowType,
    val totalIncome: Long,
    val totalExpenses: Long,
    val netFlow: Long,
    val activeFlowTotal: Long,
    val activeTransactionCount: Int,
    val totalNonTransferCount: Int,
    val previousPeriodTotal: Long?,
    val deltaPercent: Int?,
    val slices: List<AnalyticsCategorySlice>,
    val quickJumpMonths: List<YearMonth>,
    val allTimeMonthCount: Int,
)

fun Ledger.analyticsPeriod(
    range: AnalyticsTrendRange,
    anchorMonth: YearMonth,
    customStartDate: LocalDate,
    customEndDate: LocalDate,
): Pair<LocalDate, LocalDate>? = when (range) {
    AnalyticsTrendRange.Custom -> minOf(customStartDate, customEndDate) to maxOf(customStartDate, customEndDate)
    AnalyticsTrendRange.AllTime -> null
    else -> {
        val firstMonth = anchorMonth.minusMonths(range.monthsCount!!.toLong() - 1L)
        reportingMonthRange(firstMonth).first to reportingMonthRange(anchorMonth).second
    }
}

fun Ledger.analyticsSnapshot(
    scope: AnalyticsScope,
    selectedMonth: YearMonth,
    currentMonth: YearMonth,
    flowType: AnalyticsFlowType,
    selectedWalletIds: Set<Long> = emptySet(),
    zone: ZoneId = ZoneId.systemDefault(),
    range: AnalyticsTrendRange? = null,
    customStartDate: LocalDate = selectedMonth.atDay(1),
    customEndDate: LocalDate = selectedMonth.atEndOfMonth(),
): AnalyticsSnapshot {
    val nonTransfer = transactions.filter { it.type != TransactionType.Transfer }
    val walletFiltered = if (selectedWalletIds.isEmpty()) {
        nonTransfer
    } else {
        nonTransfer.filter { it.walletId in selectedWalletIds }
    }

    val datedEntries = walletFiltered.map { tx ->
        tx to reportingMonth(tx.date.atZone(zone).toLocalDate())
    }

    val selectedPeriod = if (range != null) {
        analyticsPeriod(range, selectedMonth, customStartDate, customEndDate)
    } else if (scope == AnalyticsScope.ByMonth) {
        reportingMonthRange(selectedMonth)
    } else {
        null
    }
    val (periodStart, periodEnd) = selectedPeriod ?: (null to null)
    val periodEntries = if (selectedPeriod == null) walletFiltered else walletFiltered.filter { tx ->
        val date = tx.date.atZone(zone).toLocalDate()
        !date.isBefore(selectedPeriod.first) && !date.isAfter(selectedPeriod.second)
    }

    val totalIncome = periodEntries
        .asSequence()
        .filter { it.type == TransactionType.Income }
        .sumOf { it.amount }
    val totalExpenses = periodEntries
        .asSequence()
        .filter { it.type == TransactionType.Expense }
        .sumOf { it.amount }
    val netFlow = totalIncome - totalExpenses

    val activeEntries = periodEntries.filter { it.type == flowType.transactionType }
    val activeFlowTotal = activeEntries.sumOf { it.amount }

    val previousPeriodTotal: Long?
    val deltaPercent: Int?
    if (scope == AnalyticsScope.ByMonth && (range == null || range == AnalyticsTrendRange.OneMonth)) {
        val prevMonth = selectedMonth.minusMonths(1)
        val prevTotal = datedEntries
            .asSequence()
            .filter { (tx, txMonth) -> (txMonth == prevMonth) && (tx.type == flowType.transactionType) }
            .sumOf { (tx, _) -> tx.amount }
        previousPeriodTotal = prevTotal
        deltaPercent = if (prevTotal > 0L) {
            (((activeFlowTotal - prevTotal).toDouble() / prevTotal.toDouble()) * 100.0).roundToInt()
        } else {
            null
        }
    } else {
        previousPeriodTotal = null
        deltaPercent = null
    }

    val slices = if (activeFlowTotal <= 0L) {
        emptyList()
    } else {
        activeEntries
            .groupBy { it.category.ifBlank { Ledger.FallbackCategory } }
            .asSequence()
            .map { (category, group) ->
                val amount = group.sumOf { it.amount }
                val share = (amount.toDouble() / activeFlowTotal.toDouble()).toFloat().coerceIn(0f, 1f)
                AnalyticsCategorySlice(
                    category = category,
                    type = flowType.transactionType,
                    amount = amount,
                    transactionCount = group.size,
                    shareFraction = share,
                    percentInt = (share * 100f).roundToInt().coerceIn(0, 100),
                )
            }
            .filter { it.amount > 0L }
            .sortedWith(
                compareByDescending<AnalyticsCategorySlice> { it.amount }
                    .thenBy { it.category.lowercase(Locale.ROOT) },
            )
            .toList()
    }

    val quickJumpMonths = buildSet {
        for (offset in 1L downTo 0L) add(currentMonth.plusMonths(offset))
        for (offset in 1L..6L) add(currentMonth.minusMonths(offset))
        add(selectedMonth)
        nonTransfer.forEach { tx ->
            add(reportingMonth(tx.date.atZone(zone).toLocalDate()))
        }
    }.sortedDescending()

    val allTimeMonthCount = datedEntries.asSequence().map { (_, m) -> m }.distinct().count()

    return AnalyticsSnapshot(
        scope = if (range != null && range != AnalyticsTrendRange.OneMonth) AnalyticsScope.AllTime else scope,
        selectedMonth = selectedMonth,
        periodStart = periodStart,
        periodEnd = periodEnd,
        flowType = flowType,
        totalIncome = totalIncome,
        totalExpenses = totalExpenses,
        netFlow = netFlow,
        activeFlowTotal = activeFlowTotal,
        activeTransactionCount = activeEntries.size,
        totalNonTransferCount = nonTransfer.size,
        previousPeriodTotal = previousPeriodTotal,
        deltaPercent = deltaPercent,
        slices = slices,
        quickJumpMonths = quickJumpMonths,
        allTimeMonthCount = allTimeMonthCount,
    )
}

fun Ledger.analyticsTrendBuckets(
    range: AnalyticsTrendRange,
    anchorMonth: YearMonth,
    currentMonth: YearMonth,
    customStartDate: LocalDate,
    customEndDate: LocalDate,
    selectedWalletIds: Set<Long> = emptySet(),
    zone: ZoneId = ZoneId.systemDefault(),
    activityBounds: Pair<YearMonth, YearMonth>? = null,
    periodTotals: ((LocalDate, LocalDate) -> Pair<Long, Long>)? = null,
): List<AnalyticsTrendBucket> {
    val daily = if (periodTotals != null) emptyList() else transactions.asSequence()
        .filter { it.type != TransactionType.Transfer && (selectedWalletIds.isEmpty() || it.walletId in selectedWalletIds) }
        .groupingBy { it.date.atZone(zone).toLocalDate() }
        .fold(0L to 0L) { (income, expense), tx ->
            if (tx.type == TransactionType.Income) income + tx.amount to expense else income to expense + tx.amount
        }
        .entries.sortedBy { it.key }

    val cumulativeIncome = LongArray(daily.size + 1)
    val cumulativeExpense = LongArray(daily.size + 1)
    daily.forEachIndexed { index, day ->
        cumulativeIncome[index + 1] = cumulativeIncome[index] + day.value.first
        cumulativeExpense[index + 1] = cumulativeExpense[index] + day.value.second
    }
    fun totals(start: LocalDate, end: LocalDate): Pair<Long, Long> {
        if (start.isAfter(end)) return 0L to 0L
        if (periodTotals != null) return periodTotals(start, end)
        fun index(day: LocalDate): Int = daily.binarySearchBy(day) { it.key }.let { if (it < 0) -it - 1 else it }
        val first = index(start)
        val last = index(end.plusDays(1))
        return cumulativeIncome[last] - cumulativeIncome[first] to cumulativeExpense[last] - cumulativeExpense[first]
    }

    val locale = Locale.getDefault()
    val shortMonthFormat = DateTimeFormatter.ofPattern("MMM", locale)
    val shortMonthYearFormat = DateTimeFormatter.ofPattern("MMM ''yy", locale)
    val fullMonthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    val shortDayFormat = DateTimeFormatter.ofPattern("d MMM", locale)
    val dayNumberFormat = DateTimeFormatter.ofPattern("d", locale)
    val fullDayFormat = DateTimeFormatter.ofPattern("d MMM yyyy", locale)

    fun buildWeeklyBuckets(start: LocalDate, end: LocalDate): List<AnalyticsTrendBucket> {
        val buckets = mutableListOf<AnalyticsTrendBucket>()
        var cursor = start
        var weekIndex = 1
        while (!cursor.isAfter(end)) {
            val bucketEnd = minOf(cursor.plusDays(6), end)
            val (income, expense) = totals(cursor, bucketEnd)
            val labelRange = if (cursor == bucketEnd) {
                cursor.format(shortDayFormat)
            } else if (cursor.month == bucketEnd.month) {
                "${cursor.dayOfMonth}–${bucketEnd.dayOfMonth} ${bucketEnd.format(shortMonthFormat)}"
            } else {
                "${cursor.format(shortDayFormat)} – ${bucketEnd.format(shortDayFormat)}"
            }
            buckets.add(
                AnalyticsTrendBucket(
                    id = "w-$cursor-$bucketEnd",
                    shortLabel = "W$weekIndex",
                    fullLabel = labelRange,
                    income = income,
                    expense = expense,
                ),
            )
            cursor = bucketEnd.plusDays(1)
            weekIndex++
        }
        return buckets
    }

    fun buildMonthlyBuckets(
        months: List<YearMonth>,
        restrictStart: LocalDate? = null,
        restrictEnd: LocalDate? = null,
    ): List<AnalyticsTrendBucket> {
        val spansMultipleYears = months.map { it.year }.distinct().size > 1
        return months.map { ym ->
            val (periodStart, periodEnd) = reportingMonthRange(ym)
            val effectiveStart = if (restrictStart != null && restrictStart.isAfter(periodStart)) restrictStart else periodStart
            val effectiveEnd = if (restrictEnd != null && restrictEnd.isBefore(periodEnd)) restrictEnd else periodEnd
            val (income, expense) = totals(effectiveStart, effectiveEnd)
            val shortLabel = if (spansMultipleYears && months.size > 6) {
                ym.format(shortMonthYearFormat)
            } else {
                ym.format(shortMonthFormat)
            }
            AnalyticsTrendBucket(
                id = "m-$ym",
                shortLabel = shortLabel,
                fullLabel = ym.format(fullMonthFormat),
                income = income,
                expense = expense,
                targetMonth = ym,
            )
        }
    }

    return when (range) {
        AnalyticsTrendRange.OneMonth -> {
            val (start, end) = reportingMonthRange(anchorMonth)
            buildWeeklyBuckets(start, end)
        }
        AnalyticsTrendRange.TwoMonths,
        AnalyticsTrendRange.ThreeMonths,
        AnalyticsTrendRange.SixMonths,
        AnalyticsTrendRange.OneYear,
        AnalyticsTrendRange.TwoYears,
        -> {
            val count = range.monthsCount!!.toLong()
            val months = ((count - 1L) downTo 0L).map { anchorMonth.minusMonths(it) }
            buildMonthlyBuckets(months)
        }
        AnalyticsTrendRange.AllTime -> {
            val minMonth = activityBounds?.first ?: daily.firstOrNull()?.let { reportingMonth(it.key) } ?: currentMonth
            val maxMonth = maxOf(activityBounds?.second ?: daily.lastOrNull()?.let { reportingMonth(it.key) } ?: currentMonth, anchorMonth)
            val monthsCount = ChronoUnit.MONTHS.between(minMonth, maxMonth).toInt() + 1
            val months = (0 until monthsCount).map { minMonth.plusMonths(it.toLong()) }
            buildMonthlyBuckets(months)
        }
        AnalyticsTrendRange.Custom -> {
            val start = minOf(customStartDate, customEndDate)
            val end = maxOf(customStartDate, customEndDate)
            val daySpan = ChronoUnit.DAYS.between(start, end) + 1L
            when {
                daySpan <= 14L -> {
                    val sameMonth = YearMonth.from(start) == YearMonth.from(end)
                    (0L until daySpan).map { offset ->
                        val date = start.plusDays(offset)
                        val (income, expense) = totals(date, date)
                        AnalyticsTrendBucket(
                            id = "d-$date",
                            shortLabel = if (sameMonth) date.format(dayNumberFormat) else date.format(shortDayFormat),
                            fullLabel = date.format(fullDayFormat),
                            income = income,
                            expense = expense,
                        )
                    }
                }
                daySpan <= 45L -> buildWeeklyBuckets(start, end)
                else -> {
                    val startYm = reportingMonth(start)
                    val endYm = reportingMonth(end)
                    val monthsCount = ChronoUnit.MONTHS.between(startYm, endYm).toInt() + 1
                    val months = (0 until monthsCount).map { startYm.plusMonths(it.toLong()) }
                    buildMonthlyBuckets(months, restrictStart = start, restrictEnd = end)
                }
            }
        }
    }
}
