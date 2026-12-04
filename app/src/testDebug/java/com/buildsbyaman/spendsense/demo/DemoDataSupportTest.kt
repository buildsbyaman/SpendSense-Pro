package com.buildsbyaman.spendsense.demo

import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.finance.calculateBalances
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoDataSupportTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val fixedNow = ZonedDateTime.of(2026, 12, 2, 11, 15, 0, 0, zone)

    @Test
    fun demoLedgerPopulatesAllWalletTypesAndTransactionTypes() {
        val ledger = DemoDataSupport.buildDemoLedger(currencyCode = "INR", now = fixedNow)

        assertEquals("INR", ledger.currencyCode)
        assertEquals(WalletType.entries.toSet(), ledger.wallets.map { it.type }.toSet())
        assertEquals(TransactionType.entries.toSet(), ledger.transactions.map { it.type }.toSet())
        assertTrue(ledger.transactions.all { it.amount > 0L })

        val walletIds = ledger.wallets.map { it.id }.toSet()
        ledger.transactions.forEach { entry ->
            assertTrue(entry.walletId in walletIds)
            if (entry.type == TransactionType.Transfer) {
                assertNotNull(entry.destinationId)
                assertTrue(entry.destinationId in walletIds)
                assertTrue(entry.destinationId != entry.walletId)
            }
        }

        // Bank, Digital, and Cash wallets keep non-negative balances after demo activity
        ledger.wallets.filter { it.type != WalletType.Card }.forEach { wallet ->
            assertTrue("Expected positive balance for ${wallet.name}", wallet.balance > 0L)
        }
    }

    @Test
    fun demoLedgerSupportsZeroDecimalAndStandardDecimalCurrencies() {
        val usd = DemoDataSupport.buildDemoLedger(currencyCode = "USD", now = fixedNow)
        val jpy = DemoDataSupport.buildDemoLedger(currencyCode = "JPY", now = fixedNow)

        assertEquals(0, jpy.unit.digits)
        assertEquals(2, usd.unit.digits)
        assertTrue(jpy.transactions.all { it.amount > 0L })
        assertTrue(usd.transactions.all { it.amount > 0L })
    }

    @Test
    fun demoLedgerMatchesCalculatedBalancesAndCurrentMonthSummary() {
        val ledger = DemoDataSupport.buildDemoLedger(currencyCode = "INR", now = fixedNow)
        val recalculated = calculateBalances(ledger.wallets, ledger.transactions)
        assertEquals(ledger.wallets.map { it.balance }, recalculated.map { it.balance })

        val summary = ledger.homeSummary(ledger.reportingMonth(fixedNow.toLocalDate()), zone)
        assertTrue(summary.income > 0L)
        assertTrue(summary.expenses > 0L)
        assertEquals(20, summary.recent.size)
        val transactionsByDate = ledger.transactions.groupBy { it.date.atZone(zone).toLocalDate() }
        val firstDay = LocalDate.of(2026, 1, 1)
        val expectedDates = List(firstDay.lengthOfYear()) { firstDay.plusDays(it.toLong()) }.toSet()
        assertEquals(expectedDates, transactionsByDate.keys)
        assertTrue(transactionsByDate.values.all { it.size >= 12 })
        assertEquals(ledger.transactions.size, ledger.transactions.map { it.id }.toSet().size)

        val transactionsByMonth = transactionsByDate.entries.groupBy { YearMonth.from(it.key) }
        transactionsByMonth.values.forEach { dates ->
            assertEquals(
                TransactionType.entries.toSet(),
                dates.flatMap { it.value }.map { it.type }.toSet(),
            )
        }
        assertEquals(ledger.wallets.sumOf { it.balance }, summary.balance)
    }
}
