package com.buildsbyaman.spendsense.finance

import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import kotlin.system.measureTimeMillis
import android.util.Log
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class LargeLedgerTest {
    @Test fun overviewSaveKeepsHistoryAndReturnsUpdatedBalance() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "large-ledger-${UUID.randomUUID()}.db"
        try {
            LedgerStore(context, name).use { store ->
                val wallet = store.saveWallet(Wallet(name = "Cash", type = WalletType.Cash, openingBalance = 100000))
                    .wallets.single()
                store.writableDatabase.execSQL(
                    """
                    WITH RECURSIVE entries(n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM entries WHERE n < 50000)
                    INSERT INTO ledger_entry(title, amount, type, category, date, wallet_id)
                    SELECT 'Seeded expense', 1, 'Expense', 'Food', n, ? FROM entries
                    """.trimIndent(),
                    arrayOf(wallet.id),
                )
                val overview: Ledger
                val saveMillis = measureTimeMillis {
                    overview = store.saveTransaction(
                    Transaction(title = "Last expense", amount = 3, type = TransactionType.Expense,
                        category = "Food", date = Instant.ofEpochMilli(50001), walletId = wallet.id),
                        includeTransactions = false,
                    )
                }
                Log.i("SpendSensePerformance", "50k entries overview save: $saveMillis ms")
                assertTrue(overview.transactions.isEmpty())
                assertEquals(49997L, overview.wallets.single().balance)
                val firstPage = store.entryPage(EntryQuery(), after = null, limit = 25)
                assertEquals("Last expense", firstPage.entries.first().title)
                assertEquals(25, firstPage.entries.size)
                val snapshot = store.snapshot().ledger
                assertEquals(50001, snapshot.transactions.size)
                assertEquals(overview.wallets, snapshot.wallets)
                val lightweightWallet = store.saveWallet(wallet.copy(name = "Renamed cash"), includeTransactions = false)
                assertTrue(lightweightWallet.transactions.isEmpty())
                assertEquals(49997L, lightweightWallet.wallets.single().balance)
                assertEquals(snapshot.transactions, store.load().transactions)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
