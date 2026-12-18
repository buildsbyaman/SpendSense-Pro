package com.buildsbyaman.spendsense.ui.backup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.finance.ExportColumn
import com.buildsbyaman.spendsense.finance.ExportDatePreset
import com.buildsbyaman.spendsense.finance.ExportPreviewData
import com.buildsbyaman.spendsense.finance.ExportRequest
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardNegative
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun BackupSummaryCard(
    ledger: Ledger,
    request: ExportRequest,
    preview: ExportPreviewData,
    suggestedFileName: String,
    anySectionSelected: Boolean,
    validColumnsSelected: Boolean,
    hasExportableContent: Boolean,
    exporting: Boolean,
) {
    val isReady = !exporting && anySectionSelected && validColumnsSelected && hasExportableContent
    val statusLabel = when {
        exporting -> "Saving backup…"
        !anySectionSelected || !validColumnsSelected -> "Action needed"
        !hasExportableContent -> "Nothing to export"
        else -> "Ready to export"
    }
    val statusColor = when {
        exporting -> DashboardMuted
        isReady -> DashboardMuted
        else -> DashboardDanger
    }
    val parts = buildList {
        if (request.includeTransactions) {
            val count = preview.transactionCount
            add("$count ${if (count == 1L) "transaction" else "transactions"}")
        }
        if (request.includeWallets) {
            val count = preview.matchingWallets.size
            add("$count ${if (count == 1) "wallet" else "wallets"}")
        }
        if (request.includeCategoriesAndPlans && isEmpty()) {
            add("Categories & plans")
        }
        if (request.includePreferences && isEmpty()) {
            add("Settings & profile")
        }
        if (request.includeSummary && isEmpty()) {
            add("Summary")
        }
    }
    val extraDetails = buildList {
        if (request.includeCategoriesAndPlans) {
            if (ledger.customCategories.isNotEmpty()) {
                val n = ledger.customCategories.size
                add("$n custom ${if (n == 1) "category" else "categories"}")
            }
            if (ledger.budgets.isNotEmpty()) {
                val n = ledger.budgets.size
                add("$n ${if (n == 1) "budget" else "budgets"}")
            }
            if (ledger.subscriptions.isNotEmpty()) {
                val n = ledger.subscriptions.size
                add("$n ${if (n == 1) "subscription" else "subscriptions"}")
            }
            if (ledger.categoryOrders.any { it.value.isNotEmpty() }) {
                add("Category order")
            }
        }
        if (request.includePreferences) {
            add("Settings & profile")
        }
    }
    val headline = when {
        !anySectionSelected -> "Choose what to export"
        !validColumnsSelected -> "Select at least one field"
        else -> parts.joinToString(" · ")
    }
    val borderColor = if (isReady || exporting) DashboardInk.copy(alpha = 0.22f) else DashboardDanger.copy(alpha = 0.40f)

    Column(
        Modifier
            .fillMaxWidth()
            .clip(DashboardCard)
            .background(DashboardSurface)
            .border(1.dp, borderColor, DashboardCard)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(statusLabel, style = dashboardType(12, medium = true, color = statusColor))
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(DashboardInk.copy(alpha = 0.06f))
                    .border(1.dp, DashboardBorder, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            ) {
                Text(
                    request.format.label,
                    style = dashboardType(11, medium = true),
                )
            }
        }

        Text(headline, style = dashboardType(18, medium = true))

        when {
            request.includeTransactions && preview.transactionCount > 0 -> {
                Text(
                    "Income ${ledger.formatAmount(preview.totalIncome)} · Expenses ${ledger.formatAmount(preview.totalExpenses)}",
                    style = dashboardType(13, medium = true),
                )
                val secondaryMetric = buildAnnotatedString {
                    if (request.includeWallets && preview.matchingWallets.isNotEmpty()) {
                        append("Net ")
                        if (preview.netFlow < 0L) {
                            withStyle(SpanStyle(color = DashboardNegative)) {
                                append(formatSignedFlow(ledger, preview.netFlow))
                            }
                        } else {
                            append(formatSignedFlow(ledger, preview.netFlow))
                        }
                        append(" · Balance ")
                        if (preview.totalWalletBalance < 0L) {
                            withStyle(SpanStyle(color = DashboardNegative)) {
                                append(ledger.formatAmount(preview.totalWalletBalance))
                            }
                        } else {
                            append(ledger.formatAmount(preview.totalWalletBalance))
                        }
                    } else {
                        append("Net flow ")
                        if (preview.netFlow < 0L) {
                            withStyle(SpanStyle(color = DashboardNegative)) {
                                append(formatSignedFlow(ledger, preview.netFlow))
                            }
                        } else {
                            append(formatSignedFlow(ledger, preview.netFlow))
                        }
                    }
                }
                Text(secondaryMetric, style = dashboardType(12, color = DashboardMuted))
            }
            request.includeWallets && preview.matchingWallets.isNotEmpty() -> {
                Text(
                    buildAnnotatedString {
                        append("Total wallet balance ")
                        if (preview.totalWalletBalance < 0L) {
                            withStyle(SpanStyle(color = DashboardNegative)) {
                                append(ledger.formatAmount(preview.totalWalletBalance))
                            }
                        } else {
                            append(ledger.formatAmount(preview.totalWalletBalance))
                        }
                    },
                    style = dashboardType(13, medium = true),
                )
            }
            request.includeSummary && anySectionSelected && validColumnsSelected -> {
                Text(
                    "Totals for ${ledger.unit.label} · ${preview.transactionCount} tx",
                    style = dashboardType(13, medium = true),
                )
            }
            !hasExportableContent && anySectionSelected && validColumnsSelected -> {
                Text(
                    "No entries match your current date range or filters.",
                    style = dashboardType(12, color = DashboardDanger),
                )
            }
        }

        if (extraDetails.isNotEmpty() && anySectionSelected && validColumnsSelected) {
            Text(
                extraDetails.joinToString(" · "),
                style = dashboardType(12, color = DashboardMuted),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        HorizontalDivider(color = DashboardBorder)

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                "File: $suggestedFileName",
                style = dashboardType(12, color = DashboardMuted),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isReady) {
                Text(
                    if (request.includeWallets) "Wallets in this export include number endings."
                    else "This export includes the selected data.",
                    style = dashboardType(12, color = DashboardMuted),
                )
            }
        }
    }
}

