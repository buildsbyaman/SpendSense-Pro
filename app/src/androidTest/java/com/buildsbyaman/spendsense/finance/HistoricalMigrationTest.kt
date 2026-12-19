package com.buildsbyaman.spendsense.finance

import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class HistoricalMigrationTest {
    @Test fun upgradesPreserveWalletsAndTransactions() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        for (version in 1..13) {
            val name = "migration-$version-${UUID.randomUUID()}.db"
            try {
                createHistoricalLedger(context, name, version)
                LedgerStore(context, name).use { store ->
                    val ledger = store.load()
                    assertEquals("schema $version", LedgerSchema.Version, store.readableDatabase.version)
                    assertEquals("schema $version", 900L, ledger.wallets.single().balance)
                    assertEquals("schema $version", "Historic expense", ledger.transactions.single().title)
                    if (version >= 8) {
                        assertEquals("schema $version", 500L, ledger.budgets.single().amount)
                        assertEquals("schema $version", version >= 9, ledger.budgets.single().repeatsMonthly)
                    }
                    if (version >= 10) {
                        assertEquals("schema $version", "Historic subscription", ledger.subscriptions.single().name)
                    }
                    store.readableDatabase.rawQuery("PRAGMA foreign_key_check", null).use {
                        assertFalse("schema $version has invalid foreign keys", it.moveToFirst())
                    }
                }
            } finally {
                context.deleteDatabase(name)
            }
        }
    }
}
