package com.buildsbyaman.spendsense.ui.budgets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.buildsbyaman.spendsense.finance.Budget
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import java.time.LocalDate
import java.time.YearMonth

internal enum class BudgetViewScope(val label: String, val glyph: HomeGlyph) {
    Monthly("By month", HomeGlyph.Calendar),
    Global("All budgets", HomeGlyph.Budget),
}

internal enum class BudgetScheduleFilter(val label: String) {
    All("All"),
    Monthly("Monthly"),
    Custom("Custom"),
}

internal enum class BudgetStatusFilter(val label: String) {
    All("All"),
    OverBudget("Over budget"),
    WithinLimit("Within limit"),
}

internal enum class BudgetLifecycleStatus(val label: String) {
    Active("Active"),
    Upcoming("Upcoming"),
    Ended("Ended"),
}

internal data class BudgetEditorTarget(
    val existing: Budget?,
    val defaultStartDate: LocalDate?,
    val defaultEndDate: LocalDate?,
)

@androidx.compose.runtime.Stable
internal class BudgetsSectionState(
    initialScope: BudgetViewScope = BudgetViewScope.Monthly,
    initialYear: Int,
    initialMonthValue: Int,
) {
    var scope by mutableStateOf(initialScope)
    var selectedYear by mutableIntStateOf(initialYear)
    var selectedMonthValue by mutableIntStateOf(initialMonthValue)
    var scheduleFilter by mutableStateOf(BudgetScheduleFilter.All)
    var statusFilter by mutableStateOf(BudgetStatusFilter.All)
    var lifecycleFilter by mutableStateOf<BudgetLifecycleStatus?>(null)

    var filterDialogOpen by mutableStateOf(false)
    var expandedBudgetId by mutableStateOf<Long?>(null)
    var editorTarget by mutableStateOf<BudgetEditorTarget?>(null)
    var pendingDelete by mutableStateOf<Budget?>(null)

    val selectedMonth: YearMonth
        get() = YearMonth.of(selectedYear, selectedMonthValue)

    val activeFilterCount: Int
        get() {
            var count = 0
            if (scheduleFilter != BudgetScheduleFilter.All) count++
            if (scope == BudgetViewScope.Monthly && statusFilter != BudgetStatusFilter.All) count++
            if (scope == BudgetViewScope.Global && lifecycleFilter != null) count++
            return count
        }

    val hasBackAction: Boolean
        get() = filterDialogOpen || editorTarget != null || pendingDelete != null || expandedBudgetId != null

    fun handleBack(saving: Boolean) {
        when {
            pendingDelete != null -> if (!saving) pendingDelete = null
            editorTarget != null -> if (!saving) editorTarget = null
            filterDialogOpen -> filterDialogOpen = false
            expandedBudgetId != null -> expandedBudgetId = null
        }
    }

    fun selectMonth(target: YearMonth) {
        selectedYear = target.year
        selectedMonthValue = target.monthValue
        expandedBudgetId = null
    }

    fun clearFilters() {
        scheduleFilter = BudgetScheduleFilter.All
        statusFilter = BudgetStatusFilter.All
        lifecycleFilter = null
    }

    fun openAddDialog(ledger: Ledger, currentMonth: YearMonth) {
        expandedBudgetId = null
        val (periodStart, periodEnd) = ledger.reportingMonthRange(selectedMonth)
        val (currentPeriodStart, currentPeriodEnd) = ledger.reportingMonthRange(currentMonth)
        val (start, end) = if (scope == BudgetViewScope.Monthly) {
            periodStart to periodEnd
        } else {
            currentPeriodStart to currentPeriodEnd
        }
        editorTarget = BudgetEditorTarget(
            existing = null,
            defaultStartDate = start,
            defaultEndDate = end,
        )
    }
}

@Composable
internal fun rememberBudgetsSectionState(month: YearMonth): BudgetsSectionState = rememberSaveable(
    saver = androidx.compose.runtime.saveable.listSaver(
        save = { s ->
            listOf(
                s.scope.name,
                s.selectedYear,
                s.selectedMonthValue,
                s.scheduleFilter.name,
                s.statusFilter.name,
                s.lifecycleFilter?.name,
                s.expandedBudgetId,
            )
        },
        restore = { saved ->
            BudgetsSectionState(
                initialScope = BudgetViewScope.valueOf(saved[0] as String),
                initialYear = saved[1] as Int,
                initialMonthValue = saved[2] as Int,
            ).apply {
                scheduleFilter = BudgetScheduleFilter.valueOf(saved[3] as String)
                statusFilter = BudgetStatusFilter.valueOf(saved[4] as String)
                lifecycleFilter = (saved[5] as String?)?.let(BudgetLifecycleStatus::valueOf)
                expandedBudgetId = saved[6] as Long?
            }
        },
    ),
) {
    BudgetsSectionState(
        initialYear = month.year,
        initialMonthValue = month.monthValue,
    )
}
