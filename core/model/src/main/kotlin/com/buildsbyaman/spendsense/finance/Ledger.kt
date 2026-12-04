package com.buildsbyaman.spendsense.finance

import java.math.BigDecimal
import java.math.BigInteger
import java.text.DecimalFormat
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Currency
import java.util.Locale
import java.util.TreeMap
import kotlin.math.roundToLong

enum class WalletType { Bank, Card, Digital, Cash }
enum class TransactionType { Expense, Income, Transfer }

data class Wallet(
    val id: Long = 0,
    val name: String,
    val type: WalletType,
    val openingBalance: Long,
    val balance: Long = openingBalance,
    val numberEnding: String? = null,
    val statementDay: Int? = null,
    val paymentDueDay: Int? = null
)

data class Transaction(
    val id: Long = 0,
    val title: String,
    val amount: Long,
    val type: TransactionType,
    val category: String,
    val date: Instant,
    val walletId: Long,
    val destinationId: Long? = null
)

data class CustomCategory(
    val id: Long = 0,
    val name: String,
    val type: TransactionType,
    val iconKey: String = "Categories",
    val colorArgb: Long? = null
)

data class HiddenCategory(
    val type: TransactionType,
    val name: String
)

data class Budget(
    val id: Long = 0,
    val category: String,
    val amount: Long,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val repeatsMonthly: Boolean = true,
) {
    fun overlapsPeriod(periodStart: LocalDate, periodEnd: LocalDate): Boolean =
        !startDate.isAfter(periodEnd) && (endDate == null || !endDate.isBefore(periodStart))
}

fun calculateBudgetProgress(budget: Budget, spent: Long): BudgetProgress {
    val remaining = budget.amount - spent
    val overAmount = (spent - budget.amount).coerceAtLeast(0L)
    val ratio = if (budget.amount > 0L) spent.toDouble() / budget.amount.toDouble() else 0.0
    val percent = kotlin.math.round(ratio * 100.0).toInt().coerceAtLeast(0)
    return BudgetProgress(budget, spent, remaining, overAmount, ratio.toFloat().coerceIn(0f, 1f),
        percent.coerceIn(0, 100), percent, spent > budget.amount)
}

data class BudgetProgress(
    val budget: Budget,
    val spent: Long,
    val remaining: Long,
    val overAmount: Long,
    val progressFraction: Float,
    val percentCapped: Int,
    val actualPercent: Int,
    val isOverBudget: Boolean
)

enum class SubscriptionCycle(val label: String, val shortUnit: String) {
    Weekly("Weekly", "/wk"),
    Monthly("Monthly", "/mo"),
    Quarterly("Quarterly", "/qtr"),
    Yearly("Yearly", "/yr")
}

