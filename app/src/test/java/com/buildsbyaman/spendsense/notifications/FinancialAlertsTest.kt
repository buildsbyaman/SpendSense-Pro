package com.buildsbyaman.spendsense.notifications

import com.buildsbyaman.spendsense.finance.Budget
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Subscription
import com.buildsbyaman.spendsense.finance.SubscriptionCycle
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        )
        val result = financialAlertKeys(ledger, settings, now)
        assertEquals(
            setOf(FinancialAlert.Budget, FinancialAlert.Subscription),
            result.keys,
        )
        assertEquals(today.plusDays(1).toString(), result[FinancialAlert.Subscription])
        assertEquals(result, financialAlertKeys(ledger, settings, now.plusMinutes(5)))
    }

    @Test
    fun disabledAlertsAndPausedSubscriptionsAreExcluded() {
        val settings = ReminderSettings(enabled = true, subscriptionAlerts = true)
        assertEquals(emptyMap<FinancialAlert, String>(), financialAlertKeys(ledger, settings.copy(enabled = false), now))
        val paused = ledger.copy(subscriptions = ledger.subscriptions.map { it.copy(active = false) })
        assertEquals(emptyMap<FinancialAlert, String>(), financialAlertKeys(paused, settings, now))
    }

    @Test
    fun subscriptionAlertsSupportCustomizableDaysBefore() {
        val threeDaysBefore = ReminderSettings(
            enabled = true,
            subscriptionAlerts = true,
            subscriptionDaysBefore = 3,
        )
        val subLedger = ledger.copy(
            subscriptions = listOf(
                Subscription(3, "Music", 199, "Bills", SubscriptionCycle.Monthly, today.plusDays(3)),
            ),
        )
        val result = financialAlertKeys(subLedger, threeDaysBefore, now)
        assertEquals(mapOf(FinancialAlert.Subscription to today.plusDays(3).toString()), result)
        assertEquals(
            emptyMap<FinancialAlert, String>(),
            financialAlertKeys(subLedger, threeDaysBefore.copy(subscriptionDaysBefore = 2), now),
        )
    }

    @Test
    fun weeklySubscriptionUsesTargetDateEvenAcrossEarlierOccurrences() {
        for (leadDays in 1..14) {
            val due = today.plusDays(leadDays.toLong())
            val weekly = Subscription(3, "Music", 199, "Bills", SubscriptionCycle.Weekly, due.minusWeeks(3))
            val reminders = ReminderSettings(enabled = true, subscriptionAlerts = true, subscriptionDaysBefore = leadDays)
            fun keys(subscription: Subscription) =
                financialAlertKeys(ledger.copy(subscriptions = listOf(subscription)), reminders, now)

            assertEquals(due.toString(), keys(weekly)[FinancialAlert.Subscription])
            assertTrue(keys(weekly.copy(endDate = due.minusDays(1))).isEmpty())
            assertTrue(keys(weekly.copy(active = false)).isEmpty())
            assertTrue(keys(weekly.copy(startDate = due.minusWeeks(3).plusDays(1))).isEmpty())
        }
    }

    @Test
    fun cardBillingAlertsSupportBillOnlyDueOnlyAndBothWithSeparateDaysBefore() {
        val card = Wallet(
            id = 7,
            name = "Everyday Card",
            type = WalletType.Card,
            openingBalance = 0L,
            numberEnding = "9014",
            statementDay = 6,
            paymentDueDay = 9,
        )
        val bankWithStaleDates = Wallet(
            id = 8,
            name = "Main Bank",
            type = WalletType.Bank,
            openingBalance = 0L,
            statementDay = 6,
            paymentDueDay = 9,
        )
        val cardLedger = ledger.copy(wallets = listOf(card, bankWithStaleDates))
        val checkDate = LocalDate.of(2026, 12, 3)

        val billOnly = ReminderSettings(
            enabled = true,
            cardBillAlerts = true,
            cardDueAlerts = false,
            cardBillDaysBefore = 3,
            cardDueDaysBefore = 6,
        )
        val billAlerts = cardBillingAlertsDue(cardLedger, billOnly, checkDate, Locale.US)
        assertEquals(listOf(FinancialAlert.CardBill), billAlerts.map { it.alert })
        assertEquals("Everyday Card · Bill date", billAlerts.single().title)
        assertEquals("Bill date (•••• 9014) is in 3 days (6 Dec).", billAlerts.single().body)
        assertEquals("card-bill:7", billAlerts.single().tag)

        val dueOnly = billOnly.copy(cardBillAlerts = false, cardDueAlerts = true)
        val dueAlerts = cardBillingAlertsDue(cardLedger, dueOnly, checkDate, Locale.US)
        assertEquals(listOf(FinancialAlert.CardDue), dueAlerts.map { it.alert })
        assertEquals("Everyday Card · Due date", dueAlerts.single().title)
        assertEquals("Payment due date (•••• 9014) is in 6 days (9 Dec).", dueAlerts.single().body)

        val both = billOnly.copy(cardBillAlerts = true, cardDueAlerts = true)
        val bothAlerts = cardBillingAlertsDue(cardLedger, both, checkDate, Locale.US)
        assertEquals(setOf(FinancialAlert.CardBill, FinancialAlert.CardDue), bothAlerts.map { it.alert }.toSet())
        assertTrue(both.hasLedgerAlerts())
    }

    @Test
    fun cardBillingAlertsHandleMonthBoundaryAndShortMonthClamping() {
        val crossMonthCard = Wallet(
            id = 10,
            name = "Travel Card",
            type = WalletType.Card,
            openingBalance = 0L,
            statementDay = 31,
            paymentDueDay = 2,
        )
        val testLedger = ledger.copy(wallets = listOf(crossMonthCard))

        val crossMonthSettings = ReminderSettings(
            enabled = true,
            cardDueAlerts = true,
            cardDueDaysBefore = 3,
        )
        val crossMonthAlerts = cardBillingAlertsDue(
            testLedger,
            crossMonthSettings,
            LocalDate.of(2027, 1, 30),
            Locale.US,
        )
        assertEquals(1, crossMonthAlerts.size)
        assertEquals(LocalDate.of(2027, 2, 2), crossMonthAlerts.single().occurrenceDate)

        val clampedFebSettings = ReminderSettings(
            enabled = true,
            cardBillAlerts = true,
            cardBillDaysBefore = 2,
        )
        val clampedFebAlerts = cardBillingAlertsDue(
            testLedger,
            clampedFebSettings,
            LocalDate.of(2027, 2, 26),
            Locale.US,
        )
        assertEquals(1, clampedFebAlerts.size)
        assertEquals(LocalDate.of(2027, 2, 28), clampedFebAlerts.single().occurrenceDate)
    }
}
