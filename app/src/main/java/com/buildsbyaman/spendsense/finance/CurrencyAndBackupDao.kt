package com.buildsbyaman.spendsense.finance

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import java.math.BigDecimal
import java.time.LocalDate

internal fun SQLiteDatabase.updateCurrency(
    source: String,
    code: String,
    enteredRate: BigDecimal,
    convert: Boolean,
    customSymbol: String? = null,
    customDigits: Int? = null,
    inverseRate: BigDecimal? = null,
) {
    val previous = readLedger(includeTransactions = false, includeWalletBalances = false)
    require(previous.currencyCode == source) { "Currency changed. Reopen the selector." }
    val sameCode = source == code
    val normalizedSymbol = customSymbol?.trim()?.takeIf { it.isNotEmpty() }
    val metadataChanged = normalizedSymbol != previous.currencySymbol || customDigits != previous.currencyDigits
    require(!sameCode || (!convert && metadataChanged)) { "Choose a different currency or update its details." }
    require(enteredRate.signum() > 0 && enteredRate.precision() <= 24 && enteredRate.scale() in 0..16)
    if (inverseRate != null) {
        require(inverseRate.signum() > 0 && inverseRate.precision() <= 24 && inverseRate.scale() in 0..16)
    }
    val target = MoneyUnit(code, normalizedSymbol, customDigits)
    val rate = enteredRate.takeIf { convert }
    fun converted(amount: Long): Long = try {
        previous.unit.convert(amount, target, rate)
    } catch (_: ArithmeticException) {
        throw IllegalArgumentException("This currency needs fewer decimals. Choose conversion to allow rounding.")
    }
    for (wallet in previous.wallets) {
        execSQL("UPDATE wallet SET opening_balance=? WHERE id=?", arrayOf(converted(wallet.openingBalance), wallet.id))
    }
    compileStatement("UPDATE ledger_entry SET amount = ? WHERE id = ?").use { statement ->
        var afterId = Long.MIN_VALUE
        while (true) {
            val batch = rawQuery(
                "SELECT id, amount FROM ledger_entry WHERE id > ? ORDER BY id LIMIT 512",
                arrayOf(afterId.toString()),
            ).use { cursor ->
                buildList { while (cursor.moveToNext()) add(cursor.getLong(0) to cursor.getLong(1)) }
            }
            if (batch.isEmpty()) break
            for ((id, currentAmount) in batch) {
                val amount = converted(currentAmount)
                require(amount > 0) { "A transaction would round to zero. Choose a different rate or currency." }
                if (amount == currentAmount) continue
                statement.bindLong(1, amount)
                statement.bindLong(2, id)
                check(statement.executeUpdateDelete() == 1)
            }
            afterId = batch.last().first
        }
    }
    for (budget in previous.budgets) {
        val amount = converted(budget.amount)
        require(amount > 0) { "A budget would round to zero. Choose a different rate or currency." }
        execSQL("UPDATE budget SET amount=? WHERE id=?", arrayOf(amount, budget.id))
    }
    for (subscription in previous.subscriptions) {
        val amount = converted(subscription.amount)
        require(amount > 0) { "A subscription would round to zero. Choose a different rate or currency." }
        execSQL("UPDATE subscription SET amount=? WHERE id=?", arrayOf(amount, subscription.id))
    }
    if (!sameCode) {
        execSQL("INSERT OR REPLACE INTO currency_rates VALUES (?, ?, ?)", arrayOf(source, code, enteredRate.toPlainString()))
        if (inverseRate != null) {
            execSQL("INSERT OR REPLACE INTO currency_rates VALUES (?, ?, ?)", arrayOf(code, source, inverseRate.toPlainString()))
        }
    }
    val settingsValues = ContentValues().apply {
        put("currency", code)
        if (normalizedSymbol != null) put("currency_symbol", normalizedSymbol) else putNull("currency_symbol")
        if (customDigits != null) put("currency_digits", customDigits) else putNull("currency_digits")
    }
    update("settings", settingsValues, null, null)
}

