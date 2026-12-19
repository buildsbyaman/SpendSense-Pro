package com.buildsbyaman.spendsense.finance

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnalyticsTest {
    private val zone = ZoneId.of("UTC")

    private fun instant(month: Int, day: Int) =
        LocalDate.of(2026, month, day).atTime(12, 0).atZone(zone).toInstant()

    @Test
    fun byMonthExcludesTransfersComputesSlicesSharesAndDelta() {
        val wallets = listOf(
            Wallet(1L, "Bank", WalletType.Bank, 100_000L),
            Wallet(2L, "Card", WalletType.Card, 0L),
        )
        val transactions = listOf(
            // Dec 2026
            Transaction(1L, "Salary", 100_000L, TransactionType.Income, "Salary", instant(12, 1), 1L),
            Transaction(2L, "Rent", 30_000L, TransactionType.Expense, "Bills", instant(12, 2), 1L),
            Transaction(3L, "Dinner", 10_000L, TransactionType.Expense, "Food & drink", instant(12, 3), 2L),
            Transaction(4L, "Coffee", 10_000L, TransactionType.Expense, "Food & drink", instant(12, 4), 2L),
            Transaction(5L, "Card pay", 20_000L, TransactionType.Transfer, "Transfer", instant(12, 5), 1L, 2L),
            // Nov 2026
            Transaction(6L, "Nov Rent", 40_000L, TransactionType.Expense, "Bills", instant(11, 2), 1L),
            Transaction(7L, "Nov Salary", 80_000L, TransactionType.Income, "Salary", instant(11, 1), 1L),
        )
        val ledger = Ledger("INR", calculateBalances(wallets, transactions), transactions)

        val snapshot = ledger.analyticsSnapshot(
            scope = AnalyticsScope.ByMonth,
            selectedMonth = YearMonth.of(2026, 12),
            currentMonth = YearMonth.of(2026, 12),
            flowType = AnalyticsFlowType.Expenses,
            zone = zone,
        )

        assertEquals(100_000L, snapshot.totalIncome)
        assertEquals(50_000L, snapshot.totalExpenses)
        assertEquals(50_000L, snapshot.netFlow)
        assertEquals(50_000L, snapshot.activeFlowTotal)
        assertEquals(3, snapshot.activeTransactionCount)
        assertEquals(40_000L, snapshot.previousPeriodTotal)
        assertEquals(25, snapshot.deltaPercent)

        assertEquals(2, snapshot.slices.size)
        assertEquals("Bills", snapshot.slices[0].category)
        assertEquals(30_000L, snapshot.slices[0].amount)
        assertEquals(60, snapshot.slices[0].percentInt)
        assertEquals("Food & drink", snapshot.slices[1].category)
        assertEquals(20_000L, snapshot.slices[1].amount)
        assertEquals(2, snapshot.slices[1].transactionCount)
        assertEquals(40, snapshot.slices[1].percentInt)
    }

    @Test
    fun allTimeAndWalletFiltersRespectMonthStartDayAndScope() {
        val wallets = listOf(
            Wallet(1L, "Bank", WalletType.Bank, 50_000L),
            Wallet(2L, "Cash", WalletType.Cash, 10_000L),
        )
        val transactions = listOf(
            // Falls in Nov reporting period because day 3 < monthStartDay 5
            Transaction(1L, "Early Dec Groceries", 6_000L, TransactionType.Expense, "Food & drink", instant(12, 3), 2L),
            // Falls in Dec reporting period
            Transaction(2L, "Dec Bills", 12_000L, TransactionType.Expense, "Bills", instant(12, 6), 1L),
            Transaction(3L, "Dec Cash Snack", 3_000L, TransactionType.Expense, "Food & drink", instant(12, 7), 2L),
            Transaction(4L, "Dec Salary", 45_000L, TransactionType.Income, "Salary", instant(12, 5), 1L),
        )
        val ledger = Ledger(
            currencyCode = "INR",
            wallets = calculateBalances(wallets, transactions),
            transactions = transactions,
            monthStartDay = 5,
        )

        val decCashOnly = ledger.analyticsSnapshot(
            scope = AnalyticsScope.ByMonth,
            selectedMonth = YearMonth.of(2026, 12),
            currentMonth = YearMonth.of(2026, 12),
            flowType = AnalyticsFlowType.Expenses,
            selectedWalletIds = setOf(2L),
            zone = zone,
        )
        assertEquals(3_000L, decCashOnly.totalExpenses)
        assertEquals(0L, decCashOnly.totalIncome)
        assertEquals(6_000L, decCashOnly.previousPeriodTotal)
        assertEquals(-50, decCashOnly.deltaPercent)
        assertEquals(listOf("Food & drink"), decCashOnly.slices.map { it.category })

        val allTime = ledger.analyticsSnapshot(
            scope = AnalyticsScope.AllTime,
            selectedMonth = YearMonth.of(2026, 12),
            currentMonth = YearMonth.of(2026, 12),
            flowType = AnalyticsFlowType.Expenses,
            zone = zone,
        )
        assertNull(allTime.periodStart)
        assertNull(allTime.periodEnd)
        assertNull(allTime.previousPeriodTotal)
        assertNull(allTime.deltaPercent)
        assertEquals(21_000L, allTime.totalExpenses)
        assertEquals(45_000L, allTime.totalIncome)
        assertEquals(2, allTime.allTimeMonthCount)
        assertEquals(listOf("Bills", "Food & drink"), allTime.slices.map { it.category })
    }

    @Test
    fun sharedAnalyticsRangeFiltersTotalsAndSupportsTwoYears() {
        val wallet = Wallet(1L, "Bank", WalletType.Bank, 0L)
        val entries = listOf(
            Transaction(1L, "Old", 1_000L, TransactionType.Expense, "Food", LocalDate.of(2024, 12, 1).atStartOfDay(zone).toInstant(), 1L),
            Transaction(2L, "Recent", 2_000L, TransactionType.Expense, "Food", instant(12, 1), 1L),
            Transaction(3L, "Latest", 3_000L, TransactionType.Expense, "Food", instant(12, 20), 1L),
        )
        val ledger = Ledger("INR", listOf(wallet), entries)
        val anchor = YearMonth.of(2026, 12)
        val twoYears = ledger.analyticsSnapshot(
            AnalyticsScope.AllTime, anchor, anchor, AnalyticsFlowType.Expenses,
            zone = zone, range = AnalyticsTrendRange.TwoYears,
            customStartDate = LocalDate.of(2026, 12, 10), customEndDate = LocalDate.of(2026, 12, 20),
        )
        assertEquals(LocalDate.of(2025, 1, 1), twoYears.periodStart)
        assertEquals(LocalDate.of(2026, 12, 31), twoYears.periodEnd)
        assertEquals(5_000L, twoYears.totalExpenses)
        val custom = ledger.analyticsSnapshot(
            AnalyticsScope.AllTime, anchor, anchor, AnalyticsFlowType.Expenses,
            zone = zone, range = AnalyticsTrendRange.Custom,
            customStartDate = LocalDate.of(2026, 12, 10), customEndDate = LocalDate.of(2026, 12, 20),
        )
        assertEquals(3_000L, custom.totalExpenses)
        assertEquals(LocalDate.of(2026, 12, 10), custom.periodStart)
        assertEquals(LocalDate.of(2026, 12, 20), custom.periodEnd)
    }

    @Test
    fun trendBucketsSupportAllPresetsAndCustomRanges() {
        val wallets = listOf(
            Wallet(1L, "Bank", WalletType.Bank, 100_000L),
            Wallet(2L, "Cash", WalletType.Cash, 20_000L),
        )
        val transactions = listOf(
            Transaction(1L, "Sep Pay", 70_000L, TransactionType.Income, "Salary", instant(9, 2), 1L),
            Transaction(2L, "Oct Spend", 15_000L, TransactionType.Expense, "Bills", instant(10, 10), 1L),
            Transaction(3L, "Nov Pay", 80_000L, TransactionType.Income, "Salary", instant(11, 1), 1L),
            Transaction(4L, "Nov Spend", 25_000L, TransactionType.Expense, "Food & drink", instant(11, 15), 2L),
            Transaction(5L, "Dec W1 Pay", 100_000L, TransactionType.Income, "Salary", instant(12, 2), 1L),
            Transaction(6L, "Dec W2 Spend", 12_000L, TransactionType.Expense, "Bills", instant(12, 9), 1L),
            Transaction(7L, "Dec W3 Cash", 4_000L, TransactionType.Expense, "Food & drink", instant(12, 16), 2L),
            Transaction(8L, "Transfer ignored", 50_000L, TransactionType.Transfer, "Transfer", instant(12, 10), 1L, 2L),
        )
        val ledger = Ledger("INR", calculateBalances(wallets, transactions), transactions)
        val anchor = YearMonth.of(2026, 12)

        // 1M -> weekly buckets (31 days in Dec -> 5 weeks)
        val oneMonth = ledger.analyticsTrendBuckets(
            range = AnalyticsTrendRange.OneMonth,
            anchorMonth = anchor,
            currentMonth = anchor,
            customStartDate = LocalDate.of(2026, 12, 1),
            customEndDate = LocalDate.of(2026, 12, 31),
            zone = zone,
        )
        assertEquals(5, oneMonth.size)
        assertEquals(listOf("W1", "W2", "W3", "W4", "W5"), oneMonth.map { it.shortLabel })
        assertEquals(100_000L, oneMonth[0].income)
        assertEquals(12_000L, oneMonth[1].expense)
        assertEquals(4_000L, oneMonth[2].expense)

        // 2M -> Nov, Dec
        val twoMonths = ledger.analyticsTrendBuckets(
            range = AnalyticsTrendRange.TwoMonths,
            anchorMonth = anchor,
            currentMonth = anchor,
            customStartDate = LocalDate.of(2026, 11, 1),
            customEndDate = LocalDate.of(2026, 12, 31),
            zone = zone,
        )
        assertEquals(2, twoMonths.size)
        assertEquals(YearMonth.of(2026, 11), twoMonths[0].targetMonth)
        assertEquals(80_000L, twoMonths[0].income)
        assertEquals(25_000L, twoMonths[0].expense)
        assertEquals(YearMonth.of(2026, 12), twoMonths[1].targetMonth)
        assertEquals(100_000L, twoMonths[1].income)
        assertEquals(16_000L, twoMonths[1].expense)

        // 6M & 1Y counts
        val sixMonths = ledger.analyticsTrendBuckets(
            range = AnalyticsTrendRange.SixMonths,
            anchorMonth = anchor,
            currentMonth = anchor,
            customStartDate = LocalDate.of(2026, 7, 1),
            customEndDate = LocalDate.of(2026, 12, 31),
            zone = zone,
        )
        assertEquals(6, sixMonths.size)
        assertEquals(YearMonth.of(2026, 7), sixMonths.first().targetMonth)
        assertEquals(YearMonth.of(2026, 12), sixMonths.last().targetMonth)

        val oneYear = ledger.analyticsTrendBuckets(
            range = AnalyticsTrendRange.OneYear,
            anchorMonth = anchor,
            currentMonth = anchor,
            customStartDate = LocalDate.of(2026, 1, 1),
            customEndDate = LocalDate.of(2026, 12, 31),
            zone = zone,
        )
        assertEquals(12, oneYear.size)
        assertEquals(YearMonth.of(2026, 1), oneYear.first().targetMonth)

        val twoYears = ledger.analyticsTrendBuckets(
            range = AnalyticsTrendRange.TwoYears,
            anchorMonth = anchor,
            currentMonth = anchor,
            customStartDate = LocalDate.of(2025, 1, 1),
            customEndDate = LocalDate.of(2026, 12, 31),
            zone = zone,
        )
        assertEquals(24, twoYears.size)
        assertEquals(YearMonth.of(2025, 1), twoYears.first().targetMonth)
        assertEquals(anchor, twoYears.last().targetMonth)

        // All -> Sep..Dec (4 months)
        val allTime = ledger.analyticsTrendBuckets(
            range = AnalyticsTrendRange.AllTime,
            anchorMonth = anchor,
            currentMonth = anchor,
            customStartDate = LocalDate.of(2026, 1, 1),
            customEndDate = LocalDate.of(2026, 12, 31),
            zone = zone,
        )
        assertEquals(4, allTime.size)
        assertEquals(YearMonth.of(2026, 9), allTime.first().targetMonth)
        assertEquals(YearMonth.of(2026, 12), allTime.last().targetMonth)

        // Custom <= 14 days -> daily buckets (reversed start/end normalized)
        val customDaily = ledger.analyticsTrendBuckets(
            range = AnalyticsTrendRange.Custom,
            anchorMonth = anchor,
            currentMonth = anchor,
            customStartDate = LocalDate.of(2026, 12, 10),
            customEndDate = LocalDate.of(2026, 12, 1),
            zone = zone,
        )
        assertEquals(10, customDaily.size)
        assertEquals(100_000L, customDaily[1].income)
        assertEquals(12_000L, customDaily[8].expense)

        // Custom 15..45 days -> weekly buckets
        val customWeekly = ledger.analyticsTrendBuckets(
            range = AnalyticsTrendRange.Custom,
            anchorMonth = anchor,
            currentMonth = anchor,
            customStartDate = LocalDate.of(2026, 11, 15),
            customEndDate = LocalDate.of(2026, 12, 15),
            zone = zone,
        )
        assertEquals(5, customWeekly.size)
        assertEquals(25_000L, customWeekly[0].expense)
        assertEquals(100_000L, customWeekly[2].income)

        // Custom > 45 days + wallet filter -> monthly buckets restricted to exact dates
        val customMonthlyCashOnly = ledger.analyticsTrendBuckets(
            range = AnalyticsTrendRange.Custom,
            anchorMonth = anchor,
            currentMonth = anchor,
            customStartDate = LocalDate.of(2026, 10, 1),
            customEndDate = LocalDate.of(2026, 12, 20),
            selectedWalletIds = setOf(2L),
            zone = zone,
        )
        assertEquals(3, customMonthlyCashOnly.size)
        assertEquals(0L, customMonthlyCashOnly[0].expense)
        assertEquals(25_000L, customMonthlyCashOnly[1].expense)
        assertEquals(4_000L, customMonthlyCashOnly[2].expense)
        assertEquals(0L, customMonthlyCashOnly[2].income)
    }
}
