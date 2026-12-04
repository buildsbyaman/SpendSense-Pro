package com.buildsbyaman.spendsense.finance

import java.time.Instant
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

internal fun Ledger.toBackup(preferences: BackupAppPreferences? = null): String =
    backupJson(preferences).toString()

internal fun Ledger.backupJson(preferences: BackupAppPreferences?): JSONObject = JSONObject().apply {
    put("format", 1)
    put("currency", currencyCode)
    if (currencySymbol != null) put("currencySymbol", currencySymbol)
    if (currencyDigits != null) put("currencyDigits", currencyDigits)
    put("monthStartDay", (preferences?.monthStartDay ?: monthStartDay).coerceIn(1, 31))
    val rates = effectiveCurrencyRates()
    if (rates.isNotEmpty()) {
        put("currencyRates", JSONArray().apply {
            for (rate in rates) {
                put(JSONObject().apply {
                    put("source", rate.source)
                    put("target", rate.target)
                    put("rate", rate.rate)
                })
            }
        })
    }
    put("wallets", JSONArray().apply {
        for (wallet in wallets) put(JSONObject().apply {
            put("id", wallet.id)
            put("name", wallet.name)
            put("type", wallet.type.name)
            put("openingBalance", wallet.openingBalance)
            if (wallet.numberEnding != null) put("numberEnding", wallet.numberEnding)
            put("statementDay", wallet.statementDay)
            put("dueDay", wallet.paymentDueDay)
        })
    })
    put("transactions", JSONArray().apply {
        for (entry in transactions) put(JSONObject().apply {
            put("id", entry.id)
            put("title", entry.title)
            put("type", entry.type.name)
            put("amount", entry.amount)
            put("category", entry.category)
            put("date", entry.date.toEpochMilli())
            put("walletId", entry.walletId)
            put("destinationId", entry.destinationId)
        })
    })
    if (customCategories.isNotEmpty()) {
        put("customCategories", JSONArray().apply {
            for (category in customCategories) put(JSONObject().apply {
                put("id", category.id)
                put("name", category.name)
                put("type", category.type.name)
                put("iconKey", category.iconKey)
                if (category.colorArgb != null) put("colorArgb", category.colorArgb)
            })
        })
    }
    if (hiddenCategories.isNotEmpty()) {
        put("hiddenCategories", JSONArray().apply {
            for (hidden in hiddenCategories) put(JSONObject().apply {
                put("type", hidden.type.name)
                put("name", hidden.name)
            })
        })
    }
    if (categoryOrders.isNotEmpty()) {
        put("categoryOrders", JSONObject().apply {
            for ((orderType, orderedNames) in categoryOrders) {
                put(orderType.name, JSONArray(orderedNames))
            }
        })
    }
    if (budgets.isNotEmpty()) {
        put("budgets", JSONArray().apply {
            for (budget in budgets) put(JSONObject().apply {
                put("id", budget.id)
                put("category", budget.category)
                put("amount", budget.amount)
                put("startDate", budget.startDate.toString())
                if (budget.endDate != null) put("endDate", budget.endDate.toString())
                put("repeatsMonthly", budget.repeatsMonthly)
            })
        })
    }
    if (subscriptions.isNotEmpty()) {
        put("subscriptions", JSONArray().apply {
            for (subscription in subscriptions) put(JSONObject().apply {
                put("id", subscription.id)
                put("name", subscription.name)
                put("amount", subscription.amount)
                put("category", subscription.category)
                put("cycle", subscription.cycle.name)
                put("startDate", subscription.startDate.toString())
                if (subscription.endDate != null) put("endDate", subscription.endDate.toString())
                if (subscription.walletId != null) put("walletId", subscription.walletId)
                put("active", subscription.active)
            })
        })
    }
    if (preferences != null) {
        put("preferences", writeBackupPreferencesJson(preferences, monthStartDay))
    }
}

internal fun readLedgerBackup(text: String): Ledger = readLedgerBackupInternal(JSONObject(text)).first

