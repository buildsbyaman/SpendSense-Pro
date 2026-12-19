package com.buildsbyaman.spendsense.finance

import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionUndoTest {
    @Test fun undoRestoresTransferAndBothBalances() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "undo-${UUID.randomUUID()}.db"
        try {
            LedgerStore(context, name).use { store ->
                val from = store.saveWallet(Wallet(name = "From", type = WalletType.Cash, openingBalance = 900)).wallets.single()
                val to = store.saveWallet(Wallet(name = "To", type = WalletType.Cash, openingBalance = 100))
                    .wallets.single { it.id != from.id }
                val saved = store.saveTransaction(Transaction(
                    title = "Transfer", amount = 300, type = TransactionType.Transfer, category = "Transfer",
                    date = Instant.parse("2026-01-05T01:02:03Z"), walletId = from.id, destinationId = to.id,
                ))
                val (removed, undo) = store.deleteTransactionWithUndo(saved.transactions.single().id)
                assertEquals(0, removed.transactions.size)
                assertEquals(listOf(900L, 100L), removed.wallets.map { it.balance })
                val restored = store.undoTransactionDeletion(undo)
                assertEquals(saved.transactions, restored.transactions)
                assertEquals(saved.wallets, restored.wallets)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
