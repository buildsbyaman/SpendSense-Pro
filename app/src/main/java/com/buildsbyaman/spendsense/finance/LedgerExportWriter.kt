package com.buildsbyaman.spendsense.finance

import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import org.json.JSONArray
import org.json.JSONObject

internal fun Ledger.previewExport(
    request: ExportRequest,
    zone: ZoneId = ZoneId.systemDefault(),
): ExportPreviewData {
    val walletNames = wallets.associateBy({ it.id }) { it.name }
    val normalizedQuery = request.query.trim().lowercase()
    val hasReversedRange =
        request.startDate != null &&
            request.endDate != null &&
            request.startDate.isAfter(request.endDate)
    val effectiveStart = if (hasReversedRange) request.endDate else request.startDate
    val effectiveEnd = if (hasReversedRange) request.startDate else request.endDate

    val matchingTransactions = transactions
        .asSequence()
        .filter { entry ->
            val localDate = entry.date.atZone(zone).toLocalDate()
            val matchesStart = effectiveStart == null || !localDate.isBefore(effectiveStart)
            val matchesEnd = effectiveEnd == null || !localDate.isAfter(effectiveEnd)
            val matchesType = request.types.isEmpty() || entry.type in request.types
            val matchesWallet = request.walletIds.isEmpty() ||
                entry.walletId in request.walletIds ||
                (entry.destinationId != null && entry.destinationId in request.walletIds)
            val matchesCategory = request.categories.isEmpty() || entry.category in request.categories
            val matchesQuery = normalizedQuery.isEmpty() ||
                entry.title.lowercase().contains(normalizedQuery) ||
                entry.category.lowercase().contains(normalizedQuery) ||
                entry.type.name.lowercase().contains(normalizedQuery) ||
                walletNames[entry.walletId].orEmpty().lowercase().contains(normalizedQuery) ||
                walletNames[entry.destinationId].orEmpty().lowercase().contains(normalizedQuery)
            matchesStart && matchesEnd && matchesType && matchesWallet && matchesCategory && matchesQuery
        }
        .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id })
        .toList()

    val matchingWallets = if (request.walletIds.isEmpty()) {
        wallets
    } else {
        wallets.filter { it.id in request.walletIds }
    }

    val income = matchingTransactions.asSequence().filter { it.type == TransactionType.Income }.sumOf { it.amount }
    val expenses = matchingTransactions.asSequence().filter { it.type == TransactionType.Expense }.sumOf { it.amount }
    return ExportPreviewData(
        matchingTransactions = matchingTransactions,
        matchingWallets = matchingWallets,
        totalIncome = income,
        totalExpenses = expenses,
        netFlow = income - expenses,
        totalWalletBalance = matchingWallets.sumOf { it.balance },
    )
}

internal fun Ledger.writeExport(
    output: Appendable,
    request: ExportRequest,
    zone: ZoneId = ZoneId.systemDefault(),
    exportedAt: Instant = Instant.now(),
    preferences: BackupAppPreferences? = null,
    dataPreview: ExportPreviewData? = null,
    transactionRows: Sequence<Transaction>? = null,
): ExportPreviewData {
    val preview = dataPreview ?: previewExport(request, zone)
    val rows = transactionRows ?: preview.matchingTransactions.asSequence()
    val orderedColumns = ExportColumn.entries.filter { it in request.columns }
        .ifEmpty { ExportColumn.entries }
    val walletNames = wallets.associateBy({ it.id }) { it.name }
    val digits = unit.digits

    when (request.format) {
        ExportFormat.Csv -> writeExportCsv(
            output = output,
            request = request,
            preview = preview,
            rows = rows,
            orderedColumns = orderedColumns,
            walletNames = walletNames,
            digits = digits,
            preferences = preferences,
        )
        ExportFormat.Json -> writeExportJson(
            output = output,
            request = request,
            preview = preview,
            rows = rows,
            orderedColumns = orderedColumns,
            walletNames = walletNames,
            digits = digits,
            exportedAt = exportedAt,
            preferences = preferences,
        )
    }
    return preview
}