internal fun readLedgerBackupInternal(json: JSONObject): Pair<Ledger, BackupAppPreferences?> {
    require(json.getInt("format") == 1)
    val currencyCode = json.requiredBackupString("currency")
    val wallets = json.getJSONArray("wallets")
    val entries = json.getJSONArray("transactions")
    val symbol = json.backupString("currencySymbol")
    val digits = if (json.isNull("currencyDigits")) null else json.backupInt("currencyDigits", 0, 0..4)
    val monthStartDay = if (json.has("monthStartDay") && !json.isNull("monthStartDay")) {
        json.backupInt("monthStartDay", 1, 1..31)
    } else 1
    val parsedRates = parseCurrencyRatesArray(json.optionalArray("currencyRates"))
    val activeRatesMap = parsedRates.filter { it.source == currencyCode }.associate { it.target to it.rate }

    val parsedWallets = List(wallets.length()) { index ->
        val item = wallets.getJSONObject(index)
        val type = WalletType.valueOf(item.requiredBackupString("type"))
        val statementDay = if (item.isNull("statementDay")) null else item.backupInt("statementDay", 1, 1..31)
        val dueDay = if (item.isNull("dueDay")) null else item.backupInt("dueDay", 1, 1..31)
        val numberEnding = if (item.isNull("numberEnding")) null else item.requiredBackupString("numberEnding")
        Wallet(
            id = item.getExactLong("id"),
            name = item.requiredBackupString("name"),
            type = type,
            openingBalance = item.getExactLong("openingBalance"),
            numberEnding = numberEnding,
            statementDay = statementDay,
            paymentDueDay = dueDay,
        )
    }
    val parsedTransactions = List(entries.length()) { index ->
        val item = entries.getJSONObject(index)
        Transaction(
            id = item.getExactLong("id"),
            title = item.requiredBackupString("title"),
            amount = item.getExactLong("amount"),
            type = TransactionType.valueOf(item.requiredBackupString("type")),
            category = item.requiredBackupString("category"),
            date = Instant.ofEpochMilli(item.getExactLong("date")),
            walletId = item.getExactLong("walletId"),
            destinationId = if (item.isNull("destinationId")) null else item.getExactLong("destinationId"),
        )
    }
    val parsedCustomCategories = parseCustomCategoriesJson(json.optionalArray("customCategories"))
    val parsedHiddenCategories = parseHiddenCategoriesJson(json.optionalArray("hiddenCategories"))
    val parsedCategoryOrders = parseCategoryOrdersJson(json.optionalObject("categoryOrders"))
    val parsedBudgets = parseBudgetsJson(json.optionalArray("budgets"))
    val parsedSubscriptions = parseSubscriptionsJson(json.optionalArray("subscriptions"))
    val parsedPreferences = readBackupPreferencesJson(
        obj = json.optionalObject("preferences"),
        fallbackMonthStartDay = if (json.has("monthStartDay") && !json.isNull("monthStartDay")) monthStartDay else null,
    )
    val ledger = Ledger(
        currencyCode = currencyCode,
        wallets = calculateBalances(parsedWallets, parsedTransactions),
        transactions = parsedTransactions,
        monthStartDay = parsedPreferences?.monthStartDay ?: monthStartDay,
        currencyRates = activeRatesMap,
        currencySymbol = symbol,
        currencyDigits = digits,
        customCategories = parsedCustomCategories,
        hiddenCategories = parsedHiddenCategories,
        categoryOrders = parsedCategoryOrders,
        budgets = parsedBudgets,
        subscriptions = parsedSubscriptions,
        allCurrencyRates = parsedRates,
    )
    return ledger to parsedPreferences
}