internal fun SQLiteDatabase.replaceWithBackup(
    backup: Ledger,
    walletNumbers: Map<Long, String> = emptyMap(),
    today: LocalDate = LocalDate.now(),
) {
    validateRestoredLedger(backup)
    backup.validateWalletNumbers(walletNumbers)
    delete("subscription_auto_log", null, null)
    delete("ledger_entry", null, null)
    delete("subscription", null, null)
    delete("wallet", null, null)
    delete("custom_category", null, null)
    delete("hidden_category", null, null)
    delete("category_order", null, null)
    delete("budget", null, null)
    delete("currency_rates", null, null)
    val settingsValues = ContentValues().apply {
        put("currency", backup.currencyCode)
        put("currency_symbol", backup.currencySymbol)
        if (backup.currencyDigits != null) put("currency_digits", backup.currencyDigits) else putNull("currency_digits")
    }
    update("settings", settingsValues, null, null)
    for (rateEntry in backup.effectiveCurrencyRates()) {
        insertOrThrow("currency_rates", null, ContentValues().apply {
            put("source", rateEntry.source)
            put("target", rateEntry.target)
            put("rate", rateEntry.rate)
        })
    }
    backup.wallets.forEachIndexed { index, wallet ->
        require(wallet.id > 0 && wallet.name.isNotBlank())
        val values = ContentValues().apply {
            put("id", wallet.id)
            put("name", wallet.name)
            put("type", wallet.type.name)
            put("opening_balance", wallet.openingBalance)
            put("number_ending", wallet.numberEnding)
            put("statement_day", wallet.statementDay)
            put("payment_due_day", wallet.paymentDueDay)
            put("position", index)
            walletNumbers[wallet.id]?.let { put("encrypted_number", WalletNumberCipher.encrypt(it)) }
        }
        insertOrThrow("wallet", null, values)
    }
    for (entry in backup.transactions) {
        require(entry.id > 0)
        val values = ContentValues().apply {
            put("id", entry.id)
            put("title", entry.title)
            put("amount", entry.amount)
            put("type", entry.type.name)
            put("category", entry.category)
            put("date", entry.date.toEpochMilli())
            put("wallet_id", entry.walletId)
            put("destination_id", entry.destinationId)
        }
        insertOrThrow("ledger_entry", null, values)
    }
    for (category in backup.customCategories) {
        insertOrThrow("custom_category", null, ContentValues().apply {
            put("id", category.id)
            put("name", category.name)
            put("type", category.type.name)
            put("icon_key", category.iconKey)
            put("color_argb", category.colorArgb)
        })
    }
    for (hidden in backup.hiddenCategories) {
        insertOrThrow("hidden_category", null, ContentValues().apply {
            put("type", hidden.type.name)
            put("name", hidden.name)
        })
    }
    for ((orderType, orderedNames) in backup.categoryOrders) {
        orderedNames.forEachIndexed { index, name ->
            insertOrThrow("category_order", null, ContentValues().apply {
                put("type", orderType.name)
                put("category_name", name)
                put("position", index)
            })
        }
    }
    for (budget in backup.budgets) {
        insertOrThrow("budget", null, ContentValues().apply {
            put("id", budget.id)
            put("category", budget.category)
            put("amount", budget.amount)
            put("start_epoch_day", budget.startDate.toEpochDay())
            put("end_epoch_day", budget.endDate?.toEpochDay())
            put("repeats_monthly", if (budget.repeatsMonthly) 1 else 0)
        })
    }
    for (subscription in backup.subscriptions) {
        insertOrThrow("subscription", null, ContentValues().apply {
            put("id", subscription.id)
            put("name", subscription.name)
            put("amount", subscription.amount)
            put("category", subscription.category)
            put("cycle", subscription.cycle.name)
            put("start_epoch_day", subscription.startDate.toEpochDay())
            put("end_epoch_day", subscription.endDate?.toEpochDay())
            put("wallet_id", subscription.walletId)
            put("active", if (subscription.active) 1 else 0)
            put("auto_log_from_epoch_day", maxOf(subscription.startDate, today).toEpochDay())
        })
    }
}

internal fun SQLiteDatabase.clearAllLedgerData() {
    delete("pending_restore", null, null)
    delete("subscription_auto_log", null, null)
    delete("ledger_entry", null, null)
    delete("subscription", null, null)
    delete("wallet", null, null)
    delete("custom_category", null, null)
    delete("hidden_category", null, null)
    delete("category_order", null, null)
    delete("budget", null, null)
    delete("currency_rates", null, null)
    val settingsValues = ContentValues().apply {
        put("currency", "INR")
        putNull("currency_symbol")
        putNull("currency_digits")
    }
    update("settings", settingsValues, null, null)
}