private fun Ledger.writeExportCsv(
    output: Appendable,
    request: ExportRequest,
    preview: ExportPreviewData,
    rows: Sequence<Transaction>,
    orderedColumns: List<ExportColumn>,
    walletNames: Map<Long, String>,
    digits: Int,
    preferences: BackupAppPreferences?,
) {
    val ratesToExport = if (request.includePreferences) effectiveCurrencyRates() else emptyList()
    val hasCustomCategories = request.includeCategoriesAndPlans && customCategories.isNotEmpty()
    val hasHiddenCategories = request.includeCategoriesAndPlans && hiddenCategories.isNotEmpty()
    val hasCategoryOrders = request.includeCategoriesAndPlans && categoryOrders.any { it.value.isNotEmpty() }
    val hasBudgets = request.includeCategoriesAndPlans && budgets.isNotEmpty()
    val hasSubscriptions = request.includeCategoriesAndPlans && subscriptions.isNotEmpty()
    val hasCurrencyRates = request.includePreferences && ratesToExport.isNotEmpty()
    val transactionRemindersToExport = if (request.includePreferences) {
        preferences?.reminder?.transactionReminders.orEmpty()
    } else {
        emptyList()
    }
    val hasTransactionReminders = request.includePreferences && transactionRemindersToExport.isNotEmpty()
    val hasPreferencesSection = request.includePreferences

    val sectionCount = listOf(
        request.includeSummary,
        request.includeWallets,
        request.includeTransactions,
        hasCurrencyRates,
        hasCustomCategories,
        hasHiddenCategories,
        hasCategoryOrders,
        hasBudgets,
        hasSubscriptions,
        hasTransactionReminders,
        hasPreferencesSection,
    ).count { it }
    val multiSection = sectionCount > 1
    var wroteAnySection = false

    fun startSection(name: String? = null) {
        if (wroteAnySection) output.append("\r\n")
        if (multiSection && name != null) {
            output.append(listOf(name).joinToString(",", transform = ::csvCell)).append("\r\n")
        }
        wroteAnySection = true
    }

    fun appendRow(values: List<String>, vararg numericColumns: Int) {
        output.append(values.mapIndexed { index, value ->
            if (index in numericColumns) quoteCsvCell(value) else csvCell(value)
        }.joinToString(",")).append("\r\n")
    }

    if (request.includeSummary) {
        startSection("Summary")
        appendRow(listOf("Metric", "Value"))
        appendRow(listOf("Currency", unit.label))
        appendRow(listOf("Currency Code", currencyCode))
        currencySymbol?.let { appendRow(listOf("Currency Symbol", it)) }
        currencyDigits?.let { appendRow(listOf("Currency Decimals", it.toString())) }
        appendRow(listOf("Matching Transactions", preview.transactionCount.toString()))
        appendRow(listOf("Total Income", BigDecimal.valueOf(preview.totalIncome, digits).toPlainString()))
        appendRow(listOf("Total Expenses", BigDecimal.valueOf(preview.totalExpenses, digits).toPlainString()))
        appendRow(listOf("Net Flow", BigDecimal.valueOf(preview.netFlow, digits).toPlainString()), 1)
        appendRow(listOf("Wallets Included", preview.matchingWallets.size.toString()))
        appendRow(listOf("Total Wallet Balance", BigDecimal.valueOf(preview.totalWalletBalance, digits).toPlainString()), 1)
    }

    if (request.includeWallets) {
        startSection("Wallets")
        appendRow(
            listOf(
                "Wallet",
                "Type",
                "Balance",
                "Opening Balance",
                "Currency",
                "Bill Day",
                "Due Day",
                "Number Ending",
                "Wallet ID",
                "Position",
            )
        )
        preview.matchingWallets.forEachIndexed { index, wallet ->
            appendRow(
                listOf(
                    wallet.name,
                    wallet.type.name,
                    BigDecimal.valueOf(wallet.balance, digits).toPlainString(),
                    BigDecimal.valueOf(wallet.openingBalance, digits).toPlainString(),
                    currencyCode,
                    wallet.statementDay?.toString().orEmpty(),
                    wallet.paymentDueDay?.toString().orEmpty(),
                    wallet.numberEnding.orEmpty(),
                    wallet.id.toString(),
                    index.toString(),
                ),
                2, 3,
            )
        }
    }

    if (request.includeTransactions) {
        startSection("Transactions")
        val includeTransactionIds = request.includeWallets && orderedColumns.size == ExportColumn.entries.size
        val includeWalletIds = request.includeWallets && ExportColumn.Wallet in orderedColumns
        val includeDestinationIds = request.includeWallets && ExportColumn.Destination in orderedColumns
        appendRow(
            buildList {
                addAll(orderedColumns.map { it.header })
                if (includeTransactionIds) add("Transaction ID")
                if (includeWalletIds) add("Wallet ID")
                if (includeDestinationIds) add("Destination Wallet ID")
            }
        )
        for (entry in rows) {
            appendRow(
                buildList {
                    orderedColumns.forEach { column ->
                        add(transactionColumnValue(entry, column, digits, currencyCode, walletNames))
                    }
                    if (includeTransactionIds) add(entry.id.toString())
                    if (includeWalletIds) add(entry.walletId.toString())
                    if (includeDestinationIds) add(entry.destinationId?.toString().orEmpty())
                }
            )
        }
    }

    if (hasCurrencyRates) {
        startSection("Currency Rates")
        appendRow(listOf("Source", "Target", "Rate"))
        for (rate in ratesToExport) {
            appendRow(listOf(rate.source, rate.target, rate.rate))
        }
    }

    if (hasCustomCategories) {
        startSection("Custom Categories")
        appendRow(listOf("ID", "Name", "Type", "Icon Key", "Color ARGB"))
        for (category in customCategories) {
            appendRow(
                listOf(
                    category.id.toString(),
                    category.name,
                    category.type.name,
                    category.iconKey,
                    category.colorArgb?.let { formatColorHex(it) }.orEmpty(),
                )
            )
        }
    }

    if (hasHiddenCategories) {
        startSection("Hidden Categories")
        appendRow(listOf("Type", "Category"))
        for (hidden in hiddenCategories.sortedWith(compareBy<HiddenCategory> { it.type.name }.thenBy { it.name })) {
            appendRow(listOf(hidden.type.name, hidden.name))
        }
    }

    if (hasCategoryOrders) {
        startSection("Category Orders")
        appendRow(listOf("Type", "Position", "Category"))
        for (orderType in listOf(TransactionType.Expense, TransactionType.Income)) {
            categoryOrders[orderType].orEmpty().forEachIndexed { index, categoryName ->
                appendRow(listOf(orderType.name, index.toString(), categoryName))
            }
        }
    }

    if (hasBudgets) {
        startSection("Budgets")
        appendRow(listOf("ID", "Category", "Amount", "Start Date", "End Date", "Repeats Monthly"))
        for (budget in budgets) {
            appendRow(
                listOf(
                    budget.id.toString(),
                    budget.category,
                    BigDecimal.valueOf(budget.amount, digits).toPlainString(),
                    budget.startDate.toString(),
                    budget.endDate?.toString().orEmpty(),
                    budget.repeatsMonthly.toString(),
                )
            )
        }
    }

    if (hasSubscriptions) {
        startSection("Subscriptions")
        appendRow(listOf("ID", "Name", "Amount", "Category", "Cycle", "Start Date", "End Date", "Wallet ID", "Wallet", "Active"))
        for (subscription in subscriptions) {
            appendRow(
                listOf(
                    subscription.id.toString(),
                    subscription.name,
                    BigDecimal.valueOf(subscription.amount, digits).toPlainString(),
                    subscription.category,
                    subscription.cycle.name,
                    subscription.startDate.toString(),
                    subscription.endDate?.toString().orEmpty(),
                    subscription.walletId?.toString().orEmpty(),
                    subscription.walletId?.let { walletNames[it] }.orEmpty(),
                    subscription.active.toString(),
                )
            )
        }
    }

    if (hasTransactionReminders) {
        startSection("Transaction Reminders")
        appendRow(listOf("ID", "Label", "Type", "First Date", "Cadence", "Enabled"))
        for (reminder in transactionRemindersToExport) {
            appendRow(
                listOf(
                    reminder.id,
                    reminder.label,
                    reminder.type.name,
                    reminder.firstDate.toString(),
                    reminder.cadence.name,
                    reminder.enabled.toString(),
                )
            )
        }
    }

    if (hasPreferencesSection) {
        startSection("Preferences")
        appendRow(listOf("Setting", "Value"))
        appendRow(listOf("Currency Code", currencyCode))
        currencySymbol?.let { appendRow(listOf("Currency Symbol", it)) }
        currencyDigits?.let { appendRow(listOf("Currency Decimals", it.toString())) }
        appendRow(listOf("Month Start Day", (preferences?.monthStartDay ?: monthStartDay).coerceIn(1, 31).toString()))
        preferences?.profileName?.takeIf { it.isNotBlank() }?.let {
            appendRow(listOf("Profile Name", it))
        }
        preferences?.appearance?.let {
            appendRow(listOf("Appearance", it))
        }
        preferences?.refreshRate?.let {
            appendRow(listOf("Refresh Rate", it))
        }
        preferences?.appLock?.let {
            appendRow(listOf("App Lock", it.toString()))
        }
        preferences?.expandWalletsOnScroll?.let {
            appendRow(listOf("Expand Wallets On Scroll", it.toString()))
        }
        if (preferences?.includesThemeColors == true) {
            appendRow(listOf("Primary Color", preferences.primaryColorArgb?.let(::formatColorHex) ?: "Default"))
            appendRow(listOf("Secondary Color", preferences.secondaryColorArgb?.let(::formatColorHex) ?: "Default"))
        }
        preferences?.reminder?.let { reminder ->
            appendRow(listOf("Reminder Enabled", reminder.enabled.toString()))
            appendRow(listOf("Reminder Hour", reminder.hour.toString()))
            appendRow(listOf("Reminder Minute", reminder.minute.toString()))
            appendRow(listOf("Reminder Expense Check-In", reminder.expenseCheckIn.toString()))
            appendRow(listOf("Reminder Type", reminder.type))
            appendRow(listOf("Reminder Frequency", reminder.frequency))
            appendRow(listOf("Reminder Weekly Day", reminder.weeklyDay))
            appendRow(listOf("Reminder Skip If Logged", reminder.skipIfLoggedToday.toString()))
            appendRow(listOf("Reminder Alert Style", reminder.alertStyle))
            appendRow(listOf("Reminder Budget Alerts", reminder.budgetAlerts.toString()))
            appendRow(listOf("Reminder Subscription Alerts", reminder.subscriptionAlerts.toString()))
            appendRow(listOf("Reminder Subscription Days Before", reminder.subscriptionDaysBefore.toString()))
            appendRow(listOf("Reminder Card Bill Alerts", reminder.cardBillAlerts.toString()))
            appendRow(listOf("Reminder Card Bill Days Before", reminder.cardBillDaysBefore.toString()))
            appendRow(listOf("Reminder Card Due Alerts", reminder.cardDueAlerts.toString()))
            appendRow(listOf("Reminder Card Due Days Before", reminder.cardDueDaysBefore.toString()))
            appendRow(listOf("Reminder Scheduled Reminders", reminder.transactionReminders.size.toString()))
        }
    }
}