internal fun validateRestoredLedger(ledger: Ledger): Ledger {
    MoneyUnit(ledger.currencyCode, ledger.currencySymbol, ledger.currencyDigits)
    val walletIds = ledger.wallets.map { wallet ->
        require(wallet.id > 0 && wallet.name.isNotBlank()) { "Restored wallet has invalid ID or name." }
        require(wallet.numberEnding == null || (
            wallet.type in listOf(WalletType.Bank, WalletType.Card) &&
                wallet.numberEnding?.let { ending -> ending.length == 4 && ending.all { it in '0'..'9' } } == true
            )) { "Backup contains an invalid wallet number ending." }
        require(listOfNotNull(wallet.statementDay, wallet.paymentDueDay).all {
            wallet.type == WalletType.Card && it in 1..31
        }) { "Backup contains an invalid card billing date." }
        wallet.id
    }.toSet()
    require(walletIds.size == ledger.wallets.size) { "Duplicate wallet IDs in backup." }

    val txIds = mutableSetOf<Long>()
    for (entry in ledger.transactions) {
        require(entry.id > 0 && txIds.add(entry.id)) { "Invalid or duplicate transaction ID." }
        require(entry.amount > 0) { "Transaction amount must be positive." }
        require(entry.walletId in walletIds) { "Transaction references a missing wallet." }
        if (entry.type == TransactionType.Transfer) {
            require(entry.destinationId in walletIds && entry.destinationId != entry.walletId) {
                "Transfer must reference a different, existing destination wallet."
            }
        } else {
            require(entry.destinationId == null) { "Only a transfer may have a destination wallet." }
        }
    }
    val categoryIds = mutableSetOf<Long>()
    val categoryNames = mutableSetOf<Pair<TransactionType, String>>()
    for (category in ledger.customCategories) {
        require(category.id > 0 && categoryIds.add(category.id)) { "Invalid or duplicate category ID." }
        require(category.type != TransactionType.Transfer && category.name.isNotBlank() &&
            category.name == category.name.trim() && categoryNames.add(category.type to category.name.lowercase()) &&
            category.iconKey.isNotBlank()
        ) { "Backup contains an invalid or duplicate custom category." }
    }
    require(ledger.hiddenCategories.all {
        it.type != TransactionType.Transfer && it.name.isNotBlank() && it.name != Ledger.FallbackCategory
    }) { "Backup contains an invalid hidden category." }
    for ((type, names) in ledger.categoryOrders) {
        require(type != TransactionType.Transfer && names.all { it.isNotBlank() && it == it.trim() } &&
            names.distinct().size == names.size
        ) { "Backup contains an invalid or duplicate category order entry." }
    }
    val budgetIds = mutableSetOf<Long>()
    val budgetCategories = mutableSetOf<String>()
    for (budget in ledger.budgets) {
        require(budget.id > 0 && budgetIds.add(budget.id)) { "Invalid or duplicate budget ID." }
        val key = budget.category.trim().lowercase()
        require(key.isNotEmpty() && budgetCategories.add(key)) { "Invalid or duplicate budget category." }
        require(budget.amount > 0L) { "Budget amount must be positive." }
        require(budget.endDate?.isBefore(budget.startDate) != true) {
            "Budget end date cannot precede start date."
        }
    }
    val subscriptionIds = mutableSetOf<Long>()
    for (subscription in ledger.subscriptions) {
        require(subscription.id > 0 && subscriptionIds.add(subscription.id)) {
            "Invalid or duplicate subscription ID."
        }
        require(subscription.walletId == null || subscription.walletId in walletIds) {
            "Subscription references a missing wallet."
        }
        require(subscription.name.trim().isNotEmpty() && subscription.category.trim().isNotEmpty()) {
            "Invalid subscription name or category."
        }
        require(subscription.amount > 0L) { "Subscription amount must be positive." }
        require(subscription.endDate?.isBefore(subscription.startDate) != true) {
            "Subscription end date cannot precede start date."
        }
    }
    return ledger
}

