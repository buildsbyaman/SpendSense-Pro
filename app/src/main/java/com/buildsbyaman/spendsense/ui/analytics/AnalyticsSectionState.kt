package com.buildsbyaman.spendsense.ui.analytics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.buildsbyaman.spendsense.finance.AnalyticsFlowType
import com.buildsbyaman.spendsense.finance.AnalyticsScope
import com.buildsbyaman.spendsense.finance.AnalyticsTrendChartStyle
import com.buildsbyaman.spendsense.finance.AnalyticsTrendRange
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

internal enum class CustomRangePickerTarget { Start, End }

@Stable
internal class AnalyticsSectionState(
    initialScope: AnalyticsScope,
    initialYear: Int,
    initialMonthValue: Int,
    initialFlowType: AnalyticsFlowType,
    initialTrendRange: AnalyticsTrendRange,
    initialTrendChartStyle: AnalyticsTrendChartStyle,
    initialCustomStartEpochDay: Long,
    initialCustomEndEpochDay: Long,
) {
    var scope by mutableStateOf(initialScope)
    var selectedYear by mutableIntStateOf(initialYear)
    var selectedMonthValue by mutableIntStateOf(initialMonthValue)
    var flowType by mutableStateOf(initialFlowType)
    var selectedWalletIds by mutableStateOf<List<Long>>(emptyList())
    var selectedChartCategory by mutableStateOf<String?>(null)
    var filterDialogOpen by mutableStateOf(false)

    var trendRange by mutableStateOf(initialTrendRange)
    var trendChartStyle by mutableStateOf(initialTrendChartStyle)
    var customStartEpochDay by mutableLongStateOf(initialCustomStartEpochDay)
    var customEndEpochDay by mutableLongStateOf(initialCustomEndEpochDay)
    var customPickerTarget by mutableStateOf<CustomRangePickerTarget?>(null)
    var inspectedBucketId by mutableStateOf<String?>(null)

    val selectedMonth: YearMonth
        get() = YearMonth.of(selectedYear, selectedMonthValue)

    val customStartDate: LocalDate
        get() = LocalDate.ofEpochDay(customStartEpochDay)

    val customEndDate: LocalDate
        get() = LocalDate.ofEpochDay(customEndEpochDay)

    val hasBackAction: Boolean
        get() = customPickerTarget != null || filterDialogOpen || selectedChartCategory != null

    fun handleBack() {
        when {
            customPickerTarget != null -> customPickerTarget = null
            filterDialogOpen -> filterDialogOpen = false
            selectedChartCategory != null -> selectedChartCategory = null
        }
    }

    fun selectMonth(target: YearMonth) {
        selectedYear = target.year
        selectedMonthValue = target.monthValue
        selectedChartCategory = null
    }

    fun clearFilters() {
        selectedWalletIds = emptyList()
        selectedChartCategory = null
    }
}

@Composable
internal fun rememberAnalyticsSectionState(
    month: YearMonth,
    zone: ZoneId,
    initialScope: AnalyticsScope = AnalyticsScope.ByMonth,
    initialFlowType: AnalyticsFlowType = AnalyticsFlowType.Expenses,
    initialTrendRange: AnalyticsTrendRange = AnalyticsTrendRange.OneMonth,
    initialTrendChartStyle: AnalyticsTrendChartStyle = AnalyticsTrendChartStyle.Line,
): AnalyticsSectionState {
    val today = remember(zone, month) { LocalDate.now(zone) }
    val state = rememberSaveable(
        saver = androidx.compose.runtime.saveable.listSaver(
            save = { s ->
                listOf(
                    s.scope.name,
                    s.selectedYear,
                    s.selectedMonthValue,
                    s.flowType.name,
                    s.selectedWalletIds,
                    s.selectedChartCategory,
                    s.filterDialogOpen,
                    s.trendRange.name,
                    s.trendChartStyle.name,
                    s.customStartEpochDay,
                    s.customEndEpochDay,
                    s.inspectedBucketId,
                )
            },
            restore = { saved ->
                AnalyticsSectionState(
                    initialScope = AnalyticsScope.valueOf(saved[0] as String),
                    initialYear = saved[1] as Int,
                    initialMonthValue = saved[2] as Int,
                    initialFlowType = AnalyticsFlowType.valueOf(saved[3] as String),
                    initialTrendRange = AnalyticsTrendRange.valueOf(saved[7] as String),
                    initialTrendChartStyle = AnalyticsTrendChartStyle.valueOf(saved[8] as String),
                    initialCustomStartEpochDay = saved[9] as Long,
                    initialCustomEndEpochDay = saved[10] as Long,
                ).apply {
                    @Suppress("UNCHECKED_CAST")
                    selectedWalletIds = saved[4] as List<Long>
                    selectedChartCategory = saved[5] as String?
                    filterDialogOpen = saved[6] as Boolean
                    inspectedBucketId = saved[11] as String?
                }
            },
        ),
    ) {
        AnalyticsSectionState(
            initialScope = initialScope,
            initialYear = month.year,
            initialMonthValue = month.monthValue,
            initialFlowType = initialFlowType,
            initialTrendRange = initialTrendRange,
            initialTrendChartStyle = initialTrendChartStyle,
            initialCustomStartEpochDay = today.minusMonths(2).withDayOfMonth(1).toEpochDay(),
            initialCustomEndEpochDay = today.toEpochDay(),
        )
    }
    return state
}
