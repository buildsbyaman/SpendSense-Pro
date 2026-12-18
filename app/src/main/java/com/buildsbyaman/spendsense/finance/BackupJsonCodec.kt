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
            cardBillAlerts = item.backupBoolean("cardBillAlerts") ?: false,
            cardDueAlerts = item.backupBoolean("cardDueAlerts") ?: false,
            cardBillDaysBefore = if (item.isNull("cardBillDaysBefore")) {
                item.backupInt("cardReminderDaysBefore", 1, 1..14)
            } else {
                item.backupInt("cardBillDaysBefore", 1, 1..14)
            },
            cardDueDaysBefore = if (item.isNull("cardDueDaysBefore")) {
                item.backupInt("cardReminderDaysBefore", 1, 1..14)
            } else {
                item.backupInt("cardDueDaysBefore", 1, 1..14)
            },
            subscriptionDaysBefore = item.backupInt("subscriptionDaysBefore", 1, 1..14),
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

    val primaryColorArgb = if (obj.has("primaryColorArgb") && !obj.isNull("primaryColorArgb")) {
        (obj.getExactLong("primaryColorArgb") or 0xFF000000L) and 0xFFFFFFFFL
    } else null
    val secondaryColorArgb = if (obj.has("secondaryColorArgb") && !obj.isNull("secondaryColorArgb")) {
        (obj.getExactLong("secondaryColorArgb") or 0xFF000000L) and 0xFFFFFFFFL
    } else null
    val includesThemeColors = obj.backupBoolean("includesThemeColors")
        ?: (obj.has("primaryColorArgb") || obj.has("secondaryColorArgb"))

    return BackupAppPreferences(
        profileName = obj.backupString("profileName"),
        appearance = obj.backupString("appearance"),
        refreshRate = obj.backupString("refreshRate"),
        monthStartDay = monthStart,
        appLock = obj.backupBoolean("appLock"),
        expandWalletsOnScroll = obj.backupBoolean("expandWalletsOnScroll"),
        primaryColorArgb = primaryColorArgb,
        secondaryColorArgb = secondaryColorArgb,
        includesThemeColors = includesThemeColors,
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

private fun JSONObject.optionalArray(key: String): JSONArray? =
    if (has(key) && !isNull(key)) getJSONArray(key) else null

private fun JSONObject.optionalObject(key: String): JSONObject? =
    if (has(key) && !isNull(key)) getJSONObject(key) else null

private fun JSONObject.getExactLong(key: String): Long {
    val parsed = when (val value = get(key)) {
        is Int -> value.toLong()
        is Long -> value
        is String -> value.toLongOrNull()
        else -> null
    }
    return requireNotNull(parsed) { "Backup contains an invalid integer in $key." }
}

internal fun readExportLedgerBackup(json: JSONObject): RestoredBackupResult {
    require(json.opt("format") == "spendsense-export" && json.opt("version") == 2) {
        "This SpendSense Pro export version isn’t supported."
    }
    val missingDetails = mutableListOf(
        "Full bank account and card numbers (only last 4 digits are preserved)",
    )

    val rawCurrency = json.exportNonBlankString("currency")
    val currencyCode = rawCurrency ?: "USD"
    if (rawCurrency == null) {
        missingDetails += "Currency (defaulted to USD)"
    }
    val symbol = json.exportNonBlankString("currencySymbol")
    val digits = json.exportOptionalInt("currencyDigits", 0..4)
    val unit = MoneyUnit(currencyCode, symbol, digits)
    val unitDigits = unit.digits
    val exportedAt = json.exportNonBlankString("exportedAt")
        ?.let { runCatching { Instant.parse(it) }.getOrNull() }
        ?: Instant.now()
    val fallbackMonthStartDay = json.exportOptionalInt("monthStartDay", 1..31)

    val filtersObj = json.exportOptionalObject("filters")
    val hasActiveFilters = filtersObj != null && (
        filtersObj.exportNonBlankString("startDate") != null ||
            filtersObj.exportNonBlankString("endDate") != null ||
            (filtersObj.exportOptionalArray("types")?.length() ?: 0) > 0 ||
            (filtersObj.exportOptionalArray("wallets")?.length() ?: 0) > 0 ||
            (filtersObj.exportOptionalArray("categories")?.length() ?: 0) > 0 ||
            filtersObj.exportNonBlankString("query") != null
        )

    val hasWallets = json.has("wallets") && !json.isNull("wallets")
    val hasTransactions = json.has("transactions") && !json.isNull("transactions")
    val hasCustomCategories = json.has("customCategories") && !json.isNull("customCategories")
    val hasHiddenCategories = json.has("hiddenCategories") && !json.isNull("hiddenCategories")
    val hasCategoryOrders = json.has("categoryOrders") && !json.isNull("categoryOrders")
    val hasBudgets = json.has("budgets") && !json.isNull("budgets")
    val hasSubscriptions = json.has("subscriptions") && !json.isNull("subscriptions")
    val hasCurrencyRates = json.has("currencyRates") && !json.isNull("currencyRates")
    val hasPreferences = json.has("preferences") && !json.isNull("preferences")

    val walletsArray = json.exportOptionalArray("wallets")
    val explicitWalletIds = buildSet {
        if (walletsArray != null) {
            for (index in 0 until walletsArray.length()) {
                val id = walletsArray.getJSONObject(index).exportOptionalLong("id")
                if (id != null && id > 0) add(id)
            }
        }
    }
    val txArray = json.exportOptionalArray("transactions")
    val referencedWalletIds = buildSet {
        if (txArray != null) {
            for (index in 0 until txArray.length()) {
                val item = txArray.getJSONObject(index)
                item.exportOptionalLong("walletId")?.takeIf { it > 0 }?.let(::add)
                item.exportOptionalLong("destinationId")?.takeIf { it > 0 }?.let(::add)
            }
        }
    }

    var nextWalletId = maxOf(explicitWalletIds.maxOrNull() ?: 0L, referencedWalletIds.maxOrNull() ?: 0L) + 1L
    val usedWalletIds = mutableSetOf<Long>()
    var missingWalletName = false
    var missingWalletType = false
    var missingOpeningBalance = false

    val parsedWallets = if (walletsArray != null) {
        val indexedWallets = List(walletsArray.length()) { index ->
            index to walletsArray.getJSONObject(index)
        }.sortedWith(compareBy<Pair<Int, JSONObject>> { (_, obj) ->
            obj.exportOptionalInt("position", 0..Int.MAX_VALUE) ?: Int.MAX_VALUE
        }.thenBy { it.first })

        indexedWallets.map { (_, item) ->
            val explicitId = item.exportOptionalLong("id")?.takeIf { it > 0 && usedWalletIds.add(it) }
            val id = explicitId ?: nextWalletId++.also(usedWalletIds::add)
            val name = item.exportNonBlankString("name")?.trim() ?: run {
                missingWalletName = true
                "Wallet $id"
            }
            val type = item.exportNonBlankString("type")?.let { WalletType.valueOf(it) } ?: run {
                missingWalletType = true
                WalletType.Cash
            }
            val openingFromField = parseExportDecimalMinor(item.opt("openingBalance"), unitDigits, "openingBalance")
            val balanceFromField = parseExportDecimalMinor(item.opt("balance"), unitDigits, "balance")
            val openingBalance = if (!hasTransactions) {
                balanceFromField ?: openingFromField ?: run {
                    missingOpeningBalance = true
                    0L
                }
            } else {
                openingFromField ?: balanceFromField ?: run {
                    missingOpeningBalance = true
                    0L
                }
            }
            val numberEnding = item.exportNonBlankString("numberEnding")
                ?.takeIf { type in listOf(WalletType.Bank, WalletType.Card) && it.length == 4 && it.all(Char::isDigit) }
            val statementDay = if (type == WalletType.Card) item.exportOptionalInt("statementDay", 1..31) else null
            val dueDay = if (type == WalletType.Card) item.exportOptionalInt("dueDay", 1..31) else null
            Wallet(
                id = id,
                name = name,
                type = type,
                openingBalance = openingBalance,
                numberEnding = numberEnding,
                statementDay = statementDay,
                paymentDueDay = dueDay,
            )
        }
    } else {
        emptyList()
    }

    val walletsList = parsedWallets.toMutableList()
    val walletsById = walletsList.associateBy(Wallet::id).toMutableMap()
    val syntheticByName = mutableMapOf<String, Long>()
    var placeholderWalletsCreated = false
    var missingTxWalletLink = false
    var placeholderWalletId: Long? = null

    fun ensureWallet(id: Long?, nameHint: String?, excludedId: Long? = null): Long? {
        if (id != null && id > 0) {
            if (id in walletsById) return id
            val name = nameHint?.trim()?.takeIf { it.isNotEmpty() } ?: "Wallet $id"
            val created = Wallet(id = id, name = name, type = WalletType.Cash, openingBalance = 0L)
            walletsList += created
            walletsById[id] = created
            usedWalletIds += id
            if (id >= nextWalletId) nextWalletId = id + 1L
            placeholderWalletsCreated = true
            return id
        }
        val cleanName = nameHint?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanName != null) {
            val existingMatches = walletsList.filter {
                it.name.equals(cleanName, ignoreCase = true) && it.id != excludedId
            }
            if (existingMatches.size == 1) return existingMatches.single().id
            val existingSynthetic = syntheticByName[cleanName.lowercase()]?.takeIf { it != excludedId }
            if (existingSynthetic != null) return existingSynthetic
            if (excludedId == null) {
                val newId = nextWalletId++.also(usedWalletIds::add)
                val created = Wallet(id = newId, name = cleanName, type = WalletType.Cash, openingBalance = 0L)
                walletsList += created
                walletsById[newId] = created
                syntheticByName[cleanName.lowercase()] = newId
                placeholderWalletsCreated = true
                return newId
            }
            return null
        }
        if (excludedId != null) return null
        missingTxWalletLink = true
        val existingPlaceholder = placeholderWalletId
        if (existingPlaceholder != null) return existingPlaceholder
        val newId = nextWalletId++.also(usedWalletIds::add)
        val created = Wallet(id = newId, name = "Imported wallet", type = WalletType.Cash, openingBalance = 0L)
        walletsList += created
        walletsById[newId] = created
        placeholderWalletId = newId
        placeholderWalletsCreated = true
        return newId
    }

    var missingTxTitle = false
    var missingTxType = false
    var missingTxCategory = false
    var missingTxDate = false
    var skippedAmountCount = 0
    var skippedTransferCount = 0

    val parsedTransactions = if (txArray != null) {
        val explicitTxIds = buildSet {
            for (index in 0 until txArray.length()) {
                val id = txArray.getJSONObject(index).exportOptionalLong("id")
                if (id != null && id > 0) add(id)
            }
        }
        var nextTxId = (explicitTxIds.maxOrNull() ?: 0L) + 1L
        val usedTxIds = mutableSetOf<Long>()

        buildList {
            for (index in 0 until txArray.length()) {
                val item = txArray.getJSONObject(index)
                val amount = item.exportOptionalLong("amountMinor")
                    ?: parseExportDecimalMinor(item.opt("amount"), unitDigits, "amount")
                if (amount == null || amount <= 0L) {
                    skippedAmountCount++
                    continue
                }
                val rawWalletId = item.exportOptionalLong("walletId")
                val walletNameHint = item.exportNonBlankString("wallet")
                val rawDestId = item.exportOptionalLong("destinationId")
                val destNameHint = item.exportNonBlankString("destination")

                val type = item.exportNonBlankString("type")?.let { TransactionType.valueOf(it) } ?: run {
                    missingTxType = true
                    if (rawDestId != null || destNameHint != null) {
                        TransactionType.Transfer
                    } else {
                        TransactionType.Expense
                    }
                }
                val walletId = checkNotNull(ensureWallet(rawWalletId, walletNameHint))
                val destId = if (type == TransactionType.Transfer) {
                    val resolved = ensureWallet(rawDestId, destNameHint, excludedId = walletId)
                    if (resolved == null || resolved == walletId) {
                        skippedTransferCount++
                        continue
                    }
                    resolved
                } else {
                    null
                }
                val category = item.exportNonBlankString("category")?.trim() ?: run {
                    missingTxCategory = true
                    if (type == TransactionType.Transfer) "Transfer" else Ledger.FallbackCategory
                }
                val title = item.exportNonBlankString("title")?.trim() ?: run {
                    missingTxTitle = true
                    category
                }
                val date = item.exportNonBlankString("date")?.let { Instant.parse(it) } ?: run {
                    missingTxDate = true
                    exportedAt
                }
                val id = item.exportOptionalLong("id")?.takeIf { it > 0 && usedTxIds.add(it) }
                    ?: nextTxId++.also(usedTxIds::add)
                add(
                    Transaction(
                        id = id,
                        title = title,
                        amount = amount,
                        type = type,
                        category = category,
                        date = date,
                        walletId = walletId,
                        destinationId = destId,
                    ),
                )
            }
        }
    } else {
        emptyList()
    }

    val parsedCustomCategories = parseExportCustomCategoriesJson(json.exportOptionalArray("customCategories"))
    val parsedHiddenCategories = parseExportHiddenCategoriesJson(json.exportOptionalArray("hiddenCategories"))
    val parsedCategoryOrders = parseExportCategoryOrdersJson(json.exportOptionalObject("categoryOrders"))
    var skippedPlansCount = 0
    val parsedBudgets = parseExportBudgetsJson(json.exportOptionalArray("budgets"), unitDigits) { skippedPlansCount++ }
    var clearedSubscriptionWallets = false
    val rawSubscriptions = parseExportSubscriptionsJson(json.exportOptionalArray("subscriptions"), unitDigits) { skippedPlansCount++ }
    val parsedSubscriptions = rawSubscriptions.map { sub ->
        if (sub.walletId != null && sub.walletId !in walletsById) {
            clearedSubscriptionWallets = true
            sub.copy(walletId = null)
        } else {
            sub
        }
    }

    val parsedRates = parseExportCurrencyRatesArray(json.exportOptionalArray("currencyRates"))
    val activeRatesMap = parsedRates.filter { it.source == currencyCode }.associate { it.target to it.rate }
    val parsedPreferences = readExportPreferencesJson(
        obj = json.exportOptionalObject("preferences"),
        fallbackMonthStartDay = fallbackMonthStartDay,
    )

    if (!hasWallets) {
        missingDetails += if (placeholderWalletsCreated) {
            "Wallets (not included; placeholder wallets created for transactions)"
        } else {
            "Wallets (not included)"
        }
    } else {
        if (missingWalletName) missingDetails += "Some wallet names (defaulted where blank)"
        if (missingWalletType) missingDetails += "Some wallet types (defaulted to Cash where blank)"
        if (missingOpeningBalance) missingDetails += "Some wallet opening balances (defaulted to 0 where blank)"
    }
    if (!hasTransactions) {
        missingDetails += "Transactions (not included)"
    } else {
        if (missingTxTitle) missingDetails += "Transaction titles (defaulted where blank)"
        if (missingTxType) missingDetails += "Transaction types (defaulted where blank)"
        if (missingTxCategory) missingDetails += "Transaction categories (defaulted where blank)"
        if (missingTxDate) missingDetails += "Transaction dates (defaulted to export time where blank)"
        if (missingTxWalletLink) missingDetails += "Wallet links on some transactions (placed in Imported wallet)"
        if (skippedAmountCount > 0) {
            missingDetails += "$skippedAmountCount transaction${if (skippedAmountCount == 1) "" else "s"} skipped (missing or zero amount)"
        }
        if (skippedTransferCount > 0) {
            missingDetails += "$skippedTransferCount transfer${if (skippedTransferCount == 1) "" else "s"} skipped (missing destination wallet)"
        }
    }

    val missingPlans = buildList {
        if (!hasCustomCategories) add("custom categories")
        if (!hasHiddenCategories) add("hidden categories")
        if (!hasCategoryOrders) add("category order")
        if (!hasBudgets) add("budgets")
        if (!hasSubscriptions) add("subscriptions")
    }
    if (missingPlans.size == 5) {
        missingDetails += "Custom categories, category order, budgets, and subscriptions (not included)"
    } else if (missingPlans.isNotEmpty()) {
        missingDetails += "${missingPlans.joinToString(", ").replaceFirstChar { it.uppercase() }} (not included)"
    }
    if (clearedSubscriptionWallets) {
        missingDetails += "Wallet links on some subscriptions (wallet not in export)"
    }
    if (skippedPlansCount > 0) {
        missingDetails += "$skippedPlansCount budget or subscription entr${if (skippedPlansCount == 1) "y" else "ies"} skipped (blank or missing fields)"
    }
    if (!hasCurrencyRates) {
        missingDetails += "Saved exchange rates (not included)"
    }
    if (!hasPreferences) {
        missingDetails += "App preferences, profile settings, and reminders (not included)"
    } else {
        val omittedPrefs = buildList {
            if (parsedPreferences?.profileName == null) add("profile name")
            if (parsedPreferences?.appearance == null) add("appearance")
            if (parsedPreferences?.refreshRate == null) add("refresh rate")
            if (parsedPreferences?.appLock == null) add("app lock setting")
            if (parsedPreferences?.expandWalletsOnScroll == null) add("wallet scroll setting")
            if (parsedPreferences?.includesAvatar != true) add("profile photo")
            if (parsedPreferences?.reminder == null) add("reminder settings")
            if (parsedPreferences?.includesThemeColors != true) add("theme colors")
        }
        if (omittedPrefs.isNotEmpty()) {
            missingDetails += "Omitted preferences: ${omittedPrefs.joinToString(", ")}"
        }
    }
    if (hasActiveFilters) {
        missingDetails += "Data excluded by export filters (date range, type, wallet, category, or search)"
    }

    val ledger = Ledger(
        currencyCode = currencyCode,
        wallets = calculateBalances(walletsList, parsedTransactions),
        transactions = parsedTransactions,
        monthStartDay = parsedPreferences?.monthStartDay ?: fallbackMonthStartDay ?: 1,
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
    return RestoredBackupResult(
        ledger = validateRestoredLedger(ledger),
        sourceLabel = "exported JSON",
        preferences = parsedPreferences,
        walletNumbers = emptyMap(),
        isLegacy = false,
        missingDetails = missingDetails,
    )
}

private fun JSONObject.exportOptionalArray(key: String): JSONArray? =
    if (has(key) && !isNull(key)) optJSONArray(key) else null

private fun JSONObject.exportOptionalObject(key: String): JSONObject? =
    if (has(key) && !isNull(key)) optJSONObject(key) else null

private fun JSONObject.exportNonBlankString(key: String): String? {
    if (!has(key) || isNull(key)) return null
    val value = get(key) as? String ?: throw IllegalArgumentException("Backup contains an invalid string in $key.")
    return value.takeIf { it.isNotBlank() }
}

private fun JSONObject.exportOptionalLong(key: String): Long? {
    if (!has(key) || isNull(key)) return null
    return when (val value = get(key)) {
        is Int -> value.toLong()
        is Long -> value
        is String -> {
            val trimmed = value.trim()
            if (trimmed.isEmpty()) null else trimmed.toLongOrNull()
                ?: throw IllegalArgumentException("Backup contains an invalid integer in $key.")
        }
        else -> throw IllegalArgumentException("Backup contains an invalid integer in $key.")
    }
}

private fun JSONObject.exportOptionalInt(key: String, range: IntRange): Int? {
    val parsed = exportOptionalLong(key) ?: return null
    require(parsed in range.first.toLong()..range.last.toLong()) { "Backup contains an invalid $key setting." }
    return parsed.toInt()
}

private fun JSONObject.exportOptionalBoolean(key: String): Boolean? {
    if (!has(key) || isNull(key)) return null
    return when (val value = get(key)) {
        is Boolean -> value
        is String -> if (value.isBlank()) null else throw IllegalArgumentException("Backup contains an invalid $key setting.")
        else -> throw IllegalArgumentException("Backup contains an invalid $key setting.")
    }
}

private fun parseExportDecimalMinor(value: Any?, digits: Int, fieldName: String): Long? {
    if (value == null || value === JSONObject.NULL) return null
    val text = when (value) {
        is Number -> value.toString()
        is String -> value.trim()
        else -> throw IllegalArgumentException("Backup contains an invalid amount in $fieldName.")
    }
    if (text.isEmpty()) return null
    val parsed = text.toBigDecimalOrNull()
        ?: throw IllegalArgumentException("Backup contains an invalid amount in $fieldName.")
    return try {
        parsed.movePointRight(digits).longValueExact()
    } catch (_: ArithmeticException) {
        throw IllegalArgumentException("Backup contains too many decimal places in $fieldName.")
    }
}

private fun parseExportCurrencyRatesArray(array: JSONArray?): List<CurrencyRate> {
    if (array == null) return emptyList()
    val pairs = mutableSetOf<Pair<String, String>>()
    return buildList {
        for (index in 0 until array.length()) {
            val item = array.getJSONObject(index)
            val source = item.exportNonBlankString("source")?.trim() ?: continue
            val target = item.exportNonBlankString("target")?.trim() ?: continue
            val rate = item.exportNonBlankString("rate")?.trim() ?: continue
            val parsedRate = rate.toBigDecimalOrNull()
            require(source != target && parsedRate != null && parsedRate.signum() > 0 &&
                parsedRate.precision() <= 24 && parsedRate.scale() in -24..16 && pairs.add(source to target)
            ) { "Backup contains an invalid or duplicate currency rate." }
            add(CurrencyRate(source, target, rate))
        }
    }
}

private fun parseExportCustomCategoriesJson(customArray: JSONArray?): List<CustomCategory> {
    if (customArray == null) return emptyList()
    val explicitIds = buildSet {
        for (index in 0 until customArray.length()) {
            val id = customArray.getJSONObject(index).exportOptionalLong("id")
            if (id != null && id > 0) add(id)
        }
    }
    var nextId = (explicitIds.maxOrNull() ?: 0L) + 1L
    val usedIds = mutableSetOf<Long>()
    val seenNames = mutableSetOf<Pair<TransactionType, String>>()
    return buildList {
        for (index in 0 until customArray.length()) {
            val item = customArray.getJSONObject(index)
            val name = item.exportNonBlankString("name")?.trim() ?: continue
            val typeName = item.exportNonBlankString("type") ?: continue
            val type = TransactionType.valueOf(typeName)
            if (type == TransactionType.Transfer || !seenNames.add(type to name.lowercase())) continue
            val id = item.exportOptionalLong("id")?.takeIf { it > 0 && usedIds.add(it) }
                ?: nextId++.also(usedIds::add)
            val iconKey = item.exportNonBlankString("iconKey")?.trim() ?: "More"
            val colorArgb = item.exportOptionalLong("colorArgb")
            add(CustomCategory(id = id, name = name, type = type, iconKey = iconKey, colorArgb = colorArgb))
        }
    }
}

private fun parseExportHiddenCategoriesJson(hiddenArray: JSONArray?): Set<HiddenCategory> {
    if (hiddenArray == null) return emptySet()
    return buildSet {
        for (index in 0 until hiddenArray.length()) {
            val item = hiddenArray.getJSONObject(index)
            val typeName = item.exportNonBlankString("type") ?: continue
            val name = item.exportNonBlankString("name")?.trim() ?: continue
            val type = TransactionType.valueOf(typeName)
            if (type == TransactionType.Transfer || name == Ledger.FallbackCategory) continue
            add(HiddenCategory(type = type, name = name))
        }
    }
}

private fun parseExportCategoryOrdersJson(ordersObject: JSONObject?): Map<TransactionType, List<String>> {
    if (ordersObject == null) return emptyMap()
    return buildMap {
        listOf(TransactionType.Expense, TransactionType.Income).forEach { orderType ->
            val list = ordersObject.exportOptionalArray(orderType.name)
            if (list != null) {
                val names = buildList {
                    for (index in 0 until list.length()) {
                        val raw = list.opt(index) as? String ?: continue
                        val trimmed = raw.trim()
                        if (trimmed.isNotEmpty()) add(trimmed)
                    }
                }.distinct()
                put(orderType, names)
            }
        }
    }
}

private fun parseExportBudgetsJson(
    budgetsArray: JSONArray?,
    digits: Int,
    onSkipped: () -> Unit,
): List<Budget> {
    if (budgetsArray == null) return emptyList()
    val explicitIds = buildSet {
        for (index in 0 until budgetsArray.length()) {
            val id = budgetsArray.getJSONObject(index).exportOptionalLong("id")
            if (id != null && id > 0) add(id)
        }
    }
    var nextId = (explicitIds.maxOrNull() ?: 0L) + 1L
    val usedIds = mutableSetOf<Long>()
    val seenCategories = mutableSetOf<String>()
    return buildList {
        for (index in 0 until budgetsArray.length()) {
            val item = budgetsArray.getJSONObject(index)
            val category = item.exportNonBlankString("category")?.trim()
            val amount = item.exportOptionalLong("amountMinor")
                ?: parseExportDecimalMinor(item.opt("amount"), digits, "budget amount")
            val startDateText = item.exportNonBlankString("startDate")
            if (category == null || amount == null || amount <= 0L || startDateText == null || !seenCategories.add(category.lowercase())) {
                onSkipped()
                continue
            }
            val startDate = LocalDate.parse(startDateText)
            val endDate = item.exportNonBlankString("endDate")?.let(LocalDate::parse)
            if (endDate?.isBefore(startDate) == true) {
                onSkipped()
                continue
            }
            val repeatsMonthly = item.exportOptionalBoolean("repeatsMonthly") ?: (endDate == null)
            val id = item.exportOptionalLong("id")?.takeIf { it > 0 && usedIds.add(it) }
                ?: nextId++.also(usedIds::add)
            add(
                Budget(
                    id = id,
                    category = category,
                    amount = amount,
                    startDate = startDate,
                    endDate = endDate,
                    repeatsMonthly = repeatsMonthly,
                ),
            )
        }
    }
}

private fun parseExportSubscriptionsJson(
    subscriptionsArray: JSONArray?,
    digits: Int,
    onSkipped: () -> Unit,
): List<Subscription> {
    if (subscriptionsArray == null) return emptyList()
    val explicitIds = buildSet {
        for (index in 0 until subscriptionsArray.length()) {
            val id = subscriptionsArray.getJSONObject(index).exportOptionalLong("id")
            if (id != null && id > 0) add(id)
        }
    }
    var nextId = (explicitIds.maxOrNull() ?: 0L) + 1L
    val usedIds = mutableSetOf<Long>()
    return buildList {
        for (index in 0 until subscriptionsArray.length()) {
            val item = subscriptionsArray.getJSONObject(index)
            val name = item.exportNonBlankString("name")?.trim()
            val category = item.exportNonBlankString("category")?.trim()
            val cycleText = item.exportNonBlankString("cycle")
            val startDateText = item.exportNonBlankString("startDate")
            val amount = item.exportOptionalLong("amountMinor")
                ?: parseExportDecimalMinor(item.opt("amount"), digits, "subscription amount")
            if (name == null || category == null || cycleText == null || startDateText == null || amount == null || amount <= 0L) {
                onSkipped()
                continue
            }
            val startDate = LocalDate.parse(startDateText)
            val endDate = item.exportNonBlankString("endDate")?.let(LocalDate::parse)
            if (endDate?.isBefore(startDate) == true) {
                onSkipped()
                continue
            }
            val walletId = item.exportOptionalLong("walletId")
            val cycle = SubscriptionCycle.valueOf(cycleText)
            val active = item.exportOptionalBoolean("active") ?: true
            val id = item.exportOptionalLong("id")?.takeIf { it > 0 && usedIds.add(it) }
                ?: nextId++.also(usedIds::add)
            add(
                Subscription(
                    id = id,
                    name = name,
                    amount = amount,
                    category = category,
                    cycle = cycle,
                    startDate = startDate,
                    endDate = endDate,
                    walletId = walletId,
                    active = active,
                ),
            )
        }
    }
}

private fun readExportPreferencesJson(
    obj: JSONObject?,
    fallbackMonthStartDay: Int?,
): BackupAppPreferences? {
    if (obj == null) return null
    val reminderObj = obj.exportOptionalObject("reminder")
    val reminder = reminderObj?.let { item ->
        BackupReminderPreferences(
            enabled = item.exportOptionalBoolean("enabled") ?: false,
            hour = item.exportOptionalInt("hour", 0..23) ?: 20,
            minute = item.exportOptionalInt("minute", 0..59) ?: 0,
            type = item.exportNonBlankString("type") ?: "ExpenseCheckIn",
            frequency = item.exportNonBlankString("frequency") ?: "Daily",
            weeklyDay = item.exportNonBlankString("weeklyDay") ?: "SUNDAY",
            alertStyle = item.exportNonBlankString("alertStyle") ?: "Standard",
            skipIfLoggedToday = item.exportOptionalBoolean("skipIfLoggedToday") ?: false,
            expenseCheckIn = item.exportOptionalBoolean("expenseCheckIn") ?: true,
            budgetAlerts = item.exportOptionalBoolean("budgetAlerts") ?: false,
            subscriptionAlerts = item.exportOptionalBoolean("subscriptionAlerts") ?: false,
            cardBillAlerts = item.exportOptionalBoolean("cardBillAlerts") ?: false,
            cardDueAlerts = item.exportOptionalBoolean("cardDueAlerts") ?: false,
            cardBillDaysBefore = item.exportOptionalInt("cardBillDaysBefore", 1..14)
                ?: item.exportOptionalInt("cardReminderDaysBefore", 1..14)
                ?: 1,
            cardDueDaysBefore = item.exportOptionalInt("cardDueDaysBefore", 1..14)
                ?: item.exportOptionalInt("cardReminderDaysBefore", 1..14)
                ?: 1,
            subscriptionDaysBefore = item.exportOptionalInt("subscriptionDaysBefore", 1..14) ?: 1,
            transactionReminders = readTransactionReminders(item.exportOptionalArray("transactionReminders")),
        )
    }
    val hasAvatarField = obj.has("avatarBase64")
    val avatarBase64 = obj.exportNonBlankString("avatarBase64")
    val includesAvatar = obj.exportOptionalBoolean("includesAvatar") ?: (hasAvatarField && avatarBase64 != null)
    val monthStart = obj.exportOptionalInt("monthStartDay", 1..31) ?: fallbackMonthStartDay?.coerceIn(1, 31)
    val primaryColorArgb = obj.exportOptionalColorArgb("primaryColorArgb")
    val secondaryColorArgb = obj.exportOptionalColorArgb("secondaryColorArgb")
    val hasPrimaryColor = obj.has("primaryColorArgb") && (obj.isNull("primaryColorArgb") || primaryColorArgb != null)
    val hasSecondaryColor = obj.has("secondaryColorArgb") && (obj.isNull("secondaryColorArgb") || secondaryColorArgb != null)
    val includesThemeColors = obj.exportOptionalBoolean("includesThemeColors") ?: (hasPrimaryColor || hasSecondaryColor)
    return BackupAppPreferences(
        profileName = obj.exportNonBlankString("profileName"),
        appearance = obj.exportNonBlankString("appearance"),
        refreshRate = obj.exportNonBlankString("refreshRate"),
        monthStartDay = monthStart,
        appLock = obj.exportOptionalBoolean("appLock"),
        expandWalletsOnScroll = obj.exportOptionalBoolean("expandWalletsOnScroll"),
        primaryColorArgb = primaryColorArgb,
        secondaryColorArgb = secondaryColorArgb,
        includesThemeColors = includesThemeColors,
        avatarBase64 = avatarBase64,
        includesAvatar = includesAvatar,
        reminder = reminder,
    )
}

private fun JSONObject.exportOptionalColorArgb(key: String): Long? {
    if (!has(key) || isNull(key)) return null
    return when (val value = get(key)) {
        is Int -> (value.toLong() or 0xFF000000L) and 0xFFFFFFFFL
        is Long -> (value or 0xFF000000L) and 0xFFFFFFFFL
        is String -> {
            val trimmed = value.trim()
            if (trimmed.isEmpty()) null else if (trimmed.startsWith("#")) {
                val hex = trimmed.removePrefix("#")
                val parsed = hex.toLongOrNull(16)
                    ?: throw IllegalArgumentException("Backup contains an invalid color in $key.")
                require(hex.length == 6 || hex.length == 8) {
                    "Backup contains an invalid color in $key."
                }
                (parsed or 0xFF000000L) and 0xFFFFFFFFL
            } else {
                val parsed = trimmed.toLongOrNull()
                    ?: throw IllegalArgumentException("Backup contains an invalid color in $key.")
                (parsed or 0xFF000000L) and 0xFFFFFFFFL
            }
        }
        else -> throw IllegalArgumentException("Backup contains an invalid color in $key.")
    }
}