data class Subscription(
    val id: Long = 0,
    val name: String,
    val amount: Long,
    val category: String,
    val cycle: SubscriptionCycle = SubscriptionCycle.Monthly,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val walletId: Long? = null,
    val active: Boolean = true,
) {
    fun overlapsPeriod(periodStart: LocalDate, periodEnd: LocalDate): Boolean =
        !startDate.isAfter(periodEnd) && (endDate == null || !endDate.isBefore(periodStart))

    fun billingDatesInRange(periodStart: LocalDate, periodEnd: LocalDate): List<LocalDate> {
        if (!active || !overlapsPeriod(periodStart, periodEnd)) return emptyList()
        val effectiveEnd = if (endDate != null && endDate.isBefore(periodEnd)) endDate else periodEnd
        if (effectiveEnd.isBefore(periodStart) || effectiveEnd.isBefore(startDate)) return emptyList()

        return when (cycle) {
            SubscriptionCycle.Weekly -> {
                var current = if (startDate.isBefore(periodStart)) {
                    val days = ChronoUnit.DAYS.between(startDate, periodStart)
                    startDate.plusWeeks((days + 6L) / 7L)
                } else {
                    startDate
                }
                buildList {
                    while (!current.isAfter(effectiveEnd)) {
                        if (!current.isBefore(periodStart)) add(current)
                        current = current.plusWeeks(1)
                    }
                }
            }
            SubscriptionCycle.Monthly, SubscriptionCycle.Quarterly -> {
                val stepMonths = if (cycle == SubscriptionCycle.Monthly) 1L else 3L
                val startYm = YearMonth.from(startDate)
                val anchorDay = startDate.dayOfMonth
                val startStep = if (startDate.isBefore(periodStart)) {
                    val monthsBetween = ChronoUnit.MONTHS.between(startYm, YearMonth.from(periodStart))
                    ((monthsBetween - stepMonths).coerceAtLeast(0L) / stepMonths)
                } else {
                    0L
                }
                var step = startStep
                buildList {
                    while (true) {
                        val ym = startYm.plusMonths(step * stepMonths)
                        val occurrence = ym.atDay(anchorDay.coerceAtMost(ym.lengthOfMonth()))
                        if (occurrence.isAfter(effectiveEnd)) break
                        if (!occurrence.isBefore(startDate) && !occurrence.isBefore(periodStart)) {
                            add(occurrence)
                        }
                        step++
                    }
                }
            }
            SubscriptionCycle.Yearly -> {
                val anchorDay = startDate.dayOfMonth
                val startOffset = if (startDate.isBefore(periodStart)) {
                    (periodStart.year - startDate.year - 1).coerceAtLeast(0).toLong()
                } else {
                    0L
                }
                var yearOffset = startOffset
                buildList {
                    while (true) {
                        val targetYear = startDate.year + yearOffset.toInt()
                        if (targetYear > 9999) break
                        val ym = YearMonth.of(targetYear, startDate.month)
                        val occurrence = ym.atDay(anchorDay.coerceAtMost(ym.lengthOfMonth()))
                        if (occurrence.isAfter(effectiveEnd)) break
                        if (!occurrence.isBefore(startDate) && !occurrence.isBefore(periodStart)) {
                            add(occurrence)
                        }
                        yearOffset++
                    }
                }
            }
        }
    }

    fun nextBillingDate(onOrAfter: LocalDate): LocalDate? {
        if (!active) return null
        if (endDate != null && endDate.isBefore(onOrAfter)) return null
        val anchor = maxOf(startDate, onOrAfter)
        val candidate = when (cycle) {
            SubscriptionCycle.Weekly -> {
                if (!startDate.isBefore(anchor)) {
                    startDate
                } else {
                    val days = ChronoUnit.DAYS.between(startDate, anchor)
                    startDate.plusWeeks((days + 6L) / 7L)
                }
            }
            SubscriptionCycle.Monthly, SubscriptionCycle.Quarterly -> {
                val stepMonths = if (cycle == SubscriptionCycle.Monthly) 1L else 3L
                val startYm = YearMonth.from(startDate)
                val anchorDay = startDate.dayOfMonth
                val monthsBetween = ChronoUnit.MONTHS.between(startYm, YearMonth.from(anchor)).coerceAtLeast(0L)
                var step = (monthsBetween / stepMonths)
                var resolved: LocalDate
                while (true) {
                    val ym = startYm.plusMonths(step * stepMonths)
                    val occ = ym.atDay(anchorDay.coerceAtMost(ym.lengthOfMonth()))
                    if (!occ.isBefore(anchor)) {
                        resolved = occ
                        break
                    }
                    step++
                }
                resolved
            }
            SubscriptionCycle.Yearly -> {
                val anchorDay = startDate.dayOfMonth
                var yearOffset = (anchor.year - startDate.year).coerceAtLeast(0)
                var resolved: LocalDate? = null
                while (startDate.year + yearOffset <= 9999) {
                    val ym = YearMonth.of(startDate.year + yearOffset, startDate.month)
                    val occ = ym.atDay(anchorDay.coerceAtMost(ym.lengthOfMonth()))
                    if (!occ.isBefore(anchor)) {
                        resolved = occ
                        break
                    }
                    yearOffset++
                }
                resolved
            }
        }
        return candidate?.takeIf { endDate == null || !it.isAfter(endDate) }
    }

    fun monthlyEquivalentAmount(): Long = when (cycle) {
        SubscriptionCycle.Weekly -> (amount.toDouble() * 52.0 / 12.0).roundToLong()
        SubscriptionCycle.Monthly -> amount
        SubscriptionCycle.Quarterly -> (amount.toDouble() / 3.0).roundToLong()
        SubscriptionCycle.Yearly -> (amount.toDouble() / 12.0).roundToLong()
    }
}

