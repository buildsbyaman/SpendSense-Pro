package com.buildsbyaman.spendsense.ui.backup

import android.net.Uri
import com.buildsbyaman.spendsense.ui.components.AppBackHandler as BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.demo.DemoDataSupport
import com.buildsbyaman.spendsense.finance.ExportColumn
import com.buildsbyaman.spendsense.finance.ExportDatePreset
import com.buildsbyaman.spendsense.finance.ExportFormat
import com.buildsbyaman.spendsense.finance.ExportPreviewData
import com.buildsbyaman.spendsense.finance.ExportRequest
import com.buildsbyaman.spendsense.finance.FullBackup
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.LedgerStore
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.entryCategories
import com.buildsbyaman.spendsense.finance.previewExport
import com.buildsbyaman.spendsense.notifications.ReminderSettings
import com.buildsbyaman.spendsense.platform.exportBackupPreferences
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.platform.saveLedgerExport
import com.buildsbyaman.spendsense.preferences.ProfileSettings
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.LedgerReportIndicator
import com.buildsbyaman.spendsense.ui.components.LedgerReportState
import com.buildsbyaman.spendsense.ui.components.LoadingSummarySkeleton
import com.buildsbyaman.spendsense.ui.components.NavTransitionSpringDamping
import com.buildsbyaman.spendsense.ui.components.NavTransitionSpringStiffness
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.components.StatusMessageDialog
import com.buildsbyaman.spendsense.ui.components.TransactionIconButton
import com.buildsbyaman.spendsense.ui.components.rememberLedgerReport
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ExportScreen(
    ledger: Ledger,
    modifier: Modifier = Modifier,
    profileName: String = "",
    profileSettings: ProfileSettings = ProfileSettings(),
    reminderSettings: ReminderSettings = ReminderSettings(),
    onExportSuccess: (String) -> Unit = {},
    onBack: () -> Unit,
    queryStore: LedgerStore? = null,
    dataVersion: Long = 0L,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val reducedMotion = rememberReducedMotion()
    val zone = remember { ZoneId.systemDefault() }
    val today = remember(zone) { LocalDate.now(zone) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMM yyyy") }

    val state = rememberExportScreenState(today)

    val format = ExportFormat.valueOf(state.formatName)
    val datePreset = ExportDatePreset.valueOf(state.datePresetName)
    val selectedColumns = remember(state.selectedColumnNames) {
        state.selectedColumnNames.mapNotNull { name -> ExportColumn.entries.firstOrNull { it.name == name } }.toSet()
    }
    val selectedTypes = remember(state.selectedTypeNames) {
        state.selectedTypeNames.mapNotNull { name -> TransactionType.entries.firstOrNull { it.name == name } }.toSet()
    }
    val selectedWalletIdSet = remember(state.selectedWalletIds, ledger.wallets) {
        val validIds = ledger.wallets.mapTo(mutableSetOf()) { it.id }
        state.selectedWalletIds.filterTo(mutableSetOf()) { it in validIds }
    }
    val categoriesReport = rememberLedgerReport(queryStore != null && state.activePicker == BackupPicker.Filters, queryStore, dataVersion) {
        checkNotNull(queryStore).entryCategories()
    }
    val storedCategories = (categoriesReport as? LedgerReportState.Ready)?.value.orEmpty()
    val availableCategories = remember(ledger, storedCategories, state.selectedCategories, queryStore) {
        buildList {
            TransactionType.entries.forEach { type ->
                ledger.categoryOptions(type).forEach { category ->
                    if (category !in this) add(category)
                }
            }
            if (queryStore == null) {
                ledger.transactions.forEach { entry ->
                    if (entry.category.isNotBlank() && entry.category !in this) add(entry.category)
                }
            } else {
                addAll((storedCategories + state.selectedCategories).filter { it.isNotBlank() && it !in this }.distinct())
            }
        }
    }
    val selectedCategorySet = remember(state.selectedCategories, availableCategories) {
        state.selectedCategories.filterTo(mutableSetOf()) { it in availableCategories }
    }

    val resolvedRange = remember(datePreset, today, ledger.monthStartDay, state.customStartEpochDay, state.customEndEpochDay) {
        resolvePresetDateRange(
            preset = datePreset,
            today = today,
            monthStartDay = ledger.monthStartDay,
            ledger = ledger,
            customStartEpochDay = state.customStartEpochDay,
            customEndEpochDay = state.customEndEpochDay,
        )
    }

    val request = remember(
        format,
        state.includeTransactions,
        state.includeWallets,
        state.includeCategoriesAndPlans,
        state.includePreferences,
        state.includeSummary,
        selectedColumns,
        resolvedRange,
        selectedTypes,
        selectedWalletIdSet,
        selectedCategorySet,
        state.searchQuery,
    ) {
        ExportRequest(
            format = format,
            includeTransactions = state.includeTransactions,
            includeWallets = state.includeWallets,
            includeCategoriesAndPlans = state.includeCategoriesAndPlans,
            includePreferences = state.includePreferences,
            includeSummary = state.includeSummary,
            columns = selectedColumns,
            startDate = resolvedRange.first,
            endDate = resolvedRange.second,
            types = selectedTypes,
            walletIds = selectedWalletIdSet,
            categories = selectedCategorySet,
            query = state.searchQuery,
        )
    }

    val previewReport = rememberLedgerReport(queryStore != null, queryStore, dataVersion, request, zone) {
        if (request.query.isNotBlank()) delay(180)
        checkNotNull(queryStore).previewExport(ledger, request, zone)
    }
    val preview = if (queryStore == null) {
        remember(ledger, request, zone) { ledger.previewExport(request, zone) }
    } else {
        (previewReport as? LedgerReportState.Ready)?.value
            ?: ExportPreviewData(emptyList(), emptyList(), 0, 0, 0, 0)
    }

    val hasOrganizationData = remember(ledger) {
        ledger.customCategories.isNotEmpty() ||
            ledger.hiddenCategories.isNotEmpty() ||
            ledger.categoryOrders.any { it.value.isNotEmpty() } ||
            ledger.budgets.isNotEmpty() ||
            ledger.subscriptions.isNotEmpty()
    }
    val anySectionSelected = state.includeTransactions ||
        state.includeWallets ||
        state.includeCategoriesAndPlans ||
        state.includePreferences ||
        state.includeSummary
    val validColumnsSelected = !state.includeTransactions || selectedColumns.isNotEmpty()
    val hasExportableContent = (state.includeTransactions && preview.transactionCount > 0) ||
        (state.includeWallets && preview.matchingWallets.isNotEmpty()) ||
        (state.includeCategoriesAndPlans && hasOrganizationData) ||
        state.includePreferences ||
        state.includeSummary
    val previewReady = queryStore == null || previewReport is LedgerReportState.Ready
    val canExport = !state.exporting && previewReady && anySectionSelected && validColumnsSelected && hasExportableContent

    val hasActiveCustomization = format != ExportFormat.Json ||
        !state.includeTransactions ||
        !state.includeWallets ||
        !state.includeCategoriesAndPlans ||
        !state.includePreferences ||
        !state.includeSummary ||
        selectedColumns.size != ExportColumn.entries.size ||
        datePreset != ExportDatePreset.All ||
        selectedTypes.isNotEmpty() ||
        selectedWalletIdSet.isNotEmpty() ||
        selectedCategorySet.isNotEmpty() ||
        state.searchQuery.isNotBlank()

    val suggestedFileName = remember(format, today) {
        "spendsense-export-$today.${format.extension}"
    }

    val includedSummary = remember(
        state.includeTransactions,
        state.includeWallets,
        state.includeCategoriesAndPlans,
        state.includePreferences,
        state.includeSummary,
    ) {
        buildIncludedSummary(
            includeTransactions = state.includeTransactions,
            includeWallets = state.includeWallets,
            includeCategoriesAndPlans = state.includeCategoriesAndPlans,
            includePreferences = state.includePreferences,
            includeSummary = state.includeSummary,
        )
    }

    val fieldsSummary = remember(selectedColumns) {
        buildFieldsSummary(selectedColumns)
    }

    val dateRangeSummary = remember(datePreset, resolvedRange, dateFormatter) {
        buildDateRangeSummary(datePreset, resolvedRange.first, resolvedRange.second, dateFormatter)
    }

    val filtersSummary = remember(selectedTypes, selectedWalletIdSet, selectedCategorySet, state.searchQuery, ledger.wallets) {
        buildFiltersSummary(
            types = selectedTypes,
            walletIds = selectedWalletIdSet,
            wallets = ledger.wallets,
            categories = selectedCategorySet,
            query = state.searchQuery,
        )
    }

    val latestRequest by rememberUpdatedState(request)
    val latestProfileName by rememberUpdatedState(profileName)
    val latestProfileSettings by rememberUpdatedState(profileSettings)
    val latestReminderSettings by rememberUpdatedState(reminderSettings)

    fun handleDocumentUri(uri: Uri?) {
        if (uri == null || state.exporting) return
        state.exporting = true
        val activeRequest = latestRequest
        val name = latestProfileName
        val settings = latestProfileSettings
        val reminder = latestReminderSettings
        scope.launch {
            try {
                saveLedgerExport(context, uri, ledger, activeRequest, zone, queryStore, name, settings, reminder)
                onExportSuccess("${activeRequest.format.label} export saved")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                state.errorMessage = "SpendSense Pro couldn’t save the export. Check storage access and try again."
            } finally {
                state.exporting = false
            }
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        handleDocumentUri(uri)
    }
    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        handleDocumentUri(uri)
    }

    val fullBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val fileName = state.pendingEncryptedBackup
        state.pendingEncryptedBackup = null
        state.exporting = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val file = fileName?.let { File(context.cacheDir, it) }
                    try {
                        if (uri != null) {
                            check(file?.isFile == true) { "The prepared backup expired. Create a new full backup." }
                            file.inputStream().use { input ->
                                checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { output ->
                                    input.copyTo(output)
                                }
                            }
                        }
                    } finally {
                        file?.delete()
                    }
                }
                if (uri != null) onExportSuccess("Full backup saved")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                state.errorMessage = error.message.takeIf { it == "The prepared backup expired. Create a new full backup." }
                    ?: "SpendSense Pro couldn’t save the backup. Check storage access and try again."
            } finally {
                state.exporting = false
            }
        }
    }

    if (state.showBackupPassword) {
        BackupPasswordDialog(
            creating = true,
            onDismiss = { state.showBackupPassword = false },
            onSubmit = { password ->
                state.showBackupPassword = false
                state.exporting = true
                val name = latestProfileName
                val settings = latestProfileSettings
                val reminder = latestReminderSettings
                scope.launch {
                    var file: File? = null
                    try {
                        val fileName = withContext(Dispatchers.IO) {
                            val preferences = exportBackupPreferences(context, name, settings, reminder, includeAvatar = true, fullBackup = true)
                            val snapshot = DemoDataSupport.personalLedgerSnapshot(context)
                            val backup = FullBackup.write(snapshot.ledger, preferences, snapshot.walletNumbers(), password)
                            File.createTempFile("spendsense-full-backup-", ".json", context.cacheDir).also {
                                file = it
                                it.writeText(backup)
                            }.name
                        }
                        state.pendingEncryptedBackup = fileName
                        fullBackupLauncher.launch("spendsense-full-backup-$today.json")
                        file = null
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        state.pendingEncryptedBackup = null
                        state.errorMessage = when (error.message) {
                            "The saved profile photo could not be read.",
                            "The saved personal ledger is missing.",
                            "Restart SpendSense Pro to finish recovering data before backing up.",
                            "Backup file exceeds the 16 MB size limit." -> error.message
                            "Wallet number key unavailable" ->
                                "This device can’t open the saved wallet numbers. Restore an encrypted SpendSense Pro backup or re-enter the numbers before creating a new backup."
                            "A wallet number does not match its saved ending." ->
                                "A saved wallet number doesn’t match its displayed ending. Review your wallet numbers before backing up."
                            else -> "SpendSense Pro couldn’t prepare the full backup."
                        }
                    } finally {
                        withContext(NonCancellable + Dispatchers.IO) { file?.delete() }
                        state.exporting = false
                    }
                }
            },
        )
    }

    BackHandler {
        when {
            state.activePicker != null && !state.exporting -> state.activePicker = null
            state.errorMessage != null -> state.errorMessage = null
            !state.exporting -> onBack()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DashboardCanvas),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 18.dp,
                        end = 24.dp,
                        top = 10.dp,
                        bottom = 8.dp,
                    )
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TransactionIconButton(HomeGlyph.Back, "Back", onBack, enabled = !state.exporting)
                Text(
                    "Backup.",
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = dashboardType(26, medium = true),
                )
                AnimatedVisibility(
                    visible = hasActiveCustomization,
                    enter = if (reducedMotion) EnterTransition.None else fadeIn(spring(dampingRatio = 1f, stiffness = 460f)),
                    exit = if (reducedMotion) ExitTransition.None else fadeOut(spring(dampingRatio = 1f, stiffness = 560f)),
                ) {
                    TextButton(onClick = { state.resetFilters(today) }, enabled = !state.exporting) {
                        Text("Reset", style = dashboardType(13, medium = true))
                    }
                }
            }

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .matchAppRefreshRate()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(top = 8.dp, bottom = 16.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(DashboardCard)
                        .background(DashboardSurface)
                        .border(1.dp, DashboardBorder, DashboardCard)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BackupSectionHeader("Full backup")
                    Text(
                        "Save your entire ledger, settings, profile photo, and saved account and card numbers in a password-protected file. Use this file in Restore.",
                        style = dashboardType(13, color = DashboardMuted),
                    )
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            state.showBackupPassword = true
                        },
                        enabled = !state.exporting && state.pendingEncryptedBackup == null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).matchAppRefreshRate(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = DashboardInk, contentColor = DashboardCanvas),
                    ) {
                        Text("Save full backup", style = dashboardType(15, medium = true, color = Color.Unspecified))
                    }
                }
                Spacer(Modifier.height(22.dp))
                BackupSectionHeader("Custom export")
                Spacer(Modifier.height(6.dp))
                Text(
                    when (format) {
                        ExportFormat.Json -> "Save only the selected data as a structured JSON file for use in other apps and tools."
                        ExportFormat.Csv -> "Save only the selected data as a spreadsheet file for Excel or Google Sheets."
                    },
                    style = dashboardType(13, color = DashboardMuted),
                )
                Spacer(Modifier.height(12.dp))
                if (previewReady) BackupSummaryCard(
                    ledger = ledger,
                    request = request,
                    preview = preview,
                    suggestedFileName = suggestedFileName,
                    anySectionSelected = anySectionSelected,
                    validColumnsSelected = validColumnsSelected,
                    hasExportableContent = hasExportableContent,
                    exporting = state.exporting,
                ) else LedgerReportIndicator(previewReport) {
                    LoadingSummarySkeleton(
                        "Loading export preview",
                        Modifier.background(DashboardSurface, DashboardCard)
                            .border(1.dp, DashboardBorder, DashboardCard)
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                    )
                }

                Spacer(Modifier.height(24.dp))

                BackupSectionHeader("Format & data")
                BackupValueRow(
                    label = "File format",
                    value = "${format.label} · ${format.subtitle}",
                    enabled = !state.exporting,
                    onClick = { state.activePicker = BackupPicker.Format },
                )
                BackupValueRow(
                    label = "Included data",
                    value = includedSummary,
                    enabled = !state.exporting,
                    valueColor = if (!anySectionSelected) DashboardDanger else DashboardMuted,
                    onClick = { state.activePicker = BackupPicker.Contents },
                )
                AnimatedVisibility(
                    visible = state.includeTransactions,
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
                    BackupValueRow(
                        label = "Transaction fields",
                        value = fieldsSummary,
                        enabled = !state.exporting,
                        valueColor = if (!validColumnsSelected) DashboardDanger else DashboardMuted,
                        onClick = { state.activePicker = BackupPicker.Columns },
                    )
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = DashboardBorder)
                Spacer(Modifier.height(20.dp))

                BackupSectionHeader("Scope & filters")
                BackupValueRow(
                    label = "Date range",
                    value = dateRangeSummary,
                    enabled = !state.exporting,
                    onClick = { state.activePicker = BackupPicker.DateRange },
                )
                BackupValueRow(
                    label = "Filters",
                    value = filtersSummary,
                    enabled = !state.exporting,
                    onClick = { state.activePicker = BackupPicker.Filters },
                )
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .background(DashboardCanvas)
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HorizontalDivider(color = DashboardBorder)
                val ctaLabel = when {
                    state.exporting -> "Saving file…"
                    !anySectionSelected -> "Select data to export"
                    !validColumnsSelected -> "Select at least one field"
                    !previewReady -> "Checking export data…"
                    !hasExportableContent -> "Nothing matches these filters"
                    else -> "Export ${format.label}"
                }
                TextButton(
                    onClick = {
                        focusManager.clearFocus()
                        when (format) {
                            ExportFormat.Csv -> csvLauncher.launch(suggestedFileName)
                            ExportFormat.Json -> jsonLauncher.launch(suggestedFileName)
                        }
                    },
                    enabled = canExport,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).matchAppRefreshRate(),
                    colors = ButtonDefaults.textButtonColors(contentColor = DashboardInk),
                ) {
                    Text(ctaLabel, style = dashboardType(14, medium = true, color = Color.Unspecified))
                }
            }
        }
    }

    SpendSenseDialogHost(
        targetState = state.activePicker,
        onDismissRequest = { state.activePicker = null },
    ) { picker ->
        when (picker) {
            BackupPicker.Format -> BackupFormatDialog(
                selected = format,
                onDismiss = { state.activePicker = null },
                onSelect = { chosen ->
                    state.formatName = chosen.name
                    state.activePicker = null
                },
            )
            BackupPicker.Contents -> BackupContentsDialog(
                ledger = ledger,
                includeTransactions = state.includeTransactions,
                includeWallets = state.includeWallets,
                includeCategoriesAndPlans = state.includeCategoriesAndPlans,
                includePreferences = state.includePreferences,
                includeSummary = state.includeSummary,
                matchingTransactionsCount = preview.transactionCount,
                matchingWalletsCount = preview.matchingWallets.size,
                onDismiss = { state.activePicker = null },
                onConfirm = { tx, wallets, org, prefs, summary ->
                    state.includeTransactions = tx
                    state.includeWallets = wallets
                    state.includeCategoriesAndPlans = org
                    state.includePreferences = prefs
                    state.includeSummary = summary
                    state.activePicker = null
                },
            )
            BackupPicker.Columns -> BackupColumnsDialog(
                selectedColumns = selectedColumns,
                onDismiss = { state.activePicker = null },
                onConfirm = { columns ->
                    state.selectedColumnNames = ExportColumn.entries.filter { it in columns }.map { it.name }
                    state.activePicker = null
                },
            )
            BackupPicker.DateRange -> BackupDateRangeDialog(
                ledger = ledger,
                today = today,
                dateFormatter = dateFormatter,
                initialPreset = datePreset,
                initialCustomStartEpochDay = state.customStartEpochDay,
                initialCustomEndEpochDay = state.customEndEpochDay,
                onDismiss = { state.activePicker = null },
                onConfirm = { preset, startEpoch, endEpoch ->
                    state.datePresetName = preset.name
                    state.customStartEpochDay = startEpoch
                    state.customEndEpochDay = endEpoch
                    state.activePicker = null
                },
            )
            BackupPicker.Filters -> BackupFiltersDialog(
                ledger = ledger,
                request = request,
                zone = zone,
                availableCategories = availableCategories,
                categoriesLoading = queryStore != null && categoriesReport == LedgerReportState.Loading,
                queryStore = queryStore,
                dataVersion = dataVersion,
                initialTypes = selectedTypes,
                initialWalletIds = selectedWalletIdSet,
                initialCategories = selectedCategorySet,
                initialQuery = state.searchQuery,
                onDismiss = { state.activePicker = null },
                onConfirm = { types, walletIds, categories, query ->
                    state.selectedTypeNames = TransactionType.entries.filter { it in types }.map { it.name }
                    state.selectedWalletIds = walletIds.toList()
                    state.selectedCategories = categories.toList()
                    state.searchQuery = query
                    state.activePicker = null
                },
            )
        }
    }

    SpendSenseDialogHost(
        targetState = state.errorMessage,
        onDismissRequest = { state.errorMessage = null },
    ) { error ->
        StatusMessageDialog(
            title = "Couldn’t save file",
            glyph = HomeGlyph.Download,
            message = error,
            onDismiss = { state.errorMessage = null },
        )
    }
}