private fun Ledger.writeExportJson(
    output: Appendable,
    request: ExportRequest,
    preview: ExportPreviewData,
    rows: Sequence<Transaction>,
    orderedColumns: List<ExportColumn>,
    walletNames: Map<Long, String>,
    digits: Int,
    exportedAt: Instant,
    preferences: BackupAppPreferences?,
) {
    val root = JSONObject().apply {
        put("format", "spendsense-export")
        put("version", 2)
        put("exportedAt", exportedAt.toString())
        put("currency", currencyCode)
        if (currencySymbol != null) put("currencySymbol", currencySymbol)
        if (currencyDigits != null) put("currencyDigits", currencyDigits)
        put("monthStartDay", (preferences?.monthStartDay ?: monthStartDay).coerceIn(1, 31))
        put(
            "filters",
            JSONObject().apply {
                if (request.startDate != null) put("startDate", request.startDate.toString())
                if (request.endDate != null) put("endDate", request.endDate.toString())
                put("types", JSONArray(request.types.asSequence().map { it.name }.sorted().toList()))
                put("wallets", JSONArray(request.walletIds.mapNotNull { walletNames[it] }))
                put("categories", JSONArray(request.categories.sorted()))
                if (request.query.isNotBlank()) put("query", request.query.trim())
            }
        )
        if (request.includeSummary) {
            put("summary", JSONObject().apply {
                put("transactionCount", preview.transactionCount)
                put("income", BigDecimal.valueOf(preview.totalIncome, digits).toPlainString())
                put("expenses", BigDecimal.valueOf(preview.totalExpenses, digits).toPlainString())
                put("netFlow", BigDecimal.valueOf(preview.netFlow, digits).toPlainString())
                put("walletCount", preview.matchingWallets.size)
                put("totalWalletBalance", BigDecimal.valueOf(preview.totalWalletBalance, digits).toPlainString())
            })
        }
        if (request.includeWallets) {
            put("wallets", JSONArray().apply {
                preview.matchingWallets.forEachIndexed { index, wallet ->
                    put(JSONObject().apply {
                        put("id", wallet.id)
                        put("position", index)
                        put("name", wallet.name)
                        put("type", wallet.type.name)
                        put("balance", BigDecimal.valueOf(wallet.balance, digits).toPlainString())
                        put("openingBalance", BigDecimal.valueOf(wallet.openingBalance, digits).toPlainString())
                        put("currency", currencyCode)
                        if (wallet.numberEnding != null) put("numberEnding", wallet.numberEnding)
                        if (wallet.statementDay != null) put("statementDay", wallet.statementDay)
                        if (wallet.paymentDueDay != null) put("dueDay", wallet.paymentDueDay)
                    })
                }
            })
        }
        if (request.includeCategoriesAndPlans) {
            put("customCategories", JSONArray().apply {
                for (category in customCategories) {
                    put(JSONObject().apply {
                        put("id", category.id)
                        put("name", category.name)
                        put("type", category.type.name)
                        put("iconKey", category.iconKey)
                        if (category.colorArgb != null) put("colorArgb", category.colorArgb)
                    })
                }
            })
            put("hiddenCategories", JSONArray().apply {
                for (hidden in hiddenCategories.sortedWith(compareBy<HiddenCategory> { it.type.name }.thenBy { it.name })) {
                    put(JSONObject().apply {
                        put("type", hidden.type.name)
                        put("name", hidden.name)
                    })
                }
            })
            put("categoryOrders", JSONObject().apply {
                for (orderType in listOf(TransactionType.Expense, TransactionType.Income)) {
                    categoryOrders[orderType]?.let { orderedNames ->
                        put(orderType.name, JSONArray(orderedNames))
                    }
                }
            })
            put("budgets", JSONArray().apply {
                for (budget in budgets) {
                    put(JSONObject().apply {
                        put("id", budget.id)
                        put("category", budget.category)
                        put("amount", BigDecimal.valueOf(budget.amount, digits).toPlainString())
                        put("amountMinor", budget.amount)
                        put("startDate", budget.startDate.toString())
                        if (budget.endDate != null) put("endDate", budget.endDate.toString())
                        put("repeatsMonthly", budget.repeatsMonthly)
                    })
                }
            })
            put("subscriptions", JSONArray().apply {
                for (subscription in subscriptions) {
                    put(JSONObject().apply {
                        put("id", subscription.id)
                        put("name", subscription.name)
                        put("amount", BigDecimal.valueOf(subscription.amount, digits).toPlainString())
                        put("amountMinor", subscription.amount)
                        put("category", subscription.category)
                        put("cycle", subscription.cycle.name)
                        put("startDate", subscription.startDate.toString())
                        if (subscription.endDate != null) put("endDate", subscription.endDate.toString())
                        if (subscription.walletId != null) {
                            put("walletId", subscription.walletId)
                            walletNames[subscription.walletId]?.let { put("walletName", it) }
                        }
                        put("active", subscription.active)
                    })
                }
            })
        }
        if (request.includePreferences) {
            val rates = effectiveCurrencyRates()
            put("currencyRates", JSONArray().apply {
                for (rate in rates) {
                    put(JSONObject().apply {
                        put("source", rate.source)
                        put("target", rate.target)
                        put("rate", rate.rate)
                    })
                }
            })
            val prefsToWrite = preferences ?: BackupAppPreferences(monthStartDay = monthStartDay)
            put("preferences", writeBackupPreferencesJson(prefsToWrite, monthStartDay))
        }
    }
    if (!request.includeTransactions) {
        output.append(root.toString(2))
        return
    }
    val metadata = root.toString(2)
    output.append(metadata, 0, metadata.lastIndexOf('}')).append(",\n  \"transactions\": [")
    var first = true
    for (entry in rows) {
        val row = JSONObject().apply {
            put("id", entry.id)
            if (ExportColumn.Wallet in orderedColumns) put("walletId", entry.walletId)
            if (ExportColumn.Destination in orderedColumns && entry.destinationId != null) {
                put("destinationId", entry.destinationId)
            }
            if (ExportColumn.Amount in orderedColumns) put("amountMinor", entry.amount)
            for (column in orderedColumns) {
                put(
                    column.name.replaceFirstChar { it.lowercase() },
                    transactionColumnValue(entry, column, digits, currencyCode, walletNames)
                )
            }
        }
        if (!first) output.append(',')
        output.append('\n').append("    ").append(row.toString())
        first = false
    }
    output.append("\n  ]\n}")
}

