package com.buildsbyaman.spendsense.finance

import android.database.sqlite.SQLiteDatabase
import java.time.LocalDate

internal object LedgerSchema {
    const val Version = 14

    fun create(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE settings (currency TEXT NOT NULL, currency_symbol TEXT, currency_digits INTEGER)")
        db.execSQL("INSERT INTO settings (currency, currency_symbol, currency_digits) VALUES (?, NULL, NULL)", arrayOf("INR"))
        db.execSQL(CreateRates)
        db.execSQL(
            """
            CREATE TABLE wallet (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                type TEXT NOT NULL,
                opening_balance INTEGER NOT NULL,
                $NumberEndingColumn,
                $StatementDayColumn,
                $PaymentDueDayColumn,
                $EncryptedNumberColumn,
                position INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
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
        db.execSQL(CreateCustomCategories)
        db.execSQL(CreateHiddenCategories)
        db.execSQL(CreateCategoryOrders)
        db.execSQL(CreateBudgets)
        db.execSQL(CreateBudgetIndex)
        db.execSQL(CreateSubscriptions)
        db.execSQL(CreateSubscriptionIndex)
        db.execSQL(CreateSubscriptionAutoLog)
        db.execSQL(CreateSubscriptionAutoLogIndex)
        createQueryIndexes(db)
        db.execSQL(CreateRestoreState)
    }

    fun migrate(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        check(oldVersion in 1 until Version && newVersion == Version) {
            "No ledger migration from $oldVersion to $newVersion"
        }
        if (oldVersion == 1) {
            db.execSQL("ALTER TABLE wallet ADD COLUMN $NumberEndingColumn")
            db.execSQL("ALTER TABLE wallet ADD COLUMN $StatementDayColumn")
            db.execSQL("ALTER TABLE wallet ADD COLUMN $PaymentDueDayColumn")
        }
        if (oldVersion < 3) db.execSQL("ALTER TABLE wallet ADD COLUMN $EncryptedNumberColumn")
        if (oldVersion < 4) db.execSQL(CreateRates)
        if (oldVersion < 5) {
            db.execSQL("ALTER TABLE settings ADD COLUMN currency_symbol TEXT")
            db.execSQL("ALTER TABLE settings ADD COLUMN currency_digits INTEGER")
        }
        if (oldVersion < 6) {
            db.execSQL(CreateCustomCategories)
            db.execSQL(CreateHiddenCategories)
        }
        if (oldVersion < 7) {
            if (oldVersion >= 6) {
                db.execSQL("ALTER TABLE custom_category ADD COLUMN color_argb INTEGER")
            }
            db.execSQL(CreateCategoryOrders)
        }
        if (oldVersion < 8) {
            db.execSQL(CreateBudgets)
            db.execSQL(CreateBudgetIndex)
        } else if (oldVersion == 8) {
            db.execSQL("ALTER TABLE budget ADD COLUMN repeats_monthly INTEGER NOT NULL DEFAULT 1")
            db.execSQL("UPDATE budget SET repeats_monthly = 0 WHERE end_epoch_day IS NOT NULL")
        }
        if (oldVersion < 10) {
            db.execSQL(CreateSubscriptions)
            db.execSQL(CreateSubscriptionIndex)
        }
        if (oldVersion < 11) {
            db.execSQL("ALTER TABLE wallet ADD COLUMN position INTEGER NOT NULL DEFAULT 0")
            db.execSQL("UPDATE wallet SET position = id")
        }
        if (oldVersion < 12) createQueryIndexes(db)
        if (oldVersion < 13) db.execSQL(CreateRestoreState)
        if (oldVersion >= 10) {
            db.execSQL("ALTER TABLE subscription ADD COLUMN auto_log_from_epoch_day INTEGER NOT NULL DEFAULT 0")
        }
        db.execSQL("UPDATE subscription SET auto_log_from_epoch_day = ?", arrayOf<Any>(LocalDate.now().toEpochDay()))
        db.execSQL(CreateSubscriptionAutoLog)
        db.execSQL(CreateSubscriptionAutoLogIndex)
    }

    private const val CreateRestoreState =
        "CREATE TABLE pending_restore (id INTEGER PRIMARY KEY CHECK (id = 1), payload TEXT NOT NULL)"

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
            "auto_log_from_epoch_day INTEGER NOT NULL DEFAULT 0, " +
            "CHECK (end_epoch_day IS NULL OR end_epoch_day >= start_epoch_day))"
    private const val CreateSubscriptionIndex = "CREATE INDEX subscription_start ON subscription (start_epoch_day)"
    private const val CreateSubscriptionAutoLog =
        "CREATE TABLE subscription_auto_log (" +
            "subscription_id INTEGER NOT NULL REFERENCES subscription(id) ON DELETE CASCADE, " +
            "billing_epoch_day INTEGER NOT NULL, " +
            "transaction_id INTEGER REFERENCES ledger_entry(id) ON DELETE SET NULL, " +
            "PRIMARY KEY (subscription_id, billing_epoch_day))"
    private const val CreateSubscriptionAutoLogIndex =
        "CREATE INDEX subscription_auto_log_tx ON subscription_auto_log(transaction_id) WHERE transaction_id IS NOT NULL"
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
}
