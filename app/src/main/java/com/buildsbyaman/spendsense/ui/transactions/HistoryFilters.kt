package com.buildsbyaman.spendsense.ui.transactions

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import com.buildsbyaman.spendsense.finance.EntryOrder
import com.buildsbyaman.spendsense.finance.EntryQuery
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

internal data class CategorySpendTotal(
    val category: String,
    val amount: Long,
    val isOthers: Boolean = false,
)

internal enum class HistoryTypeFilter(val label: String, val type: TransactionType?) {
    All("All", null),
    Expense("Expenses", TransactionType.Expense),
    Income("Income", TransactionType.Income),
    Transfer("Transfers", TransactionType.Transfer),
}

internal enum class HistoryDateFilter(val label: String) {
    All("All time"),
    Today("Today"),
    Last7Days("Last 7 days"),
    ThisMonth("This month"),
    Last30Days("Last 30 days"),
    Last3Months("Last 3 months"),
    Custom("Custom range"),
}

internal enum class HistorySpendFilter(val label: String) {
    All("Any amount"),
    Small("Small"),
    Medium("Medium"),
    Large("Large"),
    Custom("Custom"),
}

internal enum class HistorySortOrder(val label: String) {
    NewestFirst("Newest"),
    OldestFirst("Oldest"),
    HighestAmount("Highest spend"),
    LowestAmount("Lowest spend"),
}

internal data class HistoryFilterState(
    val query: String = "",
    val type: HistoryTypeFilter = HistoryTypeFilter.All,
    val date: HistoryDateFilter = HistoryDateFilter.ThisMonth,
    val categories: Set<String> = emptySet(),
    val walletIds: Set<Long> = emptySet(),
    val spend: HistorySpendFilter = HistorySpendFilter.All,
    val minAmountInput: String = "",
    val maxAmountInput: String = "",
    val sortOrder: HistorySortOrder = HistorySortOrder.NewestFirst,
    val customStartEpochDay: Long? = null,
    val customEndEpochDay: Long? = null,
) {
    val activeCount: Int
        get() = listOf(
            query.isNotBlank(),
            type != HistoryTypeFilter.All,
            date != HistoryDateFilter.ThisMonth,
            categories.isNotEmpty(),
            walletIds.isNotEmpty(),
            spend != HistorySpendFilter.All,
            sortOrder != HistorySortOrder.NewestFirst,
            customStartEpochDay != null || customEndEpochDay != null,
        ).count { it }

    val isDefault: Boolean
        get() = activeCount == 0
}

internal val HistoryFilterStateSaver = listSaver<HistoryFilterState, Any?>(
    save = { state ->
        listOf(
            state.query,
            state.type.name,
            state.date.name,
            state.categories.toList(),
            state.walletIds.toList(),
            state.spend.name,
            state.minAmountInput,
            state.maxAmountInput,
            state.sortOrder.name,
            state.customStartEpochDay,
            state.customEndEpochDay,
        )
    },
    restore = { saved ->
        @Suppress("UNCHECKED_CAST")
        HistoryFilterState(
            query = saved[0] as String,
            type = HistoryTypeFilter.valueOf(saved[1] as String),
            date = HistoryDateFilter.valueOf(saved[2] as String),
            categories = (saved[3] as List<String>).toSet(),
            walletIds = (saved[4] as List<Long>).toSet(),
            spend = HistorySpendFilter.valueOf(saved[5] as String),
            minAmountInput = saved[6] as String,
            maxAmountInput = saved[7] as String,
            sortOrder = HistorySortOrder.valueOf(saved[8] as String),
            customStartEpochDay = saved.getOrNull(9) as? Long,
            customEndEpochDay = saved.getOrNull(10) as? Long,
        )
    },
)

internal fun resolveCustomRange(state: HistoryFilterState, today: LocalDate): Pair<LocalDate, LocalDate> {
    val start = state.customStartEpochDay?.let { LocalDate.ofEpochDay(it) } ?: today.minusDays(29)
    val end = state.customEndEpochDay?.let { LocalDate.ofEpochDay(it) } ?: today
    return if (start.isAfter(end)) end to start else start to end
}

