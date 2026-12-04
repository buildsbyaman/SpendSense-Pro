package com.buildsbyaman.spendsense.ui.home

import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.ui.transactions.CategorySpendTotal
import com.buildsbyaman.spendsense.ui.transactions.HistoryDateFilter
import com.buildsbyaman.spendsense.ui.transactions.HistoryFilterState
import com.buildsbyaman.spendsense.ui.transactions.HistorySortOrder
import com.buildsbyaman.spendsense.ui.transactions.HistorySpendFilter
import com.buildsbyaman.spendsense.ui.transactions.HistoryTypeFilter
import com.buildsbyaman.spendsense.ui.transactions.applyHistoryFilters
import com.buildsbyaman.spendsense.ui.transactions.formatApproximateSpend
import com.buildsbyaman.spendsense.ui.transactions.spendFilterLabel
import com.buildsbyaman.spendsense.ui.transactions.topHistoryCategories
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistorySummaryTest {
    private val now = Instant.parse("2026-12-02T10:00:00Z")
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 2)

    private fun instantOn(date: LocalDate, hour: Int = 10): Instant =
        date.atTime(hour, 0).toInstant(zone)

    @Test
    fun topHistoryCategoriesExcludesIncomeAndTransferAndCombinesOthers() {
        val entries = listOf(
            Transaction(1L, "Salary", 500_000L, TransactionType.Income, "Salary", now, 1L),
            Transaction(2L, "Transfer", 200_000L, TransactionType.Transfer, "Transfer", now, 1L, 2L),
            Transaction(3L, "Rent", 120_000L, TransactionType.Expense, "Bills", now, 1L),
            Transaction(4L, "Dinner", 45_000L, TransactionType.Expense, "Food & drink", now, 1L),
            Transaction(5L, "Groceries", 25_000L, TransactionType.Expense, "Food & drink", now, 1L),
            Transaction(6L, "Sneakers", 50_000L, TransactionType.Expense, "Shopping", now, 1L),
            Transaction(7L, "Cab", 15_000L, TransactionType.Expense, "Transport", now, 1L),
            Transaction(8L, "Pharmacy", 10_000L, TransactionType.Expense, "Health", now, 1L),
        )

        val top = topHistoryCategories(entries)

        assertEquals(
            listOf(
                CategorySpendTotal("Bills", 120_000L, isOthers = false),
                CategorySpendTotal("Food & drink", 70_000L, isOthers = false),
                CategorySpendTotal("Shopping", 50_000L, isOthers = false),
                CategorySpendTotal("Others", 25_000L, isOthers = true),
            ),
            top,
        )
        assertEquals(265_000L, top.sumOf { it.amount })
    }

    @Test
    fun topHistoryCategoriesOmitsOthersWhenThreeOrFewerCategories() {
        val entries = listOf(
            Transaction(1L, "Rent", 120_000L, TransactionType.Expense, "Bills", now, 1L),
            Transaction(2L, "Dinner", 45_000L, TransactionType.Expense, "Food & drink", now, 1L),
            Transaction(3L, "Cab", 15_000L, TransactionType.Expense, "Transport", now, 1L),
        )

        assertEquals(
            listOf(
                CategorySpendTotal("Bills", 120_000L),
                CategorySpendTotal("Food & drink", 45_000L),
                CategorySpendTotal("Transport", 15_000L),
            ),
            topHistoryCategories(entries),
        )
    }

    @Test
    fun topHistoryCategoriesAvoidsDuplicateOthersLabelWhenOthersIsInTopThree() {
        val entries = listOf(
            Transaction(1L, "Rent", 120_000L, TransactionType.Expense, "Bills", now, 1L),
            Transaction(2L, "Desk", 80_000L, TransactionType.Expense, "Others", now, 1L),
            Transaction(3L, "Dinner", 45_000L, TransactionType.Expense, "Food & drink", now, 1L),
            Transaction(4L, "Cab", 15_000L, TransactionType.Expense, "Transport", now, 1L),
            Transaction(5L, "Movie", 10_000L, TransactionType.Expense, "Entertainment", now, 1L),
        )

        assertEquals(
            listOf(
                CategorySpendTotal("Bills", 120_000L, isOthers = false),
                CategorySpendTotal("Others", 80_000L, isOthers = false),
                CategorySpendTotal("Food & drink", 45_000L, isOthers = false),
                CategorySpendTotal("Other categories", 25_000L, isOthers = true),
            ),
            topHistoryCategories(entries),
        )
    }

    @Test
    fun formatApproximateSpendFormatsCompactNumbersAcrossCurrencies() {
        val inr = Ledger("INR", emptyList(), emptyList(), currencySymbol = "₹")
        val usd = Ledger("USD", emptyList(), emptyList(), currencySymbol = "$")
        val jpy = Ledger("JPY", emptyList(), emptyList(), currencySymbol = "¥")
        val chf = Ledger("CHF", emptyList(), emptyList(), currencySymbol = "CHF")

        assertEquals("~₹16.5K", formatApproximateSpend(1_650_000L, inr))
        assertEquals("~$849", formatApproximateSpend(84_850L, usd))
        assertEquals("~$1.3K", formatApproximateSpend(125_000L, usd))
        assertEquals("~$69K", formatApproximateSpend(6_900_000L, usd))
        assertEquals("~$1.5M", formatApproximateSpend(150_000_000L, usd))
        assertEquals("~¥15K", formatApproximateSpend(15_000L, jpy))
        assertEquals("~CHF 390", formatApproximateSpend(39_000L, chf))
        assertEquals("~ -₹7.5K", formatApproximateSpend(-750_000L, inr))
        assertEquals("~ -CHF 390", formatApproximateSpend(-39_000L, chf))
        assertEquals("~ ${usd.formatAmount(-50L)}", formatApproximateSpend(-50L, usd))
    }

    @Test
    fun spendFilterLabelAdaptsToCurrencyUnitScale() {
        val inr = Ledger("INR", emptyList(), emptyList(), currencySymbol = "₹")
        val usd = Ledger("USD", emptyList(), emptyList(), currencySymbol = "$")

        assertEquals("Any amount", spendFilterLabel(HistorySpendFilter.All, inr))
        assertEquals("Under ₹500", spendFilterLabel(HistorySpendFilter.Small, inr))
        assertEquals("₹500–₹2.5K", spendFilterLabel(HistorySpendFilter.Medium, inr))
        assertEquals("Over ₹2.5K", spendFilterLabel(HistorySpendFilter.Large, inr))

        assertEquals("Under $25", spendFilterLabel(HistorySpendFilter.Small, usd))
        assertEquals("$25–$150", spendFilterLabel(HistorySpendFilter.Medium, usd))
        assertEquals("Over $150", spendFilterLabel(HistorySpendFilter.Large, usd))
        assertEquals("Custom", spendFilterLabel(HistorySpendFilter.Custom, usd))
    }

    @Test
    fun applyHistoryFiltersHandlesTypeDateCategoryWalletAndQuery() {
        val wallets = listOf(
            Wallet(1L, "Cash", WalletType.Cash, 100_000L),
            Wallet(2L, "Main Bank", WalletType.Bank, 500_000L),
            Wallet(3L, "Travel Card", WalletType.Card, 200_000L),
        )
        val entries = listOf(
            Transaction(1L, "Morning Coffee", 20_000L, TransactionType.Expense, "Food & drink", instantOn(today), 1L),
            Transaction(2L, "Internet Bill", 80_000L, TransactionType.Expense, "Bills", instantOn(today.minusDays(4)), 2L),
            Transaction(3L, "Salary", 5_000_000L, TransactionType.Income, "Salary", instantOn(today.minusDays(1)), 2L),
            Transaction(4L, "Card Topup", 150_000L, TransactionType.Transfer, "Transfer", instantOn(today.minusDays(12)), 2L, destinationId = 3L),
            Transaction(5L, "Flight Ticket", 420_000L, TransactionType.Expense, "Travel", instantOn(today.minusDays(45)), 3L),
            Transaction(6L, "Old Books", 35_000L, TransactionType.Expense, "Shopping", instantOn(today.minusMonths(4)), 1L),
        )
        val ledger = Ledger("INR", wallets, entries, currencySymbol = "₹")

        assertEquals(
            listOf(1L, 2L, 5L, 6L),
            applyHistoryFilters(entries, ledger, HistoryFilterState(type = HistoryTypeFilter.Expense, date = HistoryDateFilter.All), today, zone).map { it.id },
        )
        assertEquals(
            listOf(3L),
            applyHistoryFilters(entries, ledger, HistoryFilterState(type = HistoryTypeFilter.Income, date = HistoryDateFilter.All), today, zone).map { it.id },
        )
        assertEquals(
            listOf(4L),
            applyHistoryFilters(entries, ledger, HistoryFilterState(type = HistoryTypeFilter.Transfer, date = HistoryDateFilter.All), today, zone).map { it.id },
        )

        assertEquals(
            listOf(1L),
            applyHistoryFilters(entries, ledger, HistoryFilterState(date = HistoryDateFilter.Today), today, zone).map { it.id },
        )
        assertEquals(
            listOf(1L, 3L, 2L),
            applyHistoryFilters(entries, ledger, HistoryFilterState(date = HistoryDateFilter.Last7Days), today, zone).map { it.id },
        )
        assertEquals(
            listOf(1L, 3L),
            applyHistoryFilters(entries, ledger, HistoryFilterState(date = HistoryDateFilter.ThisMonth), today, zone).map { it.id },
        )
        assertEquals(
            listOf(1L, 3L, 2L, 4L),
            applyHistoryFilters(entries, ledger, HistoryFilterState(date = HistoryDateFilter.Last30Days), today, zone).map { it.id },
        )
        assertEquals(
            listOf(1L, 3L, 2L, 4L, 5L),
            applyHistoryFilters(entries, ledger, HistoryFilterState(date = HistoryDateFilter.Last3Months), today, zone).map { it.id },
        )

        assertEquals(
            listOf(1L, 2L),
            applyHistoryFilters(
                entries,
                ledger,
                HistoryFilterState(categories = setOf("Food & drink", "Bills"), date = HistoryDateFilter.All),
                today,
                zone,
            ).map { it.id },
        )

        // Wallet filter includes transfers where wallet is either source or destination
        assertEquals(
            listOf(4L, 5L),
            applyHistoryFilters(entries, ledger, HistoryFilterState(walletIds = setOf(3L), date = HistoryDateFilter.All), today, zone).map { it.id },
        )

        // Search query matches title, category, or wallet name
        assertEquals(
            listOf(1L),
            applyHistoryFilters(entries, ledger, HistoryFilterState(query = "coffee", date = HistoryDateFilter.All), today, zone).map { it.id },
        )
        assertEquals(
            listOf(4L, 5L),
            applyHistoryFilters(entries, ledger, HistoryFilterState(query = "travel card", date = HistoryDateFilter.All), today, zone).map { it.id },
        )
    }

    @Test
    fun applyHistoryFiltersHandlesSpendBoundsCustomRangeAndSorting() {
        val entries = listOf(
            Transaction(1L, "Tea", 1_500L, TransactionType.Expense, "Food & drink", instantOn(today, 9), 1L),
            Transaction(2L, "Lunch", 8_000L, TransactionType.Expense, "Food & drink", instantOn(today, 12), 1L),
            Transaction(3L, "Hotel", 30_000L, TransactionType.Expense, "Travel", instantOn(today, 15), 1L),
        )
        val usdLedger = Ledger("USD", listOf(Wallet(1L, "Card", WalletType.Card, 100_000L)), entries, currencySymbol = "$")

        assertEquals(
            listOf(1L),
            applyHistoryFilters(entries, usdLedger, HistoryFilterState(spend = HistorySpendFilter.Small), today, zone).map { it.id },
        )
        assertEquals(
            listOf(2L),
            applyHistoryFilters(entries, usdLedger, HistoryFilterState(spend = HistorySpendFilter.Medium), today, zone).map { it.id },
        )
        assertEquals(
            listOf(3L),
            applyHistoryFilters(entries, usdLedger, HistoryFilterState(spend = HistorySpendFilter.Large), today, zone).map { it.id },
        )

        // Custom range also normalizes reversed min/max bounds
        val customState = HistoryFilterState(
            spend = HistorySpendFilter.Custom,
            minAmountInput = "100",
            maxAmountInput = "20",
        )
        assertEquals(
            listOf(2L),
            applyHistoryFilters(entries, usdLedger, customState, today, zone).map { it.id },
        )

        assertEquals(
            listOf(3L, 2L, 1L),
            applyHistoryFilters(entries, usdLedger, HistoryFilterState(sortOrder = HistorySortOrder.NewestFirst), today, zone).map { it.id },
        )
        assertEquals(
            listOf(1L, 2L, 3L),
            applyHistoryFilters(entries, usdLedger, HistoryFilterState(sortOrder = HistorySortOrder.OldestFirst), today, zone).map { it.id },
        )
        assertEquals(
            listOf(3L, 2L, 1L),
            applyHistoryFilters(entries, usdLedger, HistoryFilterState(sortOrder = HistorySortOrder.HighestAmount), today, zone).map { it.id },
        )
        assertEquals(
            listOf(1L, 2L, 3L),
            applyHistoryFilters(entries, usdLedger, HistoryFilterState(sortOrder = HistorySortOrder.LowestAmount), today, zone).map { it.id },
        )

        assertTrue(HistoryFilterState().isDefault)
        val multi = HistoryFilterState(
            query = "tea",
            type = HistoryTypeFilter.Expense,
            categories = setOf("Food & drink"),
            sortOrder = HistorySortOrder.HighestAmount,
        )
        assertFalse(multi.isDefault)
        assertEquals(4, multi.activeCount)
    }
}
