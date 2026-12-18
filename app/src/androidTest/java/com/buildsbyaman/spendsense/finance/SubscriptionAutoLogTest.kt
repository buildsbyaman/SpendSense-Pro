package com.buildsbyaman.spendsense.finance

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SubscriptionAutoLogTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    @Test
    fun syncDueSubscriptionsLogsOnceOnBillingDayWithoutBackfillOrDuplicates() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dbName = "sub-autolog-${UUID.randomUUID()}.db"
        try {
            LedgerStore(context, dbName).use { store ->
                val withWallet = store.saveWallet(
                    Wallet(name = "Main Bank", type = WalletType.Bank, openingBalance = 100_000L),
                )
                val walletId = withWallet.wallets.single().id
                val today = LocalDate.now(zone)

                val saved = store.saveSubscription(
                    Subscription(
                        name = "Music",
                        amount = 19_900L,
                        category = "Entertainment",
                        cycle = SubscriptionCycle.Monthly,
                        startDate = today.minusMonths(2),
                        walletId = walletId,
                        active = true,
                    ),
                )
                val subId = saved.subscriptions.single().id

                val firstLogged = store.syncDueSubscriptions(today, zone)
                assertEquals(1, firstLogged)
                val afterFirst = store.load()
                assertEquals(1, afterFirst.transactions.size)
                val loggedTx = afterFirst.transactions.single()
                assertEquals("Music", loggedTx.title)
                assertEquals(19_900L, loggedTx.amount)
                assertEquals(TransactionType.Expense, loggedTx.type)
                assertEquals("Entertainment", loggedTx.category)
                assertEquals(walletId, loggedTx.walletId)
                assertEquals(80_100L, afterFirst.wallets.single().balance)

                // Idempotent on repeat sync.
                assertEquals(0, store.syncDueSubscriptions(today, zone))
                assertEquals(1, store.load().transactions.size)

                // If user deletes the auto-logged transaction, it is not re-created for the same billing day.
                store.deleteTransaction(loggedTx.id)
                assertEquals(0, store.syncDueSubscriptions(today, zone))
                assertTrue(store.load().transactions.isEmpty())

                // Next month's billing date auto-logs cleanly.
                val nextMonth = today.plusMonths(1)
                assertEquals(1, store.syncDueSubscriptions(nextMonth, zone))
                assertEquals(1, store.load().transactions.size)

                // Paused subscription does not log, and reactivating does not backfill missed cycles.
                store.saveSubscription(saved.subscriptions.single().copy(active = false))
                val twoMonthsLater = today.plusMonths(2)
                assertEquals(0, store.syncDueSubscriptions(twoMonthsLater, zone))
                assertEquals(1, store.load().transactions.size)

                store.saveSubscription(saved.subscriptions.single().copy(active = true))
                val versionBeforeReactivationSync = store.autoLogVersion.value
                assertEquals(0, store.syncDueSubscriptions(twoMonthsLater.plusDays(1), zone))
                assertEquals(versionBeforeReactivationSync, store.autoLogVersion.value)

                // Verify subscription still exists.
                assertTrue(store.load().subscriptions.any { it.id == subId })
            }
        } finally {
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun syncDueSubscriptionsSkipsAlreadyLoggedMatchingExpenseAndRespectsFutureStartDate() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dbName = "sub-autolog-dedup-${UUID.randomUUID()}.db"
        try {
            LedgerStore(context, dbName).use { store ->
                val withWallet = store.saveWallet(
                    Wallet(name = "Card", type = WalletType.Card, openingBalance = 0L),
                )
                val walletId = withWallet.wallets.single().id
                val today = LocalDate.now(zone)

                store.saveTransaction(
                    Transaction(
                        title = "Cloud Storage",
                        amount = 13_000L,
                        type = TransactionType.Expense,
                        category = "Bills",
                        date = Instant.now(),
                        walletId = walletId,
                    ),
                )
                val afterSub = store.saveSubscription(
                    Subscription(
                        name = "Cloud Storage",
                        amount = 13_000L,
                        category = "Bills",
                        cycle = SubscriptionCycle.Monthly,
                        startDate = today.plusDays(3),
                        walletId = walletId,
                        active = true,
                    ),
                )
                assertEquals(1, afterSub.transactions.size)

                // Move startDate to today: existing matching Expense prevents duplicate.
                val sub = afterSub.subscriptions.single()
                store.saveSubscription(sub.copy(startDate = today))
                assertEquals(0, store.syncDueSubscriptions(today, zone))
                assertEquals(1, store.load().transactions.size)
            }
        } finally {
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun migrationFromVersion13AddsAutoLogWithoutBackfillingHistory() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dbName = "sub-v13-migration-${UUID.randomUUID()}.db"
        val today = LocalDate.now(zone)
        try {
            val v13Helper = object : SQLiteOpenHelper(context, dbName, null, 13) {
                override fun onCreate(db: SQLiteDatabase) {
                    db.execSQL("CREATE TABLE settings (currency TEXT NOT NULL, currency_symbol TEXT, currency_digits INTEGER)")
                    db.execSQL("INSERT INTO settings VALUES ('INR', NULL, NULL)")
                    db.execSQL("CREATE TABLE currency_rates (source TEXT, target TEXT, rate TEXT NOT NULL, PRIMARY KEY(source, target))")
                    db.execSQL("CREATE TABLE wallet (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, type TEXT NOT NULL, opening_balance INTEGER NOT NULL, number_ending TEXT, statement_day INTEGER, payment_due_day INTEGER, encrypted_number BLOB, position INTEGER NOT NULL DEFAULT 0)")
                    db.execSQL("CREATE TABLE ledger_entry (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, amount INTEGER NOT NULL CHECK (amount > 0), type TEXT NOT NULL, category TEXT NOT NULL, date INTEGER NOT NULL, wallet_id INTEGER NOT NULL REFERENCES wallet(id), destination_id INTEGER REFERENCES wallet(id))")
                    db.execSQL("CREATE TABLE custom_category (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, type TEXT NOT NULL, icon_key TEXT NOT NULL, color_argb INTEGER)")
                    db.execSQL("CREATE TABLE hidden_category (type TEXT NOT NULL, name TEXT NOT NULL, PRIMARY KEY(type, name))")
                    db.execSQL("CREATE TABLE category_order (type TEXT NOT NULL, category_name TEXT NOT NULL, position INTEGER NOT NULL, PRIMARY KEY(type, category_name))")
                    db.execSQL("CREATE TABLE budget (id INTEGER PRIMARY KEY AUTOINCREMENT, category TEXT NOT NULL UNIQUE COLLATE NOCASE, amount INTEGER NOT NULL, start_epoch_day INTEGER NOT NULL, end_epoch_day INTEGER, repeats_monthly INTEGER NOT NULL DEFAULT 1)")
                    db.execSQL("CREATE TABLE subscription (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, amount INTEGER NOT NULL, category TEXT NOT NULL, cycle TEXT NOT NULL, start_epoch_day INTEGER NOT NULL, end_epoch_day INTEGER, wallet_id INTEGER REFERENCES wallet(id) ON DELETE SET NULL, active INTEGER NOT NULL DEFAULT 1)")
                    db.execSQL("CREATE TABLE pending_restore (id INTEGER PRIMARY KEY CHECK (id = 1), payload TEXT NOT NULL)")
                }

                override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
            v13Helper.writableDatabase.use { db ->
                val walletId = db.insertOrThrow("wallet", null, ContentValues().apply {
                    put("name", "Bank")
                    put("type", "Bank")
                    put("opening_balance", 50_000L)
                    put("position", 0)
                })
                db.insertOrThrow("subscription", null, ContentValues().apply {
                    put("name", "Due Today")
                    put("amount", 5_000L)
                    put("category", "Bills")
                    put("cycle", "Monthly")
                    put("start_epoch_day", today.minusMonths(3).toEpochDay())
                    put("wallet_id", walletId)
                    put("active", 1)
                })
                db.insertOrThrow("subscription", null, ContentValues().apply {
                    put("name", "Past Due Last Week")
                    put("amount", 2_000L)
                    put("category", "Bills")
                    put("cycle", "Monthly")
                    put("start_epoch_day", today.minusDays(7).toEpochDay())
                    put("wallet_id", walletId)
                    put("active", 1)
                })
            }
            v13Helper.close()

            LedgerStore(context, dbName).use { store ->
                val logged = store.syncDueSubscriptions(today, zone)
                assertEquals(1, logged)
                val ledger = store.load()
                assertEquals(1, ledger.transactions.size)
                assertEquals("Due Today", ledger.transactions.single().title)
            }
        } finally {
            context.deleteDatabase(dbName)
        }
    }
}
