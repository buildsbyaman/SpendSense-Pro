package com.buildsbyaman.spendsense.support

import org.junit.Assert.*
import org.junit.Test

class SupportTest {
    @Test fun reminderCooldownAndPendingState() {
        val week = 7L * 24 * 60 * 60 * 1000
        assertTrue(cooldownElapsed(0, 1000))
        assertFalse(cooldownElapsed(1000, week + 999))
        assertTrue(cooldownElapsed(1000, week + 1000))
        val pending = SupportState().afterQuery(pending = true, consuming = false)
        assertTrue(pending.purchasesChecked)
        assertTrue(pending.loadingCatalog().pendingPurchase)
        assertFalse(pending.afterQuery(pending = false, consuming = false).pendingPurchase)
    }

    @Test fun reopeningCatalogClearsTransientConfirmation() {
        assertNull(SupportState(notice = Notice.Thanks).loadingCatalog().notice)
        assertEquals(Notice.Pending, SupportState(notice = Notice.Pending).loadingCatalog().notice)
    }

    @Test fun recoveryClearsInterruptedCheckoutAndExpiredPendingState() {
        val checkout = SupportState(busy = true)
        assertFalse(checkout.afterQuery(pending = false, consuming = false).busy)
        assertTrue(checkout.afterQuery(pending = false, consuming = true).busy)
        val pending = checkout.afterQuery(pending = true, consuming = false)
        assertEquals(Notice.Pending, pending.notice)
        assertNull(pending.afterQuery(pending = false, consuming = false).notice)
        val thanks = SupportState(notice = Notice.Thanks)
        assertEquals(Notice.Thanks, thanks.afterQuery(false, false).notice)
    }

    @Test fun onlyCompletedSupportPurchasesAreConsumed() {
        val products = listOf("support_small")
        assertEquals(Action.Pending, purchaseAction(products, 2))
        assertEquals(Action.Consume, purchaseAction(products, 1))
        assertEquals(Action.Ignore, purchaseAction(products, 0))
        assertEquals(Action.Ignore, purchaseAction(listOf("other"), 1))
        assertEquals(Action.Ignore, purchaseAction(emptyList(), 1))
        assertEquals(Action.Ignore, purchaseAction(products + "other", 1))
    }

    @Test fun transientFailuresBackOffAndStop() {
        assertEquals(1000L, retryDelay(0))
        assertEquals(8000L, retryDelay(3))
        assertNull(retryDelay(5))
    }

    @Test fun cancellationAndConfigurationErrorsDoNotRetry() {
        assertEquals(Notice.Cancelled, failure(1))
        assertEquals(Notice.Configuration, failure(5))
        assertEquals(Notice.Owned, failure(7))
        assertEquals(Notice.Unavailable, failure(3))
        assertEquals(Notice.Retrying, failure(-1))
        assertEquals(Notice.Retrying, failure(12))
    }
}
