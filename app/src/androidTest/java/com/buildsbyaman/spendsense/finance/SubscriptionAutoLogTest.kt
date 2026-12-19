package com.buildsbyaman.spendsense.finance

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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
    private val first = LocalDate.of(2024, 1, 31)

    private fun withStore(test: suspend LedgerStore.(Long) -> Unit) = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dbName = "sub-autolog-${UUID.randomUUID()}.db"
        try {
            LedgerStore(context, dbName).use { store ->
                val ledger = store.saveWallet(Wallet(name = "Main Bank", type = WalletType.Bank, openingBalance = 100_000L))
                store.test(ledger.wallets.single().id)
            }
        } finally {
            context.deleteDatabase(dbName)
        }
    }

    private fun subscription(walletId: Long) = Subscription(
        name = "Music",
        amount = 19_900L,
        category = "Entertainment",
        startDate = first,
        walletId = walletId,
    )

    @Test
    fun savingLogsTodayImmediatelyAndNeverRecreatesDeletedOccurrence() = withStore { wallet ->
        // The public save API uses the device clock. Weekly recurrence avoids month-end drift.
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val saved = saveSubscription(
            subscription(wallet).copy(startDate = today.minusWeeks(2), cycle = SubscriptionCycle.Weekly),
        )
        val expense = saved.transactions.single()
        assertEquals("Music", expense.title)
        assertEquals(19_900L, expense.amount)
        assertEquals(TransactionType.Expense, expense.type)
        assertEquals("Entertainment", expense.category)
        assertEquals(wallet, expense.walletId)
        assertEquals(80_100L, saved.wallets.single().balance)
        assertEquals(0, syncDueSubscriptions(today, zone))
        deleteTransaction(expense.id)
        assertEquals(0, syncDueSubscriptions(today, zone))
        assertTrue(load().transactions.isEmpty())
        assertEquals(1, syncDueSubscriptions(today.plusWeeks(1), zone))
    }

    @Test
    fun identicalSubscriptionsHaveDistinctExpensesAndIndependentDeletionMarkers() = withStore { wallet ->
        repeat(2) { writableDatabase.upsertSubscription(subscription(wallet), first) }
        assertEquals(2, syncDueSubscriptions(first, zone))
        assertEquals(0, syncDueSubscriptions(first, zone))
        val expenses = load().transactions
        assertEquals(2, expenses.size)
        deleteTransaction(expenses.first().id)
        assertEquals(0, syncDueSubscriptions(first, zone))
        assertEquals(1, load().transactions.size)
        assertEquals(2, syncDueSubscriptions(first.plusMonths(1), zone))
    }

    @Test
    fun eachManualExpenseCanCoverOnlyOneMatchingSubscription() = withStore { wallet ->
        val date = first.atTime(12, 0).atZone(zone).toInstant()
        repeat(2) {
            saveTransaction(Transaction(
                title = " music ", amount = 19_900L, type = TransactionType.Expense,
                category = "Entertainment", date = date, walletId = wallet,
            ))
        }
        repeat(3) { writableDatabase.upsertSubscription(subscription(wallet), first) }
        assertEquals(0, syncDueSubscriptions(first.minusDays(1), zone))
        assertEquals(1, syncDueSubscriptions(first, zone))
        assertEquals(3, load().transactions.size)
        assertEquals(0, syncDueSubscriptions(first, zone))
        writableDatabase.rawQuery("SELECT COUNT(DISTINCT transaction_id) FROM subscription_auto_log", null).use {
            assertTrue(it.moveToFirst())
            assertEquals(3, it.getInt(0))
        }
    }

    @Test
    fun changingCycleDoesNotGenerateEarlierWeeklyCharges() = withStore { wallet ->
        writableDatabase.upsertSubscription(subscription(wallet), first)
        assertEquals(1, syncDueSubscriptions(first, zone))
        val existing = load().subscriptions.single()
        val editDay = first.plusWeeks(3)
        writableDatabase.upsertSubscription(existing.copy(cycle = SubscriptionCycle.Weekly), editDay)
        assertEquals(1, syncDueSubscriptions(editDay, zone))
        assertEquals(2, load().transactions.size)
        assertEquals(0, syncDueSubscriptions(editDay, zone))
    }

    @Test
    fun editsOnlyAffectFutureExpensesAndLeaveSettledDatesAlone() = withStore { wallet ->
        writableDatabase.upsertSubscription(subscription(wallet), first)
        assertEquals(1, syncDueSubscriptions(first, zone))
        val settled = load().transactions.single()
        val changed = load().subscriptions.single().copy(name = "Cloud", category = "Bills", amount = 9_000L)
        val editDay = first.plusMonths(2)
        writableDatabase.upsertSubscription(changed, editDay)
        assertEquals(1, syncDueSubscriptions(editDay, zone))
        assertTrue(settled in load().transactions)
        val latest = load().transactions.single { it.id != settled.id }
        assertEquals("Cloud", latest.title)
        assertEquals("Bills", latest.category)
        assertEquals(9_000L, latest.amount)
        writableDatabase.upsertSubscription(changed.copy(amount = 8_000L), editDay)
        assertEquals(0, syncDueSubscriptions(editDay, zone))
        assertTrue(latest in load().transactions)
    }

    @Test
    fun walletChangeAndReassignmentDoNotBackfillMissedPayments() = withStore { wallet ->
        val second = saveWallet(Wallet(name = "Card", type = WalletType.Card, openingBalance = 0L))
            .wallets.single { it.id != wallet }.id
        writableDatabase.upsertSubscription(subscription(wallet), first)
        assertEquals(1, syncDueSubscriptions(first, zone))
        val existing = load().subscriptions.single()
        val editDay = first.plusMonths(2).plusDays(1)
        writableDatabase.upsertSubscription(existing.copy(walletId = second), editDay)
        assertEquals(0, syncDueSubscriptions(editDay, zone))
        assertEquals(wallet, load().transactions.single().walletId)
        assertEquals(1, syncDueSubscriptions(first.plusMonths(3), zone))
        assertEquals(1, load().transactions.count { it.walletId == second })
        deleteWallet(second)
        writableDatabase.upsertSubscription(existing, first.plusMonths(6))
        assertEquals(1, syncDueSubscriptions(first.plusMonths(6), zone))
        assertEquals(2, load().transactions.size)
    }

    @Test
    fun reactivationSkipsPausedDatesWithoutChangingVersion() = withStore { wallet ->
        writableDatabase.upsertSubscription(subscription(wallet), first)
        assertEquals(1, syncDueSubscriptions(first, zone))
        val existing = load().subscriptions.single()
        writableDatabase.upsertSubscription(existing.copy(active = false), first.plusDays(1))
        assertEquals(0, syncDueSubscriptions(first.plusMonths(1), zone))
        val resumeDay = first.plusMonths(2).plusDays(1)
        writableDatabase.upsertSubscription(existing, resumeDay)
        val version = autoLogVersion.value
        assertEquals(0, syncDueSubscriptions(resumeDay, zone))
        assertEquals(version, autoLogVersion.value)
        assertEquals(1, syncDueSubscriptions(first.plusMonths(3), zone))
    }

    @Test
    fun migrationFromVersion13AddsAutoLogWithoutBackfillingHistory() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dbName = "sub-v13-migration-${UUID.randomUUID()}.db"
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone).plusDays(2)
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
                    put("cycle", "Weekly")
                    put("start_epoch_day", today.minusWeeks(3).toEpochDay())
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