private data class SpendBounds(
    val lowMajor: Long,
    val highMajor: Long,
    val smallMinor: Long,
    val highMinor: Long,
)

private val HighUnitCurrencies = setOf("INR", "JPY", "KRW", "IDR", "VND")

private fun spendBoundsFor(ledger: Ledger): SpendBounds {
    val unit = ledger.unit
    val factor = BigDecimal.TEN.pow(unit.digits).toLong()
    val highUnit = (ledger.currencyCode in HighUnitCurrencies) || unit.digits == 0
    val lowMajor = if (highUnit) 500L else 25L
    val highMajor = if (highUnit) 2_500L else 150L
    return SpendBounds(
        lowMajor = lowMajor,
        highMajor = highMajor,
        smallMinor = lowMajor * factor,
        highMinor = highMajor * factor,
    )
}

internal fun spendFilterLabel(spend: HistorySpendFilter, ledger: Ledger): String {
    if (spend == HistorySpendFilter.All || spend == HistorySpendFilter.Custom) return spend.label
    val (lowMajor, highMajor) = spendBoundsFor(ledger)
    val unit = ledger.unit
    val sep = if (unit.symbol.any(Char::isLetter)) " " else ""
    return when (spend) {
        HistorySpendFilter.Small -> "Under ${formatCompactMajor(lowMajor, unit.symbol, sep)}"
        HistorySpendFilter.Medium -> "${formatCompactMajor(lowMajor, unit.symbol, sep)}–${formatCompactMajor(highMajor, unit.symbol, sep)}"
        HistorySpendFilter.Large -> "Over ${formatCompactMajor(highMajor, unit.symbol, sep)}"
        else -> spend.label
    }
}

private fun formatCompactMajor(major: Long, symbol: String, sep: String): String {
    val text = if (major >= 1_000 && major % 500 == 0L) {
        val k = BigDecimal(major).divide(BigDecimal(1_000)).stripTrailingZeros().toPlainString()
        "${k}K"
    } else {
        NumberFormat.getIntegerInstance(Locale.getDefault()).format(major)
    }
    return "$symbol$sep$text"
}

