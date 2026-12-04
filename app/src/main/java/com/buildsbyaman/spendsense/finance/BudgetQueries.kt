package com.buildsbyaman.spendsense.finance

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal data class BudgetReport(
    val selectedMonth: List<BudgetProgress>,
    val currentMonth: List<BudgetProgress>,
    val endedByBudget: Map<Long, BudgetProgress>,
)

internal suspend fun LedgerStore.budgetReport(
    ledger: Ledger,
    selected: YearMonth,
    current: YearMonth,
    zone: ZoneId,
): BudgetReport = withContext(Dispatchers.IO) {
    if (ledger.budgets.isEmpty()) return@withContext BudgetReport(emptyList(), emptyList(), emptyMap())
    val categories = entryCategories(includeBlank = true)
    val storedNames = ledger.budgets.associate { budget ->
        budget.category to categories.filter { it.ifBlank { Ledger.FallbackCategory }.equals(budget.category, ignoreCase = true) }.toSet()
    }
    val results = mutableMapOf<Triple<String, LocalDate, LocalDate?>, Long>()
    fun spending(budget: Budget, start: LocalDate, end: LocalDate?): Long {
        ensureActive()
        val names = storedNames[budget.category].orEmpty()
        if (names.isEmpty()) return 0L
        return results.getOrPut(Triple(budget.category, start, end)) {
            sumEntryPeriod(EntryQuery(
                fromMillis = start.atStartOfDay(zone).toInstant().toEpochMilli(),
                untilMillis = end?.plusDays(1)?.atStartOfDay(zone)?.toInstant()?.toEpochMilli(),
                types = setOf(TransactionType.Expense),
                categories = names,
            )).second
        }
    }
    val monthProgress = ledger.budgetProgressForMonth(selected, zone, ::spending)
    val currentProgress = if (current == selected) monthProgress else ledger.budgetProgressForMonth(current, zone, ::spending)
    val currentStart = ledger.reportingMonthRange(current).first
    val ended = ledger.budgets.mapNotNull { budget ->
        val end = budget.endDate?.takeIf { it.isBefore(currentStart) } ?: return@mapNotNull null
        val start = if (budget.repeatsMonthly) {
            maxOf(budget.startDate, ledger.reportingMonthRange(ledger.reportingMonth(end)).first)
        } else budget.startDate
        budget.id to calculateBudgetProgress(budget, spending(budget, start, end))
    }.toMap()
    BudgetReport(monthProgress, currentProgress, ended)
}
