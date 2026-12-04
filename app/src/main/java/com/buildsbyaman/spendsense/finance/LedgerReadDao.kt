package com.buildsbyaman.spendsense.finance

import android.database.Cursor
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteDatabase
import java.time.Instant
import java.time.LocalDate

internal const val EntryColumns = "id, title, amount, type, category, date, wallet_id, destination_id"

internal fun Cursor.readTransaction() = Transaction(
    id = getLong(0),
    title = getString(1),
    amount = getLong(2),
    type = TransactionType.valueOf(getString(3)),
    category = getString(4),
    date = Instant.ofEpochMilli(getLong(5)),
    walletId = getLong(6),
    destinationId = if (isNull(7)) null else getLong(7),
)

internal fun SQLiteDatabase.readLedger(
    includeTransactions: Boolean = true,
    includeWalletBalances: Boolean = true,
): Ledger {
    val (currency, currencySymbol, currencyDigits) = rawQuery(
        "SELECT currency, currency_symbol, currency_digits FROM settings LIMIT 1",
        null,
    ).use {
        check(it.moveToFirst())
        Triple(
            it.getString(0),
            if (it.isNull(1)) null else it.getString(1),
            if (it.isNull(2)) null else it.getInt(2),
        )
    }
    val wallets = rawQuery(
        """
        SELECT id, name, type, opening_balance, number_ending, statement_day, payment_due_day
        FROM wallet ORDER BY position ASC, id ASC
        """.trimIndent(),
        null,
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add(
                    Wallet(
                        id = cursor.getLong(0),
                        name = cursor.getString(1),
                        type = WalletType.valueOf(cursor.getString(2)),
                        openingBalance = cursor.getLong(3),
                        numberEnding = cursor.getString(4),
                        statementDay = if (cursor.isNull(5)) null else cursor.getInt(5),
                        paymentDueDay = if (cursor.isNull(6)) null else cursor.getInt(6),
                    )
                )
            }
        }
    }
    val entries = if (includeTransactions) {
        rawQuery("SELECT $EntryColumns FROM ledger_entry ORDER BY date DESC, id DESC", null).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.readTransaction()) }
        }
    } else emptyList()
    val balancedWallets = when {
        !includeWalletBalances -> wallets
        includeTransactions -> calculateBalances(wallets, entries)
        else -> try {
            readWalletBalances(wallets)
        } catch (_: ArithmeticException) {
            readExactWalletBalances(wallets)
        } catch (error: SQLiteException) {
            if (error.message?.contains("integer overflow", ignoreCase = true) != true) throw error
            readExactWalletBalances(wallets)
        }
    }
    val allRates = rawQuery(
        "SELECT source, target, rate FROM currency_rates ORDER BY source ASC, target ASC",
        null,
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add(CurrencyRate(cursor.getString(0), cursor.getString(1), cursor.getString(2)))
            }
        }
    }
    val rates = allRates
        .filter { it.source == currency }
        .associate { it.target to it.rate }
    val customCategories = rawQuery(
        "SELECT id, name, type, icon_key, color_argb FROM custom_category ORDER BY id",
        null,
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add(
                    CustomCategory(
                        id = cursor.getLong(0),
                        name = cursor.getString(1),
                        type = TransactionType.valueOf(cursor.getString(2)),
                        iconKey = cursor.getString(3),
                        colorArgb = if (cursor.isNull(4)) null else cursor.getLong(4),
                    )
                )
            }
        }
    }
    val hiddenCategories = rawQuery(
        "SELECT type, name FROM hidden_category",
        null,
    ).use { cursor ->
        buildSet {
            while (cursor.moveToNext()) {
                add(
                    HiddenCategory(
                        type = TransactionType.valueOf(cursor.getString(0)),
                        name = cursor.getString(1),
                    )
                )
            }
        }
    }
    val categoryOrders = rawQuery(
        "SELECT type, category_name FROM category_order ORDER BY type, position ASC",
        null,
    ).use { cursor ->
        buildMap<TransactionType, MutableList<String>> {
            while (cursor.moveToNext()) {
                val orderType = TransactionType.valueOf(cursor.getString(0))
                getOrPut(orderType) { mutableListOf() }.add(cursor.getString(1))
            }
        }.mapValues { it.value.toList() }
    }
    val budgets = rawQuery(
        "SELECT id, category, amount, start_epoch_day, end_epoch_day, repeats_monthly FROM budget ORDER BY category COLLATE NOCASE ASC, id ASC",
        null,
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add(
                    Budget(
                        id = cursor.getLong(0),
                        category = cursor.getString(1),
                        amount = cursor.getLong(2),
                        startDate = LocalDate.ofEpochDay(cursor.getLong(3)),
                        endDate = if (cursor.isNull(4)) null else LocalDate.ofEpochDay(cursor.getLong(4)),
                        repeatsMonthly = cursor.getInt(5) != 0,
                    )
                )
            }
        }
    }
    val subscriptions = rawQuery(
        "SELECT id, name, amount, category, cycle, start_epoch_day, end_epoch_day, wallet_id, active FROM subscription ORDER BY name COLLATE NOCASE ASC, id ASC",
        null,
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add(
                    Subscription(
                        id = cursor.getLong(0),
                        name = cursor.getString(1),
                        amount = cursor.getLong(2),
                        category = cursor.getString(3),
                        cycle = SubscriptionCycle.valueOf(cursor.getString(4)),
                        startDate = LocalDate.ofEpochDay(cursor.getLong(5)),
                        endDate = if (cursor.isNull(6)) null else LocalDate.ofEpochDay(cursor.getLong(6)),
                        walletId = if (cursor.isNull(7)) null else cursor.getLong(7),
                        active = cursor.getInt(8) != 0,
                    )
                )
            }
        }
    }
    return Ledger(
        currencyCode = currency,
        wallets = balancedWallets,
        transactions = entries,
        currencyRates = rates,
        currencySymbol = currencySymbol,
        currencyDigits = currencyDigits,
        customCategories = customCategories,
        hiddenCategories = hiddenCategories,
        categoryOrders = categoryOrders,
        budgets = budgets,
        subscriptions = subscriptions,
        allCurrencyRates = allRates,
    )
}

private fun SQLiteDatabase.readWalletBalances(wallets: List<Wallet>): List<Wallet> {
    if (wallets.isEmpty()) return wallets
    val deltas = mutableMapOf<Long, Long>()
    rawQuery(
        """
        SELECT wallet_id, sum(CASE type WHEN 'Income' THEN amount ELSE -amount END)
        FROM ledger_entry GROUP BY wallet_id
        UNION ALL
        SELECT destination_id, sum(amount)
        FROM ledger_entry WHERE destination_id IS NOT NULL GROUP BY destination_id
        """.trimIndent(),
        null,
    ).use { rows ->
        while (rows.moveToNext()) {
            val id = rows.getLong(0)
            deltas[id] = Math.addExact(deltas[id] ?: 0L, rows.getLong(1))
        }
    }
    return wallets.map { it.copy(balance = Math.addExact(it.openingBalance, deltas[it.id] ?: 0L)) }
}

private fun SQLiteDatabase.readExactWalletBalances(wallets: List<Wallet>): List<Wallet> =
    rawQuery("SELECT $EntryColumns FROM ledger_entry", null).use { rows ->
        val entries = buildList { while (rows.moveToNext()) add(rows.readTransaction()) }
        calculateBalances(wallets, entries)
    }