data class SubscriptionMonthEntry(
    val subscription: Subscription,
    val billingDates: List<LocalDate>,
    val totalAmount: Long,
)

data class CurrencyRate(
    val source: String,
    val target: String,
    val rate: String,
)

data class Ledger(
    val currencyCode: String,
    val wallets: List<Wallet>,
    val transactions: List<Transaction>,
    val monthStartDay: Int = 1,
    val currencyRates: Map<String, String> = emptyMap(),
    val currencySymbol: String? = null,
    val currencyDigits: Int? = null,
    val customCategories: List<CustomCategory> = emptyList(),
    val hiddenCategories: Set<HiddenCategory> = emptySet(),
    val categoryOrders: Map<TransactionType, List<String>> = emptyMap(),
    val budgets: List<Budget> = emptyList(),
    val subscriptions: List<Subscription> = emptyList(),
    val allCurrencyRates: List<CurrencyRate> = emptyList()
) {
    fun effectiveCurrencyRates(): List<CurrencyRate> {
        val merged = LinkedHashMap<Pair<String, String>, CurrencyRate>()
        for (entry in allCurrencyRates) {
            val source = entry.source.trim()
            val target = entry.target.trim()
            val rate = entry.rate.trim()
            if (source.isNotEmpty() && target.isNotEmpty() && rate.isNotEmpty()) {
                merged[source to target] = CurrencyRate(source, target, rate)
            }
        }
        for ((target, rate) in currencyRates) {
            val trimmedTarget = target.trim()
            val trimmedRate = rate.trim()
            if (trimmedTarget.isNotEmpty() && trimmedRate.isNotEmpty() && (currencyCode to trimmedTarget) !in merged) {
                merged[currencyCode to trimmedTarget] = CurrencyRate(currencyCode, trimmedTarget, trimmedRate)
            }
        }
        return merged.values.toList()
    }
    fun reportingMonth(date: LocalDate): YearMonth {
        val month = YearMonth.from(date)
        return if (date.dayOfMonth < monthStartDay.coerceAtMost(month.lengthOfMonth())) {
            month.minusMonths(1)
        } else month
    }

    fun reportingMonthRange(month: YearMonth): Pair<LocalDate, LocalDate> {
        val startDay = monthStartDay.coerceIn(1, month.lengthOfMonth())
        val start = month.atDay(startDay)
        val end = if (startDay == 1) {
            month.atEndOfMonth()
        } else {
            val next = month.plusMonths(1)
            next.atDay(monthStartDay.coerceIn(1, next.lengthOfMonth())).minusDays(1)
        }
        return start to end
    }

    fun budgetProgressForMonth(
        month: YearMonth,
        zone: ZoneId = ZoneId.systemDefault(),
        spending: ((Budget, LocalDate, LocalDate?) -> Long)? = null,
    ): List<BudgetProgress> {
        val (periodStart, periodEnd) = reportingMonthRange(month)
        val categoryOrder = categoryOptions(TransactionType.Expense)
            .withIndex()
            .associate { (index, name) -> name.lowercase(Locale.ROOT) to index }
        val activeBudgets = budgets
            .filter { it.overlapsPeriod(periodStart, periodEnd) }
            .sortedWith(
                compareBy<Budget> { categoryOrder[it.category.lowercase(Locale.ROOT)] ?: Int.MAX_VALUE }
                    .thenBy { it.category.lowercase(Locale.ROOT) }
            )
        if (activeBudgets.isEmpty()) return emptyList()

        val expenseTransactions = if (spending != null) emptyMap() else transactions.asSequence()
            .filter { it.type == TransactionType.Expense }
            .groupByTo(TreeMap(String.CASE_INSENSITIVE_ORDER)) { it.category.ifBlank { FallbackCategory } }

        return activeBudgets.map { budget ->
            val start = if (budget.repeatsMonthly) maxOf(budget.startDate, periodStart) else budget.startDate
            val end = if (budget.repeatsMonthly) minOf(budget.endDate ?: periodEnd, periodEnd) else budget.endDate
            val spent = spending?.invoke(budget, start, end) ?: expenseTransactions[budget.category].orEmpty()
                .asSequence()
                .filter { tx ->
                    val date = tx.date.atZone(zone).toLocalDate()
                    !date.isBefore(start) && (end == null || !date.isAfter(end))
                }
                .sumOf(Transaction::amount)
            calculateBudgetProgress(budget, spent)
        }
    }

    fun overBudgetWarningFor(
        transaction: Transaction,
        zone: ZoneId = ZoneId.systemDefault()
    ): BudgetProgress? {
        if (transaction.type != TransactionType.Expense) return null
        val txDate = transaction.date.atZone(zone).toLocalDate()
        val txMonth = reportingMonth(txDate)
        val normalizedCategory = transaction.category.ifBlank { FallbackCategory }
        return budgetProgressForMonth(txMonth, zone).firstOrNull { item ->
            item.budget.category.equals(normalizedCategory, ignoreCase = true) &&
                !txDate.isBefore(item.budget.startDate) &&
                (item.budget.endDate == null || !txDate.isAfter(item.budget.endDate)) &&
                item.isOverBudget
        }
    }

    fun subscriptionScheduleForMonth(month: YearMonth): List<SubscriptionMonthEntry> {
        if (subscriptions.isEmpty()) return emptyList()
        val (periodStart, periodEnd) = reportingMonthRange(month)
        return subscriptions
            .asSequence()
            .mapNotNull { subscription ->
                val dates = subscription.billingDatesInRange(periodStart, periodEnd)
                if (dates.isEmpty()) {
                    null
                } else {
                    SubscriptionMonthEntry(
                        subscription = subscription,
                        billingDates = dates,
                        totalAmount = subscription.amount * dates.size.toLong(),
                    )
                }
            }
            .sortedWith(
                compareBy<SubscriptionMonthEntry> { it.billingDates.first() }
                    .thenBy { it.subscription.name.lowercase(Locale.ROOT) }
            )
            .toList()
    }

    fun homeSummary(month: YearMonth, zone: ZoneId): HomeSummary {
        val recent = transactions.sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id })
        val currentMonth = recent.filter { reportingMonth(it.date.atZone(zone).toLocalDate()) == month }
        return HomeSummary(
            balance = wallets.sumOf { it.balance },
            income = currentMonth.filter { it.type == TransactionType.Income }.sumOf { it.amount },
            expenses = currentMonth.filter { it.type == TransactionType.Expense }.sumOf { it.amount },
            recent = recent.take(20)
        )
    }

    fun categoryOptions(type: TransactionType): List<String> = when (type) {
        TransactionType.Transfer -> listOf(TransferCategory)
        TransactionType.Expense, TransactionType.Income -> {
            val hidden = hiddenCategories.filter { it.type == type }.mapTo(mutableSetOf()) { it.name.lowercase(Locale.ROOT) }
            val builtIns = builtInCategories(type).filterNot {
                it != FallbackCategory && it.lowercase(Locale.ROOT) in hidden
            }
            val custom = customCategories
                .filter { it.type == type }
                .map { it.name }
            val result = linkedSetOf<String>()
            builtIns.filterNot { it == FallbackCategory }.forEach(result::add)
            custom.forEach { name ->
                if (result.none { it.equals(name, ignoreCase = true) }) {
                    result.add(name)
                }
            }
            if (FallbackCategory in builtIns) {
                result.add(FallbackCategory)
            }
            val baseList = result.toList()
            val savedOrder = categoryOrders[type].orEmpty()
            if (savedOrder.isEmpty()) {
                baseList
            } else {
                val orderIndex = savedOrder.withIndex().associate { (index, name) ->
                    name.lowercase(Locale.ROOT) to index
                }
                baseList.sortedBy { orderIndex[it.lowercase(Locale.ROOT)] ?: Int.MAX_VALUE }
            }
        }
    }

    fun categoryIconKey(name: String, type: TransactionType? = null): String? =
        customCategories.firstOrNull {
            (type == null || it.type == type) && it.name.equals(name, ignoreCase = true)
        }?.iconKey

    fun categoryColorArgb(name: String, type: TransactionType? = null): Long? =
        customCategories.firstOrNull {
            (type == null || it.type == type) && it.name.equals(name, ignoreCase = true)
        }?.colorArgb

    fun isCustomCategory(name: String, type: TransactionType): Boolean =
        customCategories.any { it.type == type && it.name.equals(name, ignoreCase = true) }

    fun hiddenBuiltInCategories(type: TransactionType): List<String> {
        val hidden = hiddenCategories.filter { it.type == type }.mapTo(mutableSetOf()) { it.name }
        return builtInCategories(type).filter { it != FallbackCategory && it in hidden }
    }

    val unit = MoneyUnit(currencyCode, currencySymbol, currencyDigits)

    fun formatAmount(amount: Long): String = unit.format(amount)

    fun amountForEditor(amount: Long): String {
        val value = BigDecimal.valueOf(amount, fractionDigits()).stripTrailingZeros()
        return (NumberFormat.getNumberInstance() as DecimalFormat).apply {
            isGroupingUsed = false
            maximumFractionDigits = fractionDigits()
        }.format(value)
    }

    fun parseAmount(text: String): Long? {
        val separator = (NumberFormat.getNumberInstance() as DecimalFormat)
            .decimalFormatSymbols.decimalSeparator
        val normalized = text.trim().replace(separator, '.')
        val amount = normalized.toBigDecimalOrNull() ?: return null
        return runCatching { amount.movePointRight(fractionDigits()).longValueExact() }.getOrNull()
            ?.takeIf { it in -MaxAmount..MaxAmount }
    }

    private fun fractionDigits() = unit.digits

    companion object {
        // Keep entered amounts within a range suitable for fixed-precision arithmetic.
        const val MaxAmount = 999_999_999_999L
        const val FallbackCategory = "Others"
        const val TransferCategory = "Transfer"

        fun builtInCategories(type: TransactionType): List<String> = when (type) {
            TransactionType.Expense -> listOf(
                "Food & drink", "Shopping", "Transport", "Bills", "Health", "Entertainment", FallbackCategory
            )
            TransactionType.Income -> listOf(
                "Salary", "Freelance", "Investments", "Gifts", FallbackCategory
            )
            TransactionType.Transfer -> listOf(TransferCategory)
        }

        fun deviceCurrency(): String = runCatching { Currency.getInstance(Locale.getDefault()).currencyCode }
            .getOrDefault("INR")
    }
}