internal fun applyHistoryFilters(
    transactions: List<Transaction>,
    ledger: Ledger,
    state: HistoryFilterState,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault(),
): List<Transaction> {
    val walletNames = ledger.wallets.associateBy({ it.id }) { it.name }
    val normalizedQuery = state.query.trim().lowercase(Locale.getDefault())
    val bounds = spendBoundsFor(ledger)
    val parsedMin = state.minAmountInput.takeIf { it.isNotBlank() }?.let { ledger.parseAmount(it) }?.takeIf { it >= 0L }
    val parsedMax = state.maxAmountInput.takeIf { it.isNotBlank() }?.let { ledger.parseAmount(it) }?.takeIf { it >= 0L }
    val effectiveMin = if (parsedMin != null && parsedMax != null && parsedMin > parsedMax) parsedMax else parsedMin
    val effectiveMax = if (parsedMin != null && parsedMax != null && parsedMin > parsedMax) parsedMin else parsedMax
    val currentMonth = ledger.reportingMonth(today)
    val (customStart, customEnd) = resolveCustomRange(state, today)

    val filtered = transactions.asSequence().filter { entry ->
        val matchesType = state.type.type == null || entry.type == state.type.type
        val entryDate = entry.date.atZone(zone).toLocalDate()
        val matchesDate = when (state.date) {
            HistoryDateFilter.All -> true
            HistoryDateFilter.Today -> entryDate == today
            HistoryDateFilter.Last7Days -> !entryDate.isBefore(today.minusDays(6))
            HistoryDateFilter.ThisMonth -> ledger.reportingMonth(entryDate) == currentMonth
            HistoryDateFilter.Last30Days -> !entryDate.isBefore(today.minusDays(29))
            HistoryDateFilter.Last3Months -> !entryDate.isBefore(today.minusMonths(3))
            HistoryDateFilter.Custom -> !entryDate.isBefore(customStart) && !entryDate.isAfter(customEnd)
        }
        val matchesCategory = state.categories.isEmpty() || entry.category in state.categories
        val matchesWallet = state.walletIds.isEmpty() ||
            entry.walletId in state.walletIds ||
            (entry.destinationId != null && entry.destinationId in state.walletIds)
        val matchesSpend = when (state.spend) {
            HistorySpendFilter.All -> true
            HistorySpendFilter.Small -> entry.amount <= bounds.smallMinor
            HistorySpendFilter.Medium -> entry.amount > bounds.smallMinor && entry.amount <= bounds.highMinor
            HistorySpendFilter.Large -> entry.amount > bounds.highMinor
            HistorySpendFilter.Custom -> {
                val aboveMin = effectiveMin == null || entry.amount >= effectiveMin
                val belowMax = effectiveMax == null || entry.amount <= effectiveMax
                aboveMin && belowMax
            }
        }
        val matchesQuery = normalizedQuery.isEmpty() ||
            entry.title.lowercase(Locale.getDefault()).contains(normalizedQuery) ||
            entry.category.lowercase(Locale.getDefault()).contains(normalizedQuery) ||
            walletNames[entry.walletId].orEmpty().lowercase(Locale.getDefault()).contains(normalizedQuery) ||
            walletNames[entry.destinationId].orEmpty().lowercase(Locale.getDefault()).contains(normalizedQuery)

        matchesType && matchesDate && matchesCategory && matchesWallet && matchesSpend && matchesQuery
    }

    val comparator = when (state.sortOrder) {
        HistorySortOrder.NewestFirst -> compareByDescending<Transaction> { it.date }.thenByDescending { it.id }
        HistorySortOrder.OldestFirst -> compareBy<Transaction> { it.date }.thenBy { it.id }
        HistorySortOrder.HighestAmount -> compareByDescending<Transaction> { it.amount }.thenByDescending { it.date }
        HistorySortOrder.LowestAmount -> compareBy<Transaction> { it.amount }.thenByDescending { it.date }
    }
    return filtered.sortedWith(comparator).toList()
}

internal fun historyEntryQuery(
    ledger: Ledger,
    state: HistoryFilterState,
    today: LocalDate,
    zone: ZoneId,
): EntryQuery {
    val reportingRange = ledger.reportingMonthRange(ledger.reportingMonth(today))
    val (customStart, customEnd) = resolveCustomRange(state, today)
    val start = when (state.date) {
        HistoryDateFilter.All -> null
        HistoryDateFilter.Today -> today
        HistoryDateFilter.Last7Days -> today.minusDays(6)
        HistoryDateFilter.ThisMonth -> reportingRange.first
        HistoryDateFilter.Last30Days -> today.minusDays(29)
        HistoryDateFilter.Last3Months -> today.minusMonths(3)
        HistoryDateFilter.Custom -> customStart
    }
    val end = when (state.date) {
        HistoryDateFilter.Today -> today.plusDays(1)
        HistoryDateFilter.ThisMonth -> reportingRange.second.plusDays(1)
        HistoryDateFilter.Custom -> customEnd.plusDays(1)
        else -> null
    }
    val bounds = spendBoundsFor(ledger)
    val lower = ledger.parseAmount(state.minAmountInput).takeIf { it != null && it >= 0 }
    val upper = ledger.parseAmount(state.maxAmountInput).takeIf { it != null && it >= 0 }
    val (minimumAmount, maximumAmount) = when (state.spend) {
        HistorySpendFilter.All -> null to null
        HistorySpendFilter.Small -> null to bounds.smallMinor
        HistorySpendFilter.Medium -> (bounds.smallMinor + 1) to bounds.highMinor
        HistorySpendFilter.Large -> (bounds.highMinor + 1) to null
        HistorySpendFilter.Custom -> if (lower != null && upper != null && lower > upper) upper to lower else lower to upper
    }
    val locale = Locale.getDefault()
    val query = state.query.trim().lowercase(locale)
    return EntryQuery(
        fromMillis = start?.atStartOfDay(zone)?.toInstant()?.toEpochMilli(),
        untilMillis = end?.atStartOfDay(zone)?.toInstant()?.toEpochMilli(),
        types = setOfNotNull(state.type.type),
        categories = state.categories,
        walletIds = state.walletIds,
        minimumAmount = minimumAmount,
        maximumAmount = maximumAmount,
        order = when (state.sortOrder) {
            HistorySortOrder.NewestFirst -> EntryOrder.Newest
            HistorySortOrder.OldestFirst -> EntryOrder.Oldest
            HistorySortOrder.HighestAmount -> EntryOrder.Highest
            HistorySortOrder.LowestAmount -> EntryOrder.Lowest
        },
        text = query,
        walletTextMatches = if (query.isEmpty()) emptySet() else ledger.wallets
            .filter { it.name.lowercase(locale).contains(query) }.mapTo(mutableSetOf(), Wallet::id),
        searchLocale = locale,
    )
}

