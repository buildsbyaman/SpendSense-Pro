package com.buildsbyaman.spendsense.finance

import android.content.Context
import android.database.sqlite.SQLiteDatabase

/** Historical schema fixtures reconstructed from the migration boundaries. Opening it through LedgerStore runs the live migration. */
internal fun createHistoricalLedger(context: Context, databaseName: String, version: Int) {
    require(version in 1..13)
    context.openOrCreateDatabase(databaseName, Context.MODE_PRIVATE, null).use { db ->
        val settingsExtras = if (version >= 5) ", currency_symbol TEXT, currency_digits INTEGER" else ""
        db.execSQL("CREATE TABLE settings (currency TEXT NOT NULL$settingsExtras)")
        db.execSQL("INSERT INTO settings (currency) VALUES ('INR')")
        if (version >= 4) db.execSQL(CreateRates)
        val walletColumns = buildList {
            add("id INTEGER PRIMARY KEY AUTOINCREMENT")
            add("name TEXT NOT NULL")
            add("type TEXT NOT NULL")
            add("opening_balance INTEGER NOT NULL")
            if (version >= 2) addAll(listOf(NumberEndingColumn, StatementDayColumn, PaymentDueDayColumn))
            if (version >= 3) add(EncryptedNumberColumn)
            if (version >= 11) add("position INTEGER NOT NULL DEFAULT 0")
        }
        db.execSQL("CREATE TABLE wallet (${walletColumns.joinToString()})")
        db.execSQL(
            """
            CREATE TABLE ledger_entry (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                amount INTEGER NOT NULL CHECK (amount > 0),
                type TEXT NOT NULL,
                category TEXT NOT NULL,
                date INTEGER NOT NULL,
                wallet_id INTEGER NOT NULL REFERENCES wallet(id),
                destination_id INTEGER REFERENCES wallet(id),
                CHECK (
                    (type = 'Transfer' AND destination_id IS NOT NULL AND wallet_id != destination_id)
                    OR (type IN ('Expense', 'Income') AND destination_id IS NULL)
                )
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX ledger_entry_date ON ledger_entry (date DESC, id DESC)")
        if (version >= 6) {
            db.execSQL(if (version == 6) CreateCustomCategories.replace("color_argb INTEGER, ", "") else CreateCustomCategories)
            db.execSQL(CreateHiddenCategories)
        }
        if (version >= 7) db.execSQL(CreateCategoryOrders)
        if (version >= 8) {
            db.execSQL(if (version == 8) CreateBudgets.replace("repeats_monthly INTEGER NOT NULL DEFAULT 1, ", "") else CreateBudgets)
            db.execSQL(CreateBudgetIndex)
            db.execSQL("INSERT INTO budget(category, amount, start_epoch_day, end_epoch_day) VALUES ('Food', 500, 0, 30)")
        }
        if (version >= 10) {
            db.execSQL(CreateSubscriptions)
            db.execSQL(CreateSubscriptionIndex)
        }
        if (version >= 12) createQueryIndexes(db)
        if (version >= 13) {
            db.execSQL("CREATE TABLE pending_restore (id INTEGER PRIMARY KEY CHECK (id = 1), payload TEXT NOT NULL)")
        }
        db.execSQL("INSERT INTO wallet (id, name, type, opening_balance) VALUES (1, 'Historic cash', 'Cash', 1000)")
        db.execSQL("INSERT INTO ledger_entry (title, amount, type, category, date, wallet_id) VALUES ('Historic expense', 100, 'Expense', 'Food', 0, 1)")
        if (version >= 10) {
            db.execSQL("INSERT INTO subscription(name, amount, category, cycle, start_epoch_day, wallet_id, active) VALUES ('Historic subscription', 200, 'Entertainment', 'Monthly', 0, 1, 0)")
        }
        db.version = version
    }
}

private fun createQueryIndexes(db: SQLiteDatabase) {
    db.execSQL("CREATE INDEX ledger_entry_wallet_date ON ledger_entry(wallet_id, date DESC, id DESC)")
    db.execSQL("CREATE INDEX ledger_entry_destination_date ON ledger_entry(destination_id, date DESC, id DESC) WHERE destination_id IS NOT NULL")
    db.execSQL("CREATE INDEX ledger_entry_category_type_date ON ledger_entry(category, type, date DESC, id DESC)")
    db.execSQL("CREATE INDEX ledger_entry_amount_date ON ledger_entry(amount DESC, date DESC, id DESC)")
    db.execSQL("CREATE INDEX subscription_wallet ON subscription(wallet_id)")
}

private const val CreateRates = "CREATE TABLE currency_rates (source TEXT, target TEXT, rate TEXT NOT NULL, PRIMARY KEY(source, target))"
private const val CreateCustomCategories =
    "CREATE TABLE custom_category (" +
        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
        "name TEXT NOT NULL, " +
        "type TEXT NOT NULL CHECK (type IN ('Expense', 'Income')), " +
        "icon_key TEXT NOT NULL, " +
        "color_argb INTEGER, " +
        "UNIQUE(type, name COLLATE NOCASE))"
private const val CreateHiddenCategories =
    "CREATE TABLE hidden_category (" +
        "type TEXT NOT NULL CHECK (type IN ('Expense', 'Income')), " +
        "name TEXT NOT NULL, " +
        "PRIMARY KEY(type, name))"
private const val CreateCategoryOrders =
    "CREATE TABLE category_order (" +
        "type TEXT NOT NULL CHECK (type IN ('Expense', 'Income')), " +
        "category_name TEXT NOT NULL, " +
        "position INTEGER NOT NULL, " +
        "PRIMARY KEY(type, category_name))"
private const val CreateBudgets =
    "CREATE TABLE budget (" +
        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
        "category TEXT NOT NULL UNIQUE COLLATE NOCASE, " +
        "amount INTEGER NOT NULL CHECK (amount > 0), " +
        "start_epoch_day INTEGER NOT NULL, " +
        "end_epoch_day INTEGER, " +
        "repeats_monthly INTEGER NOT NULL DEFAULT 1, " +
        "CHECK (end_epoch_day IS NULL OR end_epoch_day >= start_epoch_day))"
private const val CreateBudgetIndex = "CREATE INDEX budget_category ON budget (category)"
private const val CreateSubscriptions =
    "CREATE TABLE subscription (" +
        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
        "name TEXT NOT NULL, " +
        "amount INTEGER NOT NULL CHECK (amount > 0), " +
        "category TEXT NOT NULL, " +
        "cycle TEXT NOT NULL CHECK (cycle IN ('Weekly', 'Monthly', 'Quarterly', 'Yearly')), " +
        "start_epoch_day INTEGER NOT NULL, " +
        "end_epoch_day INTEGER, " +
        "wallet_id INTEGER REFERENCES wallet(id) ON DELETE SET NULL, " +
        "active INTEGER NOT NULL DEFAULT 1, " +
        "CHECK (end_epoch_day IS NULL OR end_epoch_day >= start_epoch_day))"
private const val CreateSubscriptionIndex = "CREATE INDEX subscription_start ON subscription (start_epoch_day)"
private const val NumberEndingColumn =
    "number_ending TEXT CHECK (number_ending IS NULL OR " +
        "(type IN ('Bank', 'Card') AND number_ending GLOB '[0-9][0-9][0-9][0-9]'))"
private const val StatementDayColumn =
    "statement_day INTEGER CHECK (statement_day IS NULL OR " +
        "(type = 'Card' AND statement_day BETWEEN 1 AND 31))"
private const val PaymentDueDayColumn =
    "payment_due_day INTEGER CHECK (payment_due_day IS NULL OR " +
        "(type = 'Card' AND payment_due_day BETWEEN 1 AND 31))"

private const val EncryptedNumberColumn =
    "encrypted_number BLOB CHECK (encrypted_number IS NULL OR type IN ('Bank', 'Card'))"