internal fun writeBackupPreferencesJson(
    preferences: BackupAppPreferences,
    fallbackMonthStartDay: Int,
): JSONObject = JSONObject().apply {
    put("monthStartDay", (preferences.monthStartDay ?: fallbackMonthStartDay).coerceIn(1, 31))
    if (!preferences.profileName.isNullOrBlank()) put("profileName", preferences.profileName)
    if (!preferences.appearance.isNullOrBlank()) put("appearance", preferences.appearance)
    if (!preferences.refreshRate.isNullOrBlank()) put("refreshRate", preferences.refreshRate)
    if (preferences.appLock != null) put("appLock", preferences.appLock)
    if (preferences.expandWalletsOnScroll != null) put("expandWalletsOnScroll", preferences.expandWalletsOnScroll)
    if (preferences.includesThemeColors) {
        put("primaryColorArgb", preferences.primaryColorArgb ?: JSONObject.NULL)
        put("secondaryColorArgb", preferences.secondaryColorArgb ?: JSONObject.NULL)
    } else {
        if (preferences.primaryColorArgb != null) put("primaryColorArgb", preferences.primaryColorArgb)
        if (preferences.secondaryColorArgb != null) put("secondaryColorArgb", preferences.secondaryColorArgb)
    }
    put("includesAvatar", preferences.includesAvatar)
    if (preferences.includesAvatar) {
        if (preferences.avatarBase64 != null) {
            put("avatarBase64", preferences.avatarBase64)
        } else {
            put("avatarBase64", JSONObject.NULL)
        }
    }
    preferences.reminder?.let { reminder ->
        put("reminder", JSONObject().apply {
            put("enabled", reminder.enabled)
            put("hour", reminder.hour)
            put("minute", reminder.minute)
            put("type", reminder.type)
            put("frequency", reminder.frequency)
            put("weeklyDay", reminder.weeklyDay)
            put("alertStyle", reminder.alertStyle)
            put("skipIfLoggedToday", reminder.skipIfLoggedToday)
            put("expenseCheckIn", reminder.expenseCheckIn)
            put("budgetAlerts", reminder.budgetAlerts)
            put("subscriptionAlerts", reminder.subscriptionAlerts)
            put("cardBillAlerts", reminder.cardBillAlerts)
            put("cardDueAlerts", reminder.cardDueAlerts)
            put("cardBillDaysBefore", reminder.cardBillDaysBefore)
            put("cardDueDaysBefore", reminder.cardDueDaysBefore)
            put("subscriptionDaysBefore", reminder.subscriptionDaysBefore)
            put("transactionReminders", reminder.transactionReminders.toReminderJson())
        })
    }
}

private fun transactionColumnValue(
    entry: Transaction,
    column: ExportColumn,
    digits: Int,
    currencyCode: String,
    walletNames: Map<Long, String>,
): String = when (column) {
    ExportColumn.Date -> entry.date.toString()
    ExportColumn.Title -> entry.title
    ExportColumn.Type -> entry.type.name
    ExportColumn.Category -> entry.category
    ExportColumn.Amount -> BigDecimal.valueOf(entry.amount, digits).toPlainString()
    ExportColumn.Currency -> currencyCode
    ExportColumn.Wallet -> walletNames[entry.walletId].orEmpty()
    ExportColumn.Destination -> walletNames[entry.destinationId].orEmpty()
}

private fun csvCell(value: String): String {
    val safe = if (value.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) "'$value" else value
    return quoteCsvCell(safe)
}

private fun quoteCsvCell(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""

private fun formatColorHex(argb: Long): String = String.format("#%08X", argb.toInt())
