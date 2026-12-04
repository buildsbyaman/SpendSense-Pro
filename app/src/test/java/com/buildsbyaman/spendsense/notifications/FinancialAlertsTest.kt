package com.buildsbyaman.spendsense.notifications

import com.buildsbyaman.spendsense.finance.Budget
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Subscription
import com.buildsbyaman.spendsense.finance.SubscriptionCycle
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class FinancialAlertsTest {
    private val now = ZonedDateTime.parse("2026-12-03T20:00:00+05:30")
    private val today = now.toLocalDate()
    private val ledger = Ledger(
        currencyCode = "INR",
        wallets = emptyList(),
        transactions = listOf(
            Transaction(1, "Groceries", 1_000, TransactionType.Expense, "Food", now.toInstant(), 1),
        ),
        budgets = listOf(Budget(1, "Food", 1_000, today.minusDays(2))),
        subscriptions = listOf(
            Subscription(1, "Today", 100, "Bills", SubscriptionCycle.Monthly, today),
            Subscription(2, "Tomorrow", 200, "Bills", SubscriptionCycle.Monthly, today.plusDays(1)),
        ),
    )

    @Test
    fun enabledAlertsMatchTheBudgetAndPaymentDates() {
        val settings = ReminderSettings(
            enabled = true,
            budgetAlerts = true,
            subscriptionAlerts = true,
            recurringAlerts = true,
        )
        val result = financialAlertKeys(ledger, settings, now)
        assertEquals(
            setOf(FinancialAlert.Budget, FinancialAlert.Subscription, FinancialAlert.Recurring),
            result.keys,
        )
        assertEquals(today.toString(), result[FinancialAlert.Recurring])
        assertEquals(today.plusDays(1).toString(), result[FinancialAlert.Subscription])
        assertEquals(result, financialAlertKeys(ledger, settings, now.plusMinutes(5)))
    }

    @Test
    fun disabledAlertsAndPausedSubscriptionsAreExcluded() {
        val settings = ReminderSettings(enabled = true, recurringAlerts = true)
        assertEquals(emptyMap<FinancialAlert, String>(), financialAlertKeys(ledger, settings.copy(enabled = false), now))
        val paused = ledger.copy(subscriptions = ledger.subscriptions.map { it.copy(active = false) })
        assertEquals(emptyMap<FinancialAlert, String>(), financialAlertKeys(paused, settings, now))
    }
}