@Composable
internal fun BackupSectionHeader(title: String) {
    Text(
        title,
        modifier = Modifier
            .padding(bottom = 6.dp)
            .semantics { heading() },
        style = dashboardType(14, color = DashboardMuted),
    )
}

@Composable
internal fun BackupValueRow(
    label: String,
    value: String,
    enabled: Boolean,
    valueColor: Color = DashboardMuted,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, modifier = Modifier.weight(1f), style = dashboardType(17))
        Text(
            value,
            modifier = Modifier.widthIn(max = 180.dp),
            style = dashboardType(15, color = valueColor),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        HomeIcon(HomeGlyph.Chevron, DashboardInk, Modifier.size(16.dp))
    }
}

internal fun resolvePresetDateRange(
    preset: ExportDatePreset,
    today: LocalDate,
    monthStartDay: Int,
    ledger: Ledger,
    customStartEpochDay: Long,
    customEndEpochDay: Long,
): Pair<LocalDate?, LocalDate?> = when (preset) {
    ExportDatePreset.All -> null to null
    ExportDatePreset.ThisMonth -> {
        val month = ledger.reportingMonth(today)
        val start = month.atDay(monthStartDay.coerceAtMost(month.lengthOfMonth()))
        val nextMonth = month.plusMonths(1)
        val end = nextMonth.atDay(monthStartDay.coerceAtMost(nextMonth.lengthOfMonth())).minusDays(1)
        start to end
    }
    ExportDatePreset.Last30Days -> today.minusDays(29) to today
    ExportDatePreset.Custom -> {
        val a = LocalDate.ofEpochDay(customStartEpochDay)
        val b = LocalDate.ofEpochDay(customEndEpochDay)
        if (a.isAfter(b)) b to a else a to b
    }
}

internal fun buildIncludedSummary(
    includeTransactions: Boolean,
    includeWallets: Boolean,
    includeCategoriesAndPlans: Boolean,
    includePreferences: Boolean,
    includeSummary: Boolean,
): String {
    if (includeTransactions && includeWallets && includeCategoriesAndPlans && includePreferences) {
        return if (includeSummary) "Everything" else "All data sections"
    }
    return buildList {
        if (includeTransactions) add("Transactions")
        if (includeWallets) add("Wallets")
        if (includeCategoriesAndPlans) add("Categories & plans")
        if (includePreferences) add("Settings")
        if (includeSummary) add("Summary")
    }.ifEmpty { listOf("None selected") }.joinToString(", ")
}

internal fun buildFieldsSummary(columns: Set<ExportColumn>): String = when {
    columns.isEmpty() -> "None selected"
    columns.size == ExportColumn.entries.size -> "All ${ExportColumn.entries.size} fields"
    columns.size == 1 -> columns.first().header
    else -> "${columns.size} of ${ExportColumn.entries.size} fields"
}

internal fun buildDateRangeSummary(
    preset: ExportDatePreset,
    startDate: LocalDate?,
    endDate: LocalDate?,
    formatter: DateTimeFormatter,
): String = when (preset) {
    ExportDatePreset.All -> "All dates"
    ExportDatePreset.ThisMonth -> "This month"
    ExportDatePreset.Last30Days -> "Last 30 days"
    ExportDatePreset.Custom ->
        if (startDate != null && endDate != null) {
            "${startDate.format(formatter)} – ${endDate.format(formatter)}"
        } else {
            preset.label
        }
}

internal fun buildFiltersSummary(
    types: Set<TransactionType>,
    walletIds: Set<Long>,
    wallets: List<Wallet>,
    categories: Set<String>,
    query: String,
): String {
    val parts = buildList {
        if (types.isNotEmpty()) {
            add(types.joinToString(", ") { it.name })
        }
        if (walletIds.isNotEmpty()) {
            if (walletIds.size == 1) {
                val walletName = wallets.firstOrNull { it.id in walletIds }?.name
                add(walletName ?: "1 wallet")
            } else {
                add("${walletIds.size} wallets")
            }
        }
        if (categories.isNotEmpty()) {
            if (categories.size == 1) {
                add(categories.first())
            } else {
                add("${categories.size} categories")
            }
        }
        if (query.isNotBlank()) {
            add("“${query.trim()}”")
        }
    }
    return if (parts.isEmpty()) "All entries" else parts.joinToString(" · ")
}

internal fun formatSignedFlow(ledger: Ledger, netFlow: Long): String = when {
    netFlow > 0L -> "+${ledger.formatAmount(netFlow)}"
    netFlow < 0L -> "−${ledger.formatAmount(-netFlow)}"
    else -> ledger.formatAmount(0L)
}