private fun readBackupPreferencesJson(
    obj: JSONObject?,
    fallbackMonthStartDay: Int?,
): BackupAppPreferences? {
    if (obj == null && fallbackMonthStartDay == null) return null
    if (obj == null) {
        return BackupAppPreferences(monthStartDay = fallbackMonthStartDay?.coerceIn(1, 31))
    }
    val reminderObj = obj.optionalObject("reminder")
    val reminder = reminderObj?.let { item ->
        BackupReminderPreferences(
            enabled = item.backupBoolean("enabled") ?: false,
            hour = item.backupInt("hour", 20, 0..23),
            minute = item.backupInt("minute", 0, 0..59),
            type = item.backupString("type") ?: "ExpenseCheckIn",
            frequency = item.backupString("frequency") ?: "Daily",
            weeklyDay = item.backupString("weeklyDay") ?: "SUNDAY",
            alertStyle = item.backupString("alertStyle") ?: "Standard",
            skipIfLoggedToday = item.backupBoolean("skipIfLoggedToday") ?: false,
            expenseCheckIn = item.backupBoolean("expenseCheckIn") ?: true,
            budgetAlerts = item.backupBoolean("budgetAlerts") ?: false,
            subscriptionAlerts = item.backupBoolean("subscriptionAlerts") ?: false,
            recurringAlerts = item.backupBoolean("recurringAlerts") ?: false,
            transactionReminders = readTransactionReminders(item.optionalArray("transactionReminders")),
        )
    }
    val hasAvatarField = obj.has("avatarBase64")
    val includesAvatar = obj.backupBoolean("includesAvatar") ?: hasAvatarField
    val avatarBase64 = if (hasAvatarField && !obj.isNull("avatarBase64")) {
        obj.backupString("avatarBase64")
    } else null

    val monthStart = if (obj.has("monthStartDay") && !obj.isNull("monthStartDay")) {
        obj.backupInt("monthStartDay", fallbackMonthStartDay ?: 1, 1..31)
    } else {
        fallbackMonthStartDay?.coerceIn(1, 31)
    }

    return BackupAppPreferences(
        profileName = obj.backupString("profileName"),
        appearance = obj.backupString("appearance"),
        refreshRate = obj.backupString("refreshRate"),
        monthStartDay = monthStart,
        appLock = obj.backupBoolean("appLock"),
        avatarBase64 = avatarBase64,
        includesAvatar = includesAvatar,
        reminder = reminder,
    )
}

private fun JSONObject.requiredBackupString(key: String): String =
    requireNotNull(get(key) as? String) { "Backup contains an invalid string in $key." }

private fun JSONObject.backupBoolean(key: String): Boolean? =
    if (isNull(key)) null else requireNotNull(get(key) as? Boolean) { "Backup contains an invalid $key setting." }

private fun JSONObject.backupString(key: String): String? =
    if (isNull(key)) null else requireNotNull((get(key) as? String)?.takeIf(String::isNotBlank)) {
        "Backup contains an invalid $key setting."
    }

private fun JSONObject.backupInt(key: String, default: Int, range: IntRange): Int =
    if (isNull(key)) default else {
        val value = getExactLong(key)
        require(value in range.first.toLong()..range.last.toLong()) { "Backup contains an invalid $key setting." }
        value.toInt()
    }

private fun parseCurrencyRatesArray(array: JSONArray?): List<CurrencyRate> {
    if (array == null) return emptyList()
    val pairs = mutableSetOf<Pair<String, String>>()
    return List(array.length()) { index ->
        val item = array.getJSONObject(index)
        val source = item.requiredBackupString("source")
        val target = item.requiredBackupString("target")
        val rate = item.requiredBackupString("rate")
        val parsedRate = rate.toBigDecimalOrNull()
        require(source.isNotBlank() && source == source.trim() &&
            target.isNotBlank() && target == target.trim() && source != target &&
            rate == rate.trim() && parsedRate != null && parsedRate.signum() > 0 &&
            parsedRate.precision() <= 24 && parsedRate.scale() in -24..16 && pairs.add(source to target)
        ) { "Backup contains an invalid or duplicate currency rate." }
        CurrencyRate(source, target, rate)
    }
}

private fun parseCustomCategoriesJson(customArray: JSONArray?): List<CustomCategory> {
    if (customArray == null) return emptyList()
    return List(customArray.length()) { index ->
        val item = customArray.getJSONObject(index)
        CustomCategory(
            id = item.getExactLong("id"),
            name = item.requiredBackupString("name"),
            type = TransactionType.valueOf(item.requiredBackupString("type")),
            iconKey = item.requiredBackupString("iconKey"),
            colorArgb = if (item.has("colorArgb") && !item.isNull("colorArgb")) item.getExactLong("colorArgb") else null,
        )
    }
}

