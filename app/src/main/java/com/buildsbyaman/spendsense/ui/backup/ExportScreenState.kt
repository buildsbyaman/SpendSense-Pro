package com.buildsbyaman.spendsense.ui.backup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.buildsbyaman.spendsense.finance.ExportColumn
import com.buildsbyaman.spendsense.finance.ExportDatePreset
import com.buildsbyaman.spendsense.finance.ExportFormat
import java.time.LocalDate

internal enum class BackupPicker { Format, Contents, Columns, DateRange, Filters }

@Stable
internal class ExportScreenState(
    formatNameState: MutableState<String>,
    includeTransactionsState: MutableState<Boolean>,
    includeWalletsState: MutableState<Boolean>,
    includeCategoriesAndPlansState: MutableState<Boolean>,
    includePreferencesState: MutableState<Boolean>,
    includeSummaryState: MutableState<Boolean>,
    selectedColumnNamesState: MutableState<List<String>>,
    datePresetNameState: MutableState<String>,
    customStartEpochDayState: MutableState<Long>,
    customEndEpochDayState: MutableState<Long>,
    selectedTypeNamesState: MutableState<List<String>>,
    selectedWalletIdsState: MutableState<List<Long>>,
    selectedCategoriesState: MutableState<List<String>>,
    searchQueryState: MutableState<String>,
    activePickerState: MutableState<BackupPicker?>,
    exportingState: MutableState<Boolean>,
    showBackupPasswordState: MutableState<Boolean>,
    pendingEncryptedBackupState: MutableState<String?>,
    errorMessageState: MutableState<String?>,
) {
    var formatName by formatNameState
    var includeTransactions by includeTransactionsState
    var includeWallets by includeWalletsState
    var includeCategoriesAndPlans by includeCategoriesAndPlansState
    var includePreferences by includePreferencesState
    var includeSummary by includeSummaryState
    var selectedColumnNames by selectedColumnNamesState
    var datePresetName by datePresetNameState
    var customStartEpochDay by customStartEpochDayState
    var customEndEpochDay by customEndEpochDayState
    var selectedTypeNames by selectedTypeNamesState
    var selectedWalletIds by selectedWalletIdsState
    var selectedCategories by selectedCategoriesState
    var searchQuery by searchQueryState
    var activePicker by activePickerState
    var exporting by exportingState
    var showBackupPassword by showBackupPasswordState
    var pendingEncryptedBackup by pendingEncryptedBackupState
    var errorMessage by errorMessageState

    fun resetFilters(today: LocalDate) {
        formatName = ExportFormat.Json.name
        includeTransactions = true
        includeWallets = true
        includeCategoriesAndPlans = true
        includePreferences = true
        includeSummary = true
        selectedColumnNames = ExportColumn.entries.map { it.name }
        datePresetName = ExportDatePreset.All.name
        customStartEpochDay = today.minusDays(29).toEpochDay()
        customEndEpochDay = today.toEpochDay()
        selectedTypeNames = emptyList()
        selectedWalletIds = emptyList()
        selectedCategories = emptyList()
        searchQuery = ""
    }
}

@Composable
internal fun rememberExportScreenState(today: LocalDate): ExportScreenState {
    val formatNameState = rememberSaveable { mutableStateOf(ExportFormat.Json.name) }
    val includeTransactionsState = rememberSaveable { mutableStateOf(true) }
    val includeWalletsState = rememberSaveable { mutableStateOf(true) }
    val includeCategoriesAndPlansState = rememberSaveable { mutableStateOf(true) }
    val includePreferencesState = rememberSaveable { mutableStateOf(true) }
    val includeSummaryState = rememberSaveable { mutableStateOf(true) }
    val selectedColumnNamesState = rememberSaveable { mutableStateOf(ExportColumn.entries.map { it.name }) }
    val datePresetNameState = rememberSaveable { mutableStateOf(ExportDatePreset.All.name) }
    val customStartEpochDayState = rememberSaveable { mutableLongStateOf(today.minusDays(29).toEpochDay()) }
    val customEndEpochDayState = rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val selectedTypeNamesState = rememberSaveable { mutableStateOf(emptyList<String>()) }
    val selectedWalletIdsState = rememberSaveable { mutableStateOf(emptyList<Long>()) }
    val selectedCategoriesState = rememberSaveable { mutableStateOf(emptyList<String>()) }
    val searchQueryState = rememberSaveable { mutableStateOf("") }
    val activePickerState = rememberSaveable { mutableStateOf<BackupPicker?>(null) }
    val exportingState = remember { mutableStateOf(false) }
    val showBackupPasswordState = remember { mutableStateOf(false) }
    val pendingEncryptedBackupState = rememberSaveable { mutableStateOf<String?>(null) }
    val errorMessageState = remember { mutableStateOf<String?>(null) }

    return remember {
        ExportScreenState(
            formatNameState = formatNameState,
            includeTransactionsState = includeTransactionsState,
            includeWalletsState = includeWalletsState,
            includeCategoriesAndPlansState = includeCategoriesAndPlansState,
            includePreferencesState = includePreferencesState,
            includeSummaryState = includeSummaryState,
            selectedColumnNamesState = selectedColumnNamesState,
            datePresetNameState = datePresetNameState,
            customStartEpochDayState = customStartEpochDayState,
            customEndEpochDayState = customEndEpochDayState,
            selectedTypeNamesState = selectedTypeNamesState,
            selectedWalletIdsState = selectedWalletIdsState,
            selectedCategoriesState = selectedCategoriesState,
            searchQueryState = searchQueryState,
            activePickerState = activePickerState,
            exportingState = exportingState,
            showBackupPasswordState = showBackupPasswordState,
            pendingEncryptedBackupState = pendingEncryptedBackupState,
            errorMessageState = errorMessageState,
        )
    }
}
