package com.buildsbyaman.spendsense.finance

import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal fun ExportRequest.entryQuery(ledger: Ledger, zone: ZoneId): EntryQuery {
    val reverse = startDate != null && endDate != null && startDate.isAfter(endDate)
    val start = if (reverse) endDate else startDate
    val end = if (reverse) startDate else endDate
    val text = query.trim().lowercase()
    return EntryQuery(
        fromMillis = start?.atStartOfDay(zone)?.toInstant()?.toEpochMilli(),
        untilMillis = end?.plusDays(1)?.atStartOfDay(zone)?.toInstant()?.toEpochMilli(),
        types = types,
        categories = categories,
        walletIds = walletIds,
        text = text,
        walletTextMatches = if (text.isEmpty()) emptySet() else ledger.wallets
            .filter { it.name.lowercase().contains(text) }.mapTo(mutableSetOf(), Wallet::id),
        matchTypeName = true,
        searchLocale = Locale.ROOT,
    )
}

internal suspend fun LedgerStore.previewExport(
    ledger: Ledger,
    request: ExportRequest,
    zone: ZoneId,
): ExportPreviewData {
    val groups = entryGroups(request.entryQuery(ledger, zone))
    val income = groups.filter { it.type == TransactionType.Income }.sumOf(EntryGroup::amount)
    val expenses = groups.filter { it.type == TransactionType.Expense }.sumOf(EntryGroup::amount)
    val wallets = ledger.wallets.filter { request.walletIds.isEmpty() || it.id in request.walletIds }
    return ExportPreviewData(
        matchingTransactions = emptyList(),
        matchingWallets = wallets,
        totalIncome = income,
        totalExpenses = expenses,
        netFlow = income - expenses,
        totalWalletBalance = wallets.sumOf(Wallet::balance),
        transactionCount = groups.sumOf(EntryGroup::count),
    )
}

internal suspend fun LedgerStore.writeExport(
    ledger: Ledger,
    output: Appendable,
    request: ExportRequest,
    zone: ZoneId,
    preferences: BackupAppPreferences?,
) = withContext(Dispatchers.IO) {
    val summary = if (request.includeSummary) previewExport(ledger, request, zone)
    else ExportPreviewData(emptyList(), ledger.wallets.filter { request.walletIds.isEmpty() || it.id in request.walletIds }, 0, 0, 0, 0)
    if (request.includeTransactions) {
        val exportScope = currentCoroutineContext()
        withEntryRows(request.entryQuery(ledger, zone)) { rows ->
            ledger.writeExport(output, request, zone, preferences = preferences,
                dataPreview = summary, transactionRows = rows.onEach { exportScope.ensureActive() })
        }
    } else {
        ledger.writeExport(output, request, zone, preferences = preferences, dataPreview = summary)
    }
}