internal fun topHistoryCategories(
    transactions: List<Transaction>,
    limit: Int = 3,
    allowedType: TransactionType? = TransactionType.Expense,
    includeOthers: Boolean = true,
): List<CategorySpendTotal> {
    if (limit <= 0) return emptyList()
    val sorted = transactions
        .asSequence()
        .filter { (allowedType == null || it.type == allowedType) && it.amount > 0L }
        .groupBy { it.category.ifBlank { "Others" } }
        .asSequence()
        .map { (category, entries) -> CategorySpendTotal(category, entries.sumOf { it.amount }) }
        .sortedWith(compareByDescending<CategorySpendTotal> { it.amount }.thenBy { it.category })
        .toList()

    return limitCategoryTotals(sorted, limit, includeOthers)
}

internal fun limitCategoryTotals(
    sorted: List<CategorySpendTotal>,
    limit: Int,
    includeOthers: Boolean,
): List<CategorySpendTotal> {
    if (!includeOthers || sorted.size <= limit) {
        return sorted.take(limit)
    }

    val top = sorted.take(limit)
    val othersAmount = sorted.drop(limit).sumOf { it.amount }
    if (othersAmount <= 0L) return top

    val othersLabel = if (top.any { it.category == "Others" }) "Other categories" else "Others"
    return top + CategorySpendTotal(category = othersLabel, amount = othersAmount, isOthers = true)
}

internal fun formatApproximateSpend(amount: Long, ledger: Ledger): String {
    val unit = ledger.unit
    val major = BigDecimal.valueOf(amount, unit.digits).abs()
    val symbol = unit.symbol
    val sep = if (symbol.any(Char::isLetter)) " " else ""
    val approximation = if (amount < 0L) "~ " else "~"
    val sign = if (amount < 0L) "-" else ""
    val oneThousand = BigDecimal(1_000)
    val oneMillion = BigDecimal(1_000_000)

    val formattedNumber = when {
        major >= oneMillion -> compactDecimal(major.divide(oneMillion, 1, RoundingMode.HALF_UP)) + "M"
        major >= oneThousand -> {
            val scaledThousands = major.divide(oneThousand, 1, RoundingMode.HALF_UP)
            if (scaledThousands >= oneThousand) "1M" else compactDecimal(scaledThousands) + "K"
        }
        major >= BigDecimal.ONE || unit.digits == 0 -> {
            NumberFormat.getIntegerInstance(Locale.getDefault()).format(
                major.setScale(0, RoundingMode.HALF_UP).toLong(),
            )
        }
        else -> return approximation + ledger.formatAmount(amount)
    }
    return "$approximation$sign$symbol$sep$formattedNumber"
}

private fun compactDecimal(value: BigDecimal): String {
    val stripped = value.stripTrailingZeros()
    return if (stripped.scale() <= 0) stripped.setScale(0).toPlainString() else stripped.toPlainString()
}
