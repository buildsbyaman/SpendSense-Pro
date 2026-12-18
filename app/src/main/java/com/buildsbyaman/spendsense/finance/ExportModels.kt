package com.buildsbyaman.spendsense.finance

import java.time.LocalDate

internal enum class ExportFormat(
    val label: String,
    val subtitle: String,
    val extension: String,
) {
    Csv("CSV", "Spreadsheet table", "csv"),
    Json("JSON", "Structured data", "json"),
}

internal enum class ExportColumn(val header: String) {
    Date("Date"),
    Title("Title"),
    Type("Type"),
    Category("Category"),
    Amount("Amount"),
    Currency("Currency"),
    Wallet("Wallet"),
    Destination("Destination"),
}

internal enum class ExportDatePreset(val label: String) {
    All("All dates"),
    ThisMonth("This month"),
    Last30Days("Last 30 days"),
    Custom("Custom range"),
}

internal data class BackupReminderPreferences(
    val enabled: Boolean,
    val hour: Int,
    val minute: Int,
    val type: String,
    val frequency: String,
    val weeklyDay: String,
    val alertStyle: String,
    val skipIfLoggedToday: Boolean,
    val expenseCheckIn: Boolean = true,
    val budgetAlerts: Boolean = false,
    val subscriptionAlerts: Boolean = false,
    val cardBillAlerts: Boolean = false,
    val cardDueAlerts: Boolean = false,
    val cardBillDaysBefore: Int = 1,
    val cardDueDaysBefore: Int = 1,
    val subscriptionDaysBefore: Int = 1,
    val transactionReminders: List<TransactionReminder> = emptyList(),
)

internal data class BackupAppPreferences(
    val profileName: String? = null,
    val appearance: String? = null,
    val refreshRate: String? = null,
    val monthStartDay: Int? = null,
    val appLock: Boolean? = null,
    val expandWalletsOnScroll: Boolean? = null,
    val primaryColorArgb: Long? = null,
    val secondaryColorArgb: Long? = null,
    val includesThemeColors: Boolean = (primaryColorArgb != null || secondaryColorArgb != null),
    val avatarBase64: String? = null,
    val includesAvatar: Boolean = false,
    val reminder: BackupReminderPreferences? = null,
)

internal data class ExportRequest(
    val format: ExportFormat = ExportFormat.Csv,
    val includeTransactions: Boolean = true,
    val includeWallets: Boolean = false,
    val includeCategoriesAndPlans: Boolean = false,
    val includePreferences: Boolean = false,
    val includeSummary: Boolean = false,
    val columns: Set<ExportColumn> = ExportColumn.entries.toSet(),
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val types: Set<TransactionType> = emptySet(),
    val walletIds: Set<Long> = emptySet(),
    val categories: Set<String> = emptySet(),
    val query: String = "",
)

internal data class ExportPreviewData(
    val matchingTransactions: List<Transaction>,
    val matchingWallets: List<Wallet>,
    val totalIncome: Long,
    val totalExpenses: Long,
    val netFlow: Long,
    val totalWalletBalance: Long,
    val transactionCount: Long = matchingTransactions.size.toLong(),
)

internal data class RestoredBackupResult(
    val ledger: Ledger,
    val sourceLabel: String,
    val preferences: BackupAppPreferences? = null,
    val walletNumbers: Map<Long, String> = emptyMap(),
    val isLegacy: Boolean = false,
    val missingDetails: List<String> = emptyList(),
)
