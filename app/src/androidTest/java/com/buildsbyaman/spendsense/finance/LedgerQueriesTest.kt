package com.buildsbyaman.spendsense.finance

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.buildsbyaman.spendsense.ui.transactions.HistoryDateFilter
import com.buildsbyaman.spendsense.ui.transactions.HistoryFilterState
import com.buildsbyaman.spendsense.ui.transactions.HistorySortOrder
import com.buildsbyaman.spendsense.ui.transactions.applyHistoryFilters
import com.buildsbyaman.spendsense.ui.transactions.historyEntryQuery
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LedgerQueriesTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val today = LocalDate.of(2026, 12, 20)
    private val firstDate = Instant.parse("2026-12-14T19:05:00Z")
    private val sample = Ledger(
        currencyCode = "INR",
        wallets = listOf(Wallet(7, "Daily", WalletType.Bank, 50_000), Wallet(3, "Åccount", WalletType.Cash, -2_500)),
        transactions = (1L..187L).map { id ->
            val type = TransactionType.entries[(id % 3).toInt()]
            Transaction(
                id = id,
                title = if (id % 7 == 0L) "CAFÉ lunch" else "Bus ticket",
                amount = (id % 5 + 1) * 100,
                type = type,
                category = if (type == TransactionType.Transfer) "Transfer" else if (id % 2 == 0L) "Food" else "Travel",
                date = firstDate.plusSeconds((id / 12) * 60),
                walletId = if (type == TransactionType.Transfer || id % 4 != 0L) 7 else 3,
                destinationId = 3L.takeIf { type == TransactionType.Transfer },
            )
        },
        budgets = listOf(Budget(11, "Food", 10_000, today.minusMonths(2))),
    )

    @Test
    fun cursorTraversalPreservesAllSortOrdersAndAllowsReturningToEarlierPages() = withStore { store, ledger ->
        for (order in HistorySortOrder.entries) {
            val state = HistoryFilterState(sortOrder = order)
            val query = historyEntryQuery(ledger, state, today, zone)
            val expected = applyHistoryFilters(ledger.transactions, ledger, state, today, zone)
            val first = store.entryPage(query, null, 60)
            val second = store.entryPage(query, first.next, 60)
            val third = store.entryPage(query, second.next, 60)
            val fourth = store.entryPage(query, third.next, 60)
            val previous = store.entryPage(query, third.entries.first(), 60, backwards = true)
            assertEquals(expected, first.entries + second.entries + third.entries + fourth.entries)
            assertEquals(second.entries, previous.entries)
            assertEquals(null, fourth.next)
        }
    }

    @Test
    fun sparseSearchFindsMatchesAcrossCandidateBatchesInBothDirections() {
        val prototype = sample.transactions.first()
        val ledger = sample.copy(transactions = (1L..900L).map { id ->
            prototype.copy(id = id, title = if (id in setOf(1L, 450L, 900L)) "Rare match" else "Ordinary entry")
        })
        withStore(ledger) { store, _ ->
            val query = EntryQuery(text = "rare")
            val first = store.entryPage(query, null, 1)
            val second = store.entryPage(query, first.next, 1)
            val third = store.entryPage(query, second.next, 1)
            assertEquals(listOf(900L, 450L, 1L), (first.entries + second.entries + third.entries).map(Transaction::id))
            assertEquals(null, third.next)
            assertEquals(second.entries, store.entryPage(query, third.entries.single(), 1, backwards = true).entries)
        }
    }

    @Test
    fun reportQueriesPreserveFiltersBalancesAndCalendarBoundaries() = withStore { store, ledger ->
        val overview = store.loadOverview()
        assertEquals(ledger.wallets, overview.wallets)
        assertTrue(overview.transactions.isEmpty())
        assertEquals(ledger.transactions.first(), store.loadTransaction(ledger.transactions.first().id))

        val state = HistoryFilterState(query = "café", walletIds = setOf(7), date = HistoryDateFilter.Last7Days)
        val query = historyEntryQuery(ledger.copy(monthStartDay = 15), state, today, zone)
        val matching = applyHistoryFilters(ledger.transactions, ledger.copy(monthStartDay = 15), state, today, zone)
        assertEquals(matching, store.entryPage(query, null, 60).entries)
        assertEquals(matching.size.toLong(), store.entryCount(query))
        assertEquals(matching.sumOf(Transaction::amount), store.entryGroups(query).sumOf(EntryGroup::amount))

        val month = YearMonth.of(2026, 12)
        val personalized = overview.copy(monthStartDay = 15)
        val full = ledger.copy(monthStartDay = 15)
        val actual = store.analyticsReport(
            personalized, month, month, AnalyticsFlowType.Expenses, setOf(7L), zone,
            AnalyticsTrendRange.OneMonth, today.minusDays(6), today,
        )
        val expected = full.analyticsSnapshot(AnalyticsScope.ByMonth, month, month, AnalyticsFlowType.Expenses, setOf(7L), zone)
        assertEquals(expected.copy(totalNonTransferCount = 1), actual.snapshot)
        assertEquals(full.analyticsTrendBuckets(AnalyticsTrendRange.OneMonth, month, month,
            today.minusDays(6), today, setOf(7L), zone), actual.trendBuckets)
        for (range in listOf(AnalyticsTrendRange.TwoYears, AnalyticsTrendRange.Custom)) {
            val start = today.minusDays(5)
            val end = today
            val ranged = store.analyticsReport(
                personalized, month, month, AnalyticsFlowType.Expenses, setOf(7L), zone,
                range, start, end,
            )
            val expectedRange = full.analyticsSnapshot(
                AnalyticsScope.AllTime, month, month, AnalyticsFlowType.Expenses, setOf(7L), zone,
                range = range, customStartDate = start, customEndDate = end,
            )
            assertEquals(expectedRange.copy(totalNonTransferCount = 1), ranged.snapshot)
            assertEquals(full.analyticsTrendBuckets(range, month, month, start, end, setOf(7L), zone), ranged.trendBuckets)
        }
        assertEquals(full.budgetProgressForMonth(month, zone), store.budgetReport(personalized, month, month, zone).selectedMonth)
    }

    @Test
    fun streamingExportMatchesInMemoryExportForBothFormats() = withStore { store, ledger ->
        for (format in ExportFormat.entries) {
            val request = ExportRequest(format, includeWallets = true, includeSummary = true, query = "café")
            val expected = buildString { ledger.writeExport(this, request, zone) }
            val streamed = StringBuilder()
            store.writeExport(store.loadOverview(), streamed, request, zone, preferences = null)
            if (format == ExportFormat.Csv) {
                assertEquals(expected, streamed.toString())
            } else {
                val old = JSONObject(expected).apply { remove("exportedAt") }
                val new = JSONObject(streamed.toString()).apply { remove("exportedAt") }
                assertEquals(old.keys().asSequence().toSet(), new.keys().asSequence().toSet())
                for (key in old.keys()) assertEquals(key, old.get(key).toString(), new.get(key).toString())
                assertFalse(new.getJSONArray("transactions").length() == 0)
            }
        }
    }

    private fun withStore(seed: Ledger = sample, test: suspend (LedgerStore, Ledger) -> Unit) = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "ledger-queries-${UUID.randomUUID()}.db"
        try {
            LedgerStore(context, name).use { store -> test(store, store.restoreBackup(seed)) }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
