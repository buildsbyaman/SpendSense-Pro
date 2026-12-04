package com.buildsbyaman.spendsense.ui.subscriptions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Subscription
import com.buildsbyaman.spendsense.finance.SubscriptionCycle
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import java.time.LocalDate
import java.time.YearMonth

internal enum class SubscriptionViewScope(val label: String, val glyph: HomeGlyph) {
    Monthly("By month", HomeGlyph.Calendar),
    Global("All subscriptions", HomeGlyph.Subscriptions),
}

internal enum class SubscriptionPeriodFilter(val label: String) {
    All("All"),
    Upcoming("Upcoming"),
    Billed("Billed"),
}

internal enum class SubscriptionLifecycleStatus(val label: String) {
    Active("Active"),
    Paused("Paused"),
    Ended("Ended"),
}

internal data class SubscriptionEditorTarget(
    val existing: Subscription?,
    val defaultStartDate: LocalDate?,
)

@androidx.compose.runtime.Stable
internal class SubscriptionsSectionState(
    initialScope: SubscriptionViewScope = SubscriptionViewScope.Monthly,
    initialYear: Int,
    initialMonthValue: Int,
) {
    var scope by mutableStateOf(initialScope)
    var selectedYear by mutableIntStateOf(initialYear)
    var selectedMonthValue by mutableIntStateOf(initialMonthValue)
    var cycleFilter by mutableStateOf<SubscriptionCycle?>(null)
    var periodFilter by mutableStateOf(SubscriptionPeriodFilter.All)
    var lifecycleFilter by mutableStateOf<SubscriptionLifecycleStatus?>(null)

    var filterDialogOpen by mutableStateOf(false)
    var expandedSubscriptionId by mutableStateOf<Long?>(null)
    var editorTarget by mutableStateOf<SubscriptionEditorTarget?>(null)
    var pendingDelete by mutableStateOf<Subscription?>(null)

    val selectedMonth: YearMonth
        get() = YearMonth.of(selectedYear, selectedMonthValue)

    val activeFilterCount: Int
        get() {
            var count = 0
            if (cycleFilter != null) count++
            if (scope == SubscriptionViewScope.Monthly && periodFilter != SubscriptionPeriodFilter.All) count++
            if (scope == SubscriptionViewScope.Global && lifecycleFilter != null) count++
            return count
        }

    val hasBackAction: Boolean
        get() = filterDialogOpen || editorTarget != null || pendingDelete != null || expandedSubscriptionId != null

    fun handleBack(saving: Boolean) {
        when {
            pendingDelete != null -> if (!saving) pendingDelete = null
            editorTarget != null -> if (!saving) editorTarget = null
            filterDialogOpen -> filterDialogOpen = false
            expandedSubscriptionId != null -> expandedSubscriptionId = null
        }
    }

    fun selectMonth(target: YearMonth) {
        selectedYear = target.year
        selectedMonthValue = target.monthValue
        expandedSubscriptionId = null
    }

    fun clearFilters() {
        cycleFilter = null
        periodFilter = SubscriptionPeriodFilter.All
        lifecycleFilter = null
    }

    fun openAddDialog(ledger: Ledger, currentMonth: YearMonth, today: LocalDate) {
        expandedSubscriptionId = null
        val (periodStart, _) = ledger.reportingMonthRange(selectedMonth)
        val defaultStart = if (scope == SubscriptionViewScope.Monthly && selectedMonth != currentMonth) {
            periodStart
        } else {
            today
        }
        editorTarget = SubscriptionEditorTarget(
            existing = null,
            defaultStartDate = defaultStart,
        )
    }
}

@Composable
internal fun rememberSubscriptionsSectionState(month: YearMonth): SubscriptionsSectionState = rememberSaveable(
    saver = androidx.compose.runtime.saveable.listSaver(
        save = { s ->
            listOf(
                s.scope.name,
                s.selectedYear,
                s.selectedMonthValue,
                s.cycleFilter?.name,
                s.periodFilter.name,
                s.lifecycleFilter?.name,
                s.expandedSubscriptionId,
            )
        },
        restore = { saved ->
            SubscriptionsSectionState(
                initialScope = SubscriptionViewScope.valueOf(saved[0] as String),
                initialYear = saved[1] as Int,
                initialMonthValue = saved[2] as Int,
            ).apply {
                cycleFilter = (saved[3] as String?)?.let(SubscriptionCycle::valueOf)
                periodFilter = SubscriptionPeriodFilter.valueOf(saved[4] as String)
                lifecycleFilter = (saved[5] as String?)?.let(SubscriptionLifecycleStatus::valueOf)
                expandedSubscriptionId = saved[6] as Long?
            }
        },
    ),
) {
    SubscriptionsSectionState(
        initialYear = month.year,
        initialMonthValue = month.monthValue,
    )
}