private fun parseHiddenCategoriesJson(hiddenArray: JSONArray?): Set<HiddenCategory> {
    if (hiddenArray == null) return emptySet()
    return buildSet {
        for (index in 0 until hiddenArray.length()) {
            val item = hiddenArray.getJSONObject(index)
            val category = HiddenCategory(
                type = TransactionType.valueOf(item.requiredBackupString("type")),
                name = item.requiredBackupString("name"),
            )
            require(add(category)) { "Backup contains a duplicate hidden category." }
        }
    }
}

private fun parseCategoryOrdersJson(ordersObject: JSONObject?): Map<TransactionType, List<String>> {
    if (ordersObject == null) return emptyMap()
    require(ordersObject.keys().asSequence().all { it == "Expense" || it == "Income" }) {
        "Backup contains an invalid category order type."
    }
    return buildMap {
        listOf(TransactionType.Expense, TransactionType.Income).forEach { orderType ->
            val list = ordersObject.optionalArray(orderType.name)
            if (list != null) {
                put(orderType, List(list.length()) { index -> requireNotNull(list.get(index) as? String) { "Backup contains an invalid category order entry." } })
            }
        }
    }
}

private fun parseBudgetsJson(budgetsArray: JSONArray?): List<Budget> {
    if (budgetsArray == null) return emptyList()
    return List(budgetsArray.length()) { index ->
        val item = budgetsArray.getJSONObject(index)
        val startDate = LocalDate.parse(item.requiredBackupString("startDate"))
        val endDate = item.backupString("endDate")
            ?.let(LocalDate::parse)
        val repeatsMonthly = if (item.has("repeatsMonthly") && !item.isNull("repeatsMonthly")) {
            requireNotNull(item.backupBoolean("repeatsMonthly"))
        } else {
            endDate == null
        }
        val amount = if (item.has("amountMinor") && !item.isNull("amountMinor")) {
            item.getExactLong("amountMinor")
        } else {
            item.getExactLong("amount")
        }
        Budget(
            id = item.getExactLong("id"),
            category = item.requiredBackupString("category"),
            amount = amount,
            startDate = startDate,
            endDate = endDate,
            repeatsMonthly = repeatsMonthly,
        )
    }
}

private fun parseSubscriptionsJson(subscriptionsArray: JSONArray?): List<Subscription> {
    if (subscriptionsArray == null) return emptyList()
    return List(subscriptionsArray.length()) { index ->
        val item = subscriptionsArray.getJSONObject(index)
        val startDate = LocalDate.parse(item.requiredBackupString("startDate"))
        val endDate = item.backupString("endDate")
            ?.let(LocalDate::parse)
        val walletId = if (item.has("walletId") && !item.isNull("walletId")) item.getExactLong("walletId") else null
        val cycle = SubscriptionCycle.valueOf(item.requiredBackupString("cycle"))
        val active = item.backupBoolean("active") ?: true
        val amount = if (item.has("amountMinor") && !item.isNull("amountMinor")) {
            item.getExactLong("amountMinor")
        } else {
            item.getExactLong("amount")
        }
        Subscription(
            id = item.getExactLong("id"),
            name = item.requiredBackupString("name"),
            amount = amount,
            category = item.requiredBackupString("category"),
            cycle = cycle,
            startDate = startDate,
            endDate = endDate,
            walletId = walletId,
            active = active,
        )
    }
}

private fun JSONObject.optionalArray(key: String): JSONArray? = if (has(key)) getJSONArray(key) else null

private fun JSONObject.optionalObject(key: String): JSONObject? = if (has(key)) getJSONObject(key) else null

private fun JSONObject.getExactLong(key: String): Long {
    val parsed = when (val value = get(key)) {
        is Int -> value.toLong()
        is Long -> value
        is String -> value.toLongOrNull()
        else -> null
    }
    return requireNotNull(parsed) { "Backup contains an invalid integer in $key." }
}
