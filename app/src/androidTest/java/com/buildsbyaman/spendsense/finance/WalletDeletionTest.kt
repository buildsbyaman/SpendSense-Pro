package com.buildsbyaman.spendsense.finance

import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class WalletDeletionTest {
    @Test fun deletionCanMoveSubscriptionsOrPauseThem() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "wallet-deletion-${UUID.randomUUID()}.db"
        try {
            LedgerStore(context, name).use { store ->
                val first = store.saveWallet(Wallet(name = "First", type = WalletType.Cash, openingBalance = 0)).wallets.single()
                val second = store.saveWallet(Wallet(name = "Second", type = WalletType.Cash, openingBalance = 0))
                    .wallets.single { it.id != first.id }
                store.saveSubscription(Subscription(
                    name = "Music", amount = 100, category = "Entertainment",
                    cycle = SubscriptionCycle.Monthly, startDate = LocalDate.now().plusDays(1),
                    walletId = first.id,
                ))
                val moved = store.deleteWallet(first.id, second.id)
                assertEquals(second.id, moved.subscriptions.single().walletId)
                val paused = store.deleteWallet(second.id)
                assertEquals(null, paused.subscriptions.single().walletId)
                assertFalse(paused.subscriptions.single().active)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