data class HomeSummary(
    val balance: Long,
    val income: Long,
    val expenses: Long,
    val recent: List<Transaction>
)

fun calculateBalances(wallets: List<Wallet>, transactions: List<Transaction>): List<Wallet> {
    val balances = wallets.associate { it.id to it.openingBalance }.toMutableMap()
    val wideBalances = mutableMapOf<Long, BigInteger>()
    fun adjust(id: Long, amount: Long) {
        val balance = balances[id] ?: return
        val wide = wideBalances[id]
        if (wide != null) {
            wideBalances[id] = wide.add(BigInteger.valueOf(amount))
            return
        }
        try {
            balances[id] = Math.addExact(balance, amount)
        } catch (_: ArithmeticException) {
            wideBalances[id] = BigInteger.valueOf(balance).add(BigInteger.valueOf(amount))
        }
    }
    transactions.forEach { transaction ->
        when (transaction.type) {
            TransactionType.Expense -> adjust(transaction.walletId, -transaction.amount)
            TransactionType.Income -> adjust(transaction.walletId, transaction.amount)
            TransactionType.Transfer -> {
                adjust(transaction.walletId, -transaction.amount)
                transaction.destinationId?.let { adjust(it, transaction.amount) }
            }
        }
    }
    return wallets.map { wallet ->
        val exact = try {
            wideBalances[wallet.id]?.toBigDecimal()?.longValueExact() ?: balances.getValue(wallet.id)
        } catch (_: ArithmeticException) {
            throw IllegalArgumentException("A wallet balance exceeds the supported amount range.")
        }
        wallet.copy(balance = exact)
    }
}
