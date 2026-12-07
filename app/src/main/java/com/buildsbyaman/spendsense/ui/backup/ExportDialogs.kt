package com.buildsbyaman.spendsense.ui.backup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.finance.ExportColumn
import com.buildsbyaman.spendsense.finance.ExportDatePreset
import com.buildsbyaman.spendsense.finance.ExportFormat
import com.buildsbyaman.spendsense.finance.ExportRequest
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.LedgerStore
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.entryCount
import com.buildsbyaman.spendsense.finance.entryQuery
import com.buildsbyaman.spendsense.finance.previewExport
import com.buildsbyaman.spendsense.ui.components.DialogActionRow
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.LedgerDatePickerDialog
import com.buildsbyaman.spendsense.ui.components.LedgerReportState
import com.buildsbyaman.spendsense.ui.components.LoadingLine
import com.buildsbyaman.spendsense.ui.components.NavTransitionSpringDamping
import com.buildsbyaman.spendsense.ui.components.NavTransitionSpringStiffness
import com.buildsbyaman.spendsense.ui.components.SelectableOptionCard
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialog
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.components.SpendSenseSwitch
import com.buildsbyaman.spendsense.ui.components.rememberLedgerReport
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardOrange
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

private enum class EditingDateField { Start, End }

@Composable
internal fun BackupFormatDialog(
    selected: ExportFormat,
    onDismiss: () -> Unit,
    onSelect: (ExportFormat) -> Unit,
) {
    SpendSenseDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(26.dp),
            color = DashboardCanvas,
            border = BorderStroke(1.dp, DashboardBorder),
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .background(DashboardSurface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(HomeGlyph.Download, DashboardInk, Modifier.size(20.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "File format",
                            modifier = Modifier.semantics { heading() },
                            style = dashboardType(22, medium = true),
                        )
                        Text(
                            "Choose an export format",
                            style = dashboardType(13, color = DashboardMuted),
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ExportFormat.entries.forEach { option ->
                        val description = when (option) {
                            ExportFormat.Csv -> "Spreadsheet table for Excel and Sheets"
                            ExportFormat.Json -> "Structured file for other apps and tools"
                        }
                        SelectableOptionCard(
                            title = option.label,
                            subtitle = description,
                            selected = selected == option,
                            labelPrefix = "BackupOpt",
                            onClick = { onSelect(option) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BackupContentsDialog(
    ledger: Ledger,
    includeTransactions: Boolean,
    includeWallets: Boolean,
    includeCategoriesAndPlans: Boolean,
    includePreferences: Boolean,
    includeSummary: Boolean,
    matchingTransactionsCount: Long,
    matchingWalletsCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
) {
    var draftTransactions by rememberSaveable(includeTransactions) { mutableStateOf(includeTransactions) }
    var draftWallets by rememberSaveable(includeWallets) { mutableStateOf(includeWallets) }
    var draftCategoriesAndPlans by rememberSaveable(includeCategoriesAndPlans) {
        mutableStateOf(includeCategoriesAndPlans)
    }
    var draftPreferences by rememberSaveable(includePreferences) { mutableStateOf(includePreferences) }
    var draftSummary by rememberSaveable(includeSummary) { mutableStateOf(includeSummary) }

    val orgSubtitle = remember(ledger) {
        val parts = buildList {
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
        }
        if (parts.isEmpty()) {
            "Custom icons, colors, order, budgets & subscriptions"
        } else {
            "${parts.joinToString(" · ")} · Colors & order"
        }
    }

    SpendSenseDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(26.dp),
            color = DashboardCanvas,
            border = BorderStroke(1.dp, DashboardBorder),
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .background(DashboardSurface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(HomeGlyph.Database, DashboardInk, Modifier.size(20.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Included data",
                            modifier = Modifier.semantics { heading() },
                            style = dashboardType(22, medium = true),
                        )
                        Text(
                            "Pick any combination to export",
                            style = dashboardType(13, color = DashboardMuted),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                ) {
                    BackupSwitchRow(
                        title = "Transactions",
                        subtitle = "$matchingTransactionsCount matching ${if (matchingTransactionsCount == 1L) "entry" else "entries"}",
                        checked = draftTransactions,
                        onToggle = { draftTransactions = !draftTransactions },
                    )
                    HorizontalDivider(color = DashboardBorder)
                    BackupSwitchRow(
                        title = "Wallets & order",
                        subtitle = "$matchingWalletsCount ${if (matchingWalletsCount == 1) "wallet" else "wallets"} · order, balances & card dates",
                        checked = draftWallets,
                        onToggle = { draftWallets = !draftWallets },
                    )
                    HorizontalDivider(color = DashboardBorder)
                    BackupSwitchRow(
                        title = "Categories, budgets & plans",
                        subtitle = orgSubtitle,
                        checked = draftCategoriesAndPlans,
                        onToggle = { draftCategoriesAndPlans = !draftCategoriesAndPlans },
                    )
                    HorizontalDivider(color = DashboardBorder)
                    BackupSwitchRow(
                        title = "Settings & profile",
                        subtitle = "Month start, currency rates, theme colors, wallet scroll & reminders",
                        checked = draftPreferences,
                        onToggle = { draftPreferences = !draftPreferences },
                    )
                    HorizontalDivider(color = DashboardBorder)
                    BackupSwitchRow(
                        title = "Summary totals",
                        subtitle = "Income, expenses, net flow & balance",
                        checked = draftSummary,
                        onToggle = { draftSummary = !draftSummary },
                    )
                }

                if (!draftTransactions && !draftWallets && !draftCategoriesAndPlans && !draftPreferences && !draftSummary) {
                    Text(
                        "Select at least one section to export.",
                        style = dashboardType(12, color = DashboardDanger),
                    )
                }

                DialogActionRow(
                    onCancel = onDismiss,
                    confirmLabel = "Done",
                    onConfirm = {
                        onConfirm(
                            draftTransactions,
                            draftWallets,
                            draftCategoriesAndPlans,
                            draftPreferences,
                            draftSummary,
                        )
                    },
                )
            }
        }
    }
}

@Composable
internal fun BackupColumnsDialog(
    selectedColumns: Set<ExportColumn>,
    onDismiss: () -> Unit,
    onConfirm: (Set<ExportColumn>) -> Unit,
) {
    var draftColumnNames by rememberSaveable(selectedColumns) {
        mutableStateOf(ExportColumn.entries.filter { it in selectedColumns }.map { it.name })
    }
    val draftColumns = remember(draftColumnNames) {
        draftColumnNames.mapNotNull { name -> ExportColumn.entries.firstOrNull { it.name == name } }.toSet()
    }

    SpendSenseDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(26.dp),
            color = DashboardCanvas,
            border = BorderStroke(1.dp, DashboardBorder),
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .background(DashboardSurface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(HomeGlyph.Database, DashboardInk, Modifier.size(20.dp))
                    }
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            "Transaction fields",
                            modifier = Modifier.semantics { heading() },
                            style = dashboardType(21, medium = true),
                        )
                        Text(
                            "${draftColumns.size} of ${ExportColumn.entries.size} selected",
                            style = dashboardType(13, color = if (draftColumns.isEmpty()) DashboardDanger else DashboardMuted),
                        )
                    }
                    if (draftColumns.size < ExportColumn.entries.size) {
                        Text(
                            "Select all",
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(role = Role.Button) {
                                    draftColumnNames = ExportColumn.entries.map { it.name }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            style = dashboardType(12, medium = true, color = DashboardOrange),
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExportColumn.entries.forEach { column ->
                        val active = column in draftColumns
                        ExportFilterChip(
                            label = column.header,
                            selected = active,
                            onClick = {
                                draftColumnNames = if (active) {
                                    draftColumnNames.filterNot { it == column.name }
                                } else {
                                    draftColumnNames + column.name
                                }
                            },
                        )
                    }
                }

                if (draftColumns.isEmpty()) {
                    Text(
                        "Pick at least one field to export.",
                        style = dashboardType(12, color = DashboardDanger),
                    )
                }

                DialogActionRow(
                    onCancel = onDismiss,
                    confirmLabel = "Done",
                    onConfirm = { onConfirm(draftColumns) },
                )
            }
        }
    }
}

@Composable
internal fun BackupDateRangeDialog(
    ledger: Ledger,
    today: LocalDate,
    dateFormatter: DateTimeFormatter,
    initialPreset: ExportDatePreset,
    initialCustomStartEpochDay: Long,
    initialCustomEndEpochDay: Long,
    onDismiss: () -> Unit,
    onConfirm: (ExportDatePreset, Long, Long) -> Unit,
) {
    var draftPresetName by rememberSaveable(initialPreset) { mutableStateOf(initialPreset.name) }
    var draftStartEpoch by rememberSaveable(initialCustomStartEpochDay) { mutableLongStateOf(initialCustomStartEpochDay) }
    var draftEndEpoch by rememberSaveable(initialCustomEndEpochDay) { mutableLongStateOf(initialCustomEndEpochDay) }
    var editingDate by rememberSaveable { mutableStateOf<EditingDateField?>(null) }

    val draftPreset = ExportDatePreset.valueOf(draftPresetName)
    val resolvedDraftRange = remember(draftPreset, today, ledger.monthStartDay, draftStartEpoch, draftEndEpoch) {
        resolvePresetDateRange(
            preset = draftPreset,
            today = today,
            monthStartDay = ledger.monthStartDay,
            ledger = ledger,
            customStartEpochDay = draftStartEpoch,
            customEndEpochDay = draftEndEpoch,
        )
    }
    val reducedMotion = rememberReducedMotion()

    SpendSenseDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(26.dp),
            color = DashboardCanvas,
            border = BorderStroke(1.dp, DashboardBorder),
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .background(DashboardSurface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(HomeGlyph.Calendar, DashboardInk, Modifier.size(20.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Date range",
                            modifier = Modifier.semantics { heading() },
                            style = dashboardType(22, medium = true),
                        )
                        Text(
                            "Limit transactions by date",
                            style = dashboardType(13, color = DashboardMuted),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExportDatePreset.entries.forEach { preset ->
                            val span = resolvePresetDateRange(
                                preset = preset,
                                today = today,
                                monthStartDay = ledger.monthStartDay,
                                ledger = ledger,
                                customStartEpochDay = draftStartEpoch,
                                customEndEpochDay = draftEndEpoch,
                            )
                            val subtitle = when (preset) {
                                ExportDatePreset.All -> "Every recorded transaction"
                                ExportDatePreset.ThisMonth,
                                ExportDatePreset.Last30Days,
                                ExportDatePreset.Custom ->
                                    if (span.first != null && span.second != null) {
                                        "${span.first!!.format(dateFormatter)} – ${span.second!!.format(dateFormatter)}"
                                    } else {
                                        "Pick custom start and end dates"
                                    }
                            }
                            SelectableOptionCard(
                                title = preset.label,
                                subtitle = subtitle,
                                selected = draftPreset == preset,
                                labelPrefix = "BackupOpt",
                                onClick = { draftPresetName = preset.name },
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = draftPreset == ExportDatePreset.Custom,
                        enter = if (reducedMotion) {
                            EnterTransition.None
                        } else {
                            fadeIn(spring(dampingRatio = 1f, stiffness = 460f)) +
                                expandVertically(spring(dampingRatio = NavTransitionSpringDamping, stiffness = NavTransitionSpringStiffness))
                        },
                        exit = if (reducedMotion) {
                            ExitTransition.None
                        } else {
                            fadeOut(spring(dampingRatio = 1f, stiffness = 560f)) +
                                shrinkVertically(spring(dampingRatio = NavTransitionSpringDamping, stiffness = NavTransitionSpringStiffness))
                        },
                    ) {
                        val startDisplay = (resolvedDraftRange.first ?: today).format(dateFormatter)
                        val endDisplay = (resolvedDraftRange.second ?: today).format(dateFormatter)
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ExportDateBox(
                                label = "From",
                                value = startDisplay,
                                modifier = Modifier.weight(1f),
                                onClick = { editingDate = EditingDateField.Start },
                            )
                            ExportDateBox(
                                label = "To",
                                value = endDisplay,
                                modifier = Modifier.weight(1f),
                                onClick = { editingDate = EditingDateField.End },
                            )
                        }
                    }
                }

                DialogActionRow(
                    onCancel = onDismiss,
                    confirmLabel = "Done",
                    onConfirm = { onConfirm(draftPreset, draftStartEpoch, draftEndEpoch) },
                )
            }
        }
    }

    SpendSenseDialogHost(
        targetState = editingDate,
        onDismissRequest = { editingDate = null },
    ) { targetField ->
        val initialDate = when (targetField) {
            EditingDateField.Start -> resolvedDraftRange.first ?: today.minusDays(29)
            EditingDateField.End -> resolvedDraftRange.second ?: today
        }
        LedgerDatePickerDialog(
            chosenDate = initialDate,
            onDismiss = { editingDate = null },
            onSelect = { picked ->
                val pickedEpoch = picked.toEpochDay()
                when (targetField) {
                    EditingDateField.Start -> {
                        draftStartEpoch = pickedEpoch
                        if (pickedEpoch > draftEndEpoch) {
                            draftEndEpoch = pickedEpoch
                        }
                    }
                    EditingDateField.End -> {
                        draftEndEpoch = pickedEpoch
                        if (pickedEpoch < draftStartEpoch) {
                            draftStartEpoch = pickedEpoch
                        }
                    }
                }
                editingDate = null
            },
        )
    }
}

@Composable
internal fun BackupFiltersDialog(
    ledger: Ledger,
    request: ExportRequest,
    zone: ZoneId,
    availableCategories: List<String>,
    categoriesLoading: Boolean,
    queryStore: LedgerStore?,
    dataVersion: Long,
    initialTypes: Set<TransactionType>,
    initialWalletIds: Set<Long>,
    initialCategories: Set<String>,
    initialQuery: String,
    onDismiss: () -> Unit,
    onConfirm: (Set<TransactionType>, Set<Long>, Set<String>, String) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var draftTypeNames by rememberSaveable(initialTypes) {
        mutableStateOf(initialTypes.map { it.name })
    }
    var draftWalletIds by rememberSaveable(initialWalletIds) {
        mutableStateOf(initialWalletIds.toList())
    }
    var draftCategories by rememberSaveable(initialCategories) {
        mutableStateOf(initialCategories.toList())
    }
    var draftQuery by rememberSaveable(initialQuery) { mutableStateOf(initialQuery) }

    val draftTypes = remember(draftTypeNames) {
        draftTypeNames.mapNotNull { name -> TransactionType.entries.firstOrNull { it.name == name } }.toSet()
    }
    val draftWalletIdSet = remember(draftWalletIds, ledger.wallets) {
        val validIds = ledger.wallets.mapTo(mutableSetOf()) { it.id }
        draftWalletIds.filterTo(mutableSetOf()) { it in validIds }
    }
    val draftCategorySet = remember(draftCategories, availableCategories) {
        draftCategories.filterTo(mutableSetOf()) { it in availableCategories }
    }

    val draftRequest = remember(request, draftTypes, draftWalletIdSet, draftCategorySet, draftQuery) {
        request.copy(types = draftTypes, walletIds = draftWalletIdSet, categories = draftCategorySet, query = draftQuery)
    }
    val countReport = rememberLedgerReport(queryStore != null, queryStore, dataVersion, draftRequest, zone) {
        delay(180)
        checkNotNull(queryStore).entryCount(draftRequest.entryQuery(ledger, zone))
    }
    val matchCount = if (queryStore == null) {
        remember(ledger, draftRequest, zone) { ledger.previewExport(draftRequest, zone).transactionCount }
    } else (countReport as? LedgerReportState.Ready)?.value

    val hasAnyFilter = draftTypes.isNotEmpty() ||
        draftWalletIdSet.isNotEmpty() ||
        draftCategorySet.isNotEmpty() ||
        draftQuery.isNotBlank()

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = DashboardInk,
        unfocusedBorderColor = DashboardBorder,
        cursorColor = DashboardInk,
        focusedLabelColor = DashboardInk,
        unfocusedLabelColor = DashboardMuted,
    )

    SpendSenseDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(26.dp),
            color = DashboardCanvas,
            border = BorderStroke(1.dp, DashboardBorder),
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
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
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            "Filters",
                            modifier = Modifier.semantics { heading() },
                            style = dashboardType(22, medium = true),
                        )
                        when {
                            matchCount != null -> Text(
                                "$matchCount matching ${if (matchCount == 1L) "transaction" else "transactions"}",
                                style = dashboardType(13, color = DashboardMuted),
                            )
                            countReport == LedgerReportState.Loading -> LoadingLine("Loading matching transaction count")
                            else -> Text("Transaction count unavailable", style = dashboardType(13, color = DashboardMuted))
                        }
                    }
                    if (hasAnyFilter) {
                        Text(
                            "Clear",
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(role = Role.Button) {
                                    draftTypeNames = emptyList()
                                    draftWalletIds = emptyList()
                                    draftCategories = emptyList()
                                    draftQuery = ""
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            style = dashboardType(12, medium = true, color = DashboardOrange),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    OutlinedTextField(
                        value = draftQuery,
                        onValueChange = { draftQuery = it.take(80) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = DashboardCard,
                        label = { Text("Keyword filter", style = dashboardType(13)) },
                        placeholder = {
                            Text("Title, category, or wallet", style = dashboardType(13, color = DashboardMuted))
                        },
                        trailingIcon = {
                            if (draftQuery.isNotEmpty()) {
                                TextButton(onClick = { draftQuery = "" }) {
                                    Text("Clear", style = dashboardType(12, medium = true))
                                }
                            }
                        },
                        textStyle = dashboardType(14, medium = true),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        colors = fieldColors,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Transaction type", style = dashboardType(13, medium = true))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ExportFilterChip(
                                label = "All",
                                selected = draftTypes.isEmpty(),
                                onClick = { draftTypeNames = emptyList() },
                            )
                            TransactionType.entries.forEach { type ->
                                val active = type in draftTypes
                                ExportFilterChip(
                                    label = type.name,
                                    selected = active,
                                    onClick = {
                                        val next = if (active) draftTypes - type else draftTypes + type
                                        draftTypeNames = if (next.size == TransactionType.entries.size) {
                                            emptyList()
                                        } else {
                                            next.map { it.name }
                                        }
                                    },
                                )
                            }
                        }
                    }

                    if (ledger.wallets.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Wallets", style = dashboardType(13, medium = true))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ExportFilterChip(
                                    label = "All wallets",
                                    selected = draftWalletIdSet.isEmpty(),
                                    onClick = { draftWalletIds = emptyList() },
                                )
                                ledger.wallets.forEach { wallet ->
                                    val active = wallet.id in draftWalletIdSet
                                    ExportFilterChip(
                                        label = wallet.name,
                                        selected = active,
                                        onClick = {
                                            val next = if (active) draftWalletIdSet - wallet.id else draftWalletIdSet + wallet.id
                                            draftWalletIds = if (next.size == ledger.wallets.size) {
                                                emptyList()
                                            } else {
                                                next.toList()
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (categoriesLoading) {
                        LoadingLine("Loading categories")
                    }
                    if (availableCategories.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Categories", style = dashboardType(13, medium = true))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ExportFilterChip(
                                    label = "All categories",
                                    selected = draftCategorySet.isEmpty(),
                                    onClick = { draftCategories = emptyList() },
                                )
                                availableCategories.forEach { category ->
                                    val active = category in draftCategorySet
                                    ExportFilterChip(
                                        label = category,
                                        selected = active,
                                        onClick = {
                                            val next = if (active) draftCategorySet - category else draftCategorySet + category
                                            draftCategories = if (next.size == availableCategories.size) {
                                                emptyList()
                                            } else {
                                                next.toList()
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                DialogActionRow(
                    onCancel = onDismiss,
                    confirmLabel = "Apply",
                    onConfirm = {
                        focusManager.clearFocus()
                        onConfirm(draftTypes, draftWalletIdSet, draftCategorySet, draftQuery)
                    },
                )
            }
        }
    }
}

@Composable
private fun BackupSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = dashboardType(15, medium = true))
            Text(subtitle, style = dashboardType(12, color = DashboardMuted))
        }
        SpendSenseSwitch(checked = checked, labelPrefix = "BackupSwitch")
    }
}

@Composable
private fun ExportFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) DashboardInk else DashboardCanvas
    val fg = if (selected) DashboardCanvas else DashboardInk
    val borderColor = if (selected) DashboardInk else DashboardBorder
    Box(
        Modifier
            .heightIn(min = 38.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, borderColor, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = dashboardType(13, medium = selected, color = fg),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ExportDateBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .clip(DashboardCard)
            .background(DashboardCanvas)
            .border(1.dp, DashboardBorder, DashboardCard)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "$label date $value" }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HomeIcon(HomeGlyph.Calendar, DashboardInk, Modifier.size(17.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = dashboardType(11, color = DashboardMuted))
            Text(value, style = dashboardType(13, medium = true), maxLines = 1)
        }
    }
}
