package com.buildsbyaman.spendsense.finance

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerTest {
    private val month = YearMonth.of(2026, 12)
    private val zone = ZoneId.of("Asia/Kolkata")

    @Test
    fun walletBalancesNeverWrapAndExactOffsetsStillWork() {
        val wallets = listOf(Wallet(1, "Bank", WalletType.Bank, Long.MAX_VALUE))
        val income = entry(1, 10, TransactionType.Income, "2026-12-01T00:00:00Z")
        val expense = entry(2, 20, TransactionType.Expense, "2026-12-02T00:00:00Z")

        assertEquals(Long.MAX_VALUE - 10L, calculateBalances(wallets, listOf(income, expense)).single().balance)
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            calculateBalances(wallets, listOf(income))
        }
    }

    @Test
    fun homeTotalsUseLocalMonthAndExcludeTransfers() {
        val wallets = listOf(
            Wallet(1, "Bank", WalletType.Bank, 10_000),
            Wallet(2, "Cash", WalletType.Cash, 2_000)
        )
        val salary = entry(1, 5_000, TransactionType.Income, "2026-11-30T19:00:00Z")
        val expense = entry(2, 900, TransactionType.Expense, "2026-12-01T07:00:00Z")
        val transfer = entry(3, 1_000, TransactionType.Transfer, "2026-12-02T00:00:00Z", 2)
        val pastExpense = entry(4, 300, TransactionType.Expense, "2026-11-30T18:00:00Z")
        val entries = listOf(expense, pastExpense, transfer, salary)

        val updated = calculateBalances(wallets, entries)
        val summary = Ledger("INR", updated, entries).homeSummary(month, zone)

        assertEquals(listOf(12_800L, 3_000L), updated.map(Wallet::balance))
        assertEquals(15_800L, summary.balance)
        assertEquals(5_000L, summary.income)
        assertEquals(900L, summary.expenses)
        assertEquals(listOf(3L, 2L, 1L, 4L), summary.recent.map(Transaction::id))
    }

    @Test
    fun removingTransferRestoresBothWalletsAndActivityLimitsToTwenty() {
        val wallets = listOf(
            Wallet(1, "Bank", WalletType.Bank, 5_000),
            Wallet(2, "Cash", WalletType.Cash, 500)
        )
        val transfer = entry(50, 2_000, TransactionType.Transfer, "2026-12-01T00:00:00Z", 2)
        assertEquals(listOf(3_000L, 2_500L), calculateBalances(wallets, listOf(transfer)).map(Wallet::balance))
        assertEquals(listOf(5_000L, 500L), calculateBalances(wallets, emptyList()).map(Wallet::balance))

        val entries = (1L..25L).map { entry(it, 1, TransactionType.Income, "2026-12-01T00:00:00Z") }
        val summary = Ledger("INR", wallets, entries).homeSummary(month, zone)
        assertEquals((25L downTo 6L).toList(), summary.recent.map(Transaction::id))
    }

    @Test
    fun exchangeRateUsesMajorUnitsAndRoundsSignedAmounts() {
        val usd = MoneyUnit("USD")
        val yen = MoneyUnit("JPY")
        val rate = "150.5".toBigDecimal()
        assertEquals(151L, usd.convert(100, yen, rate))
        assertEquals(-151L, usd.convert(-100, yen, rate))
        assertEquals(15000L, yen.convert(150, MoneyUnit("Points"), null))
    }

    @Test(expected = ArithmeticException::class)
    fun keepingAmountsRejectsLossOfDecimalPlaces() {
        MoneyUnit("INR").convert(199, MoneyUnit("JPY"), null)
    }

    @Test(expected = IllegalArgumentException::class)
    fun conversionRejectsAmountsOutsideTheEditorRange() {
        MoneyUnit("INR").convert(999_999_999_999L, MoneyUnit("Credits"), "2".toBigDecimal())
    }

    @Test
    fun customCurrencySupportsCustomSymbolDigitsAndFormatting() {
        val btc = MoneyUnit("BTC", customSymbol = "₿", customDigits = 3)
        assertEquals("BTC (₿)", btc.label)
        assertEquals(3, btc.digits)
        assertEquals("₿1.500", btc.format(1_500L))
        assertEquals("-₿1.500", btc.format(-1_500L))

        val points = MoneyUnit("Credits", customSymbol = "CR", customDigits = 0)
        assertEquals("CR 250", points.format(250L))
        assertEquals("-CR 250", points.format(-250L))

        val ledger = Ledger("Credits", emptyList(), emptyList(), currencySymbol = "CR", currencyDigits = 0)
        assertEquals(250L, ledger.parseAmount("250"))
        assertEquals("250", ledger.amountForEditor(250L))
    }

    @Test
    fun customConversionRateConvertsBetweenInrAndCustomOrPredefinedCurrencies() {
        val inr = MoneyUnit("INR")
        val btc = MoneyUnit("BTC", customSymbol = "₿", customDigits = 3)
        val usd = MoneyUnit("USD")

        // 1 INR = 0.012 USD
        assertEquals(1200L, inr.convert(100_000L, usd, "0.012".toBigDecimal()))
        // 1 BTC = 8,000,000 INR -> 1 INR = 0.000000125 BTC -> 80,000.00 INR = 0.010 BTC (10 minor at 3 decimals)
        assertEquals(10L, inr.convert(8_000_000L, btc, "0.000000125".toBigDecimal()))
    }

    @Test
    fun previewExportFiltersByDateRangeTypeWalletCategoryAndQuery() {
        val wallets = listOf(
            Wallet(1, "Everyday Bank", WalletType.Bank, 50_000),
            Wallet(2, "Cash", WalletType.Cash, 5_000),
            Wallet(3, "Card", WalletType.Card, 0)
        )
        val entries = listOf(
            Transaction(1, "Salary", 100_000, TransactionType.Income, "Salary", Instant.parse("2026-11-30T10:00:00Z"), 1),
            Transaction(2, "=Groceries", 2_500, TransactionType.Expense, "Food & drink", Instant.parse("2026-12-01T10:00:00Z"), 1),
            Transaction(3, "Coffee", 450, TransactionType.Expense, "Food & drink", Instant.parse("2026-12-02T10:00:00Z"), 2),
            Transaction(4, "Card top-up", 3_000, TransactionType.Transfer, "Transfer", Instant.parse("2026-12-02T12:00:00Z"), 1, 3)
        )
        val ledger = Ledger("INR", calculateBalances(wallets, entries), entries)

        val dated = ledger.previewExport(
            ExportRequest(
                startDate = LocalDate.of(2026, 12, 1),
                endDate = LocalDate.of(2026, 12, 2)
            ),
            zone
        )
        assertEquals(listOf(4L, 3L, 2L), dated.matchingTransactions.map(Transaction::id))
        assertEquals(0L, dated.totalIncome)
        assertEquals(2_950L, dated.totalExpenses)

        val walletThree = ledger.previewExport(ExportRequest(walletIds = setOf(3L)), zone)
        assertEquals(listOf(4L), walletThree.matchingTransactions.map(Transaction::id))
        assertEquals(listOf(3L), walletThree.matchingWallets.map(Wallet::id))

        val queried = ledger.previewExport(
            ExportRequest(
                types = setOf(TransactionType.Expense),
                categories = setOf("Food & drink"),
                query = "coff"
            ),
            zone
        )
        assertEquals(listOf(3L), queried.matchingTransactions.map(Transaction::id))
    }

    @Test
    fun writeExportRespectsCustomColumnsAndCompleteDataSectionsInCsv() {
        val wallets = listOf(
            Wallet(1, "Bank", WalletType.Bank, 10_000),
            Wallet(2, "Cash", WalletType.Cash, 2_000)
        )
        val entries = listOf(
            Transaction(1, "=Formula", 1_250, TransactionType.Expense, "Bills", Instant.parse("2026-12-01T07:00:00Z"), 1)
        )
        val ledger = Ledger("INR", calculateBalances(wallets, entries), entries)

        val csvOnlySelectedColumns = StringBuilder()
        ledger.writeExport(
            output = csvOnlySelectedColumns,
            request = ExportRequest(
                format = ExportFormat.Csv,
                includeTransactions = true,
                includeWallets = false,
                includeSummary = false,
                columns = setOf(ExportColumn.Title, ExportColumn.Amount)
            ),
            zone = zone
        )
        val lines = csvOnlySelectedColumns.toString().trimEnd().split("\r\n")
        assertEquals("\"Title\",\"Amount\"", lines[0])
        assertEquals("\"'=Formula\",\"12.50\"", lines[1])

        val csvComplete = StringBuilder()
        ledger.writeExport(
            output = csvComplete,
            request = ExportRequest(
                format = ExportFormat.Csv,
                includeTransactions = true,
                includeWallets = true,
                includeSummary = true,
                columns = setOf(ExportColumn.Date, ExportColumn.Title, ExportColumn.Amount)
            ),
            zone = zone
        )
        val completeText = csvComplete.toString()
        assertTrue(completeText.contains("\"Summary\""))
        assertTrue(completeText.contains("\"Wallets\""))
        assertTrue(completeText.contains("\"Transactions\""))
        assertTrue(completeText.contains("\"Bank\",\"Bank\",\"87.50\",\"100.00\""))
        assertFalse(completeText.contains("\"Category\""))

        val csvWithReminders = StringBuilder()
        ledger.writeExport(
            output = csvWithReminders,
            request = ExportRequest(
                format = ExportFormat.Csv,
                includeTransactions = false,
                includeWallets = false,
                includePreferences = true,
                includeSummary = false,
            ),
            zone = zone,
            preferences = BackupAppPreferences(
                monthStartDay = 5,
                reminder = BackupReminderPreferences(
                    enabled = true,
                    hour = 21,
                    minute = 15,
                    type = "BillsAndSpending",
                    frequency = "Weekends",
                    weeklyDay = "SATURDAY",
                    alertStyle = "Silent",
                    skipIfLoggedToday = true,
                    expenseCheckIn = false,
                    budgetAlerts = true,
                    subscriptionAlerts = true,
                    cardBillAlerts = true,
                    cardDueAlerts = true,
                    cardBillDaysBefore = 3,
                    cardDueDaysBefore = 5,
                    subscriptionDaysBefore = 2,
                    transactionReminders = listOf(
                        TransactionReminder(
                            id = "8efc512e-3c04-4869-96ea-fc18e99f10cf",
                            label = "Pay rent",
                            type = TransactionType.Expense,
                            firstDate = LocalDate.of(2026, 12, 1),
                            cadence = TransactionReminderCadence.Monthly,
                            enabled = true,
                        ),
                    ),
                ),
            ),
        )
        val reminderCsv = csvWithReminders.toString()
        assertTrue(reminderCsv.contains("\"Transaction Reminders\""))
        assertTrue(reminderCsv.contains("\"8efc512e-3c04-4869-96ea-fc18e99f10cf\",\"Pay rent\",\"Expense\",\"2026-12-01\",\"Monthly\",\"true\""))
        assertTrue(reminderCsv.contains("\"Reminder Expense Check-In\",\"false\""))
        assertTrue(reminderCsv.contains("\"Reminder Budget Alerts\",\"true\""))
        assertTrue(reminderCsv.contains("\"Reminder Subscription Alerts\",\"true\""))
        assertTrue(reminderCsv.contains("\"Reminder Subscription Days Before\",\"2\""))
        assertTrue(reminderCsv.contains("\"Reminder Card Bill Alerts\",\"true\""))
        assertTrue(reminderCsv.contains("\"Reminder Card Bill Days Before\",\"3\""))
        assertTrue(reminderCsv.contains("\"Reminder Card Due Alerts\",\"true\""))
        assertTrue(reminderCsv.contains("\"Reminder Card Due Days Before\",\"5\""))
        assertTrue(reminderCsv.contains("\"Reminder Scheduled Reminders\",\"1\""))
    }

    @Test
    fun categoryOptionsCombineCustomAndVisibleBuiltInsWithOthersLast() {
        val ledger = Ledger(
            currencyCode = "INR",
            wallets = emptyList(),
            transactions = emptyList(),
            customCategories = listOf(
                CustomCategory(1, "Pets", TransactionType.Expense, "Gift"),
                CustomCategory(2, "Bonus", TransactionType.Income, "Money"),
                CustomCategory(3, "Shopping", TransactionType.Expense, "Card")
            ),
            hiddenCategories = setOf(
                HiddenCategory(TransactionType.Expense, "Entertainment"),
                HiddenCategory(TransactionType.Expense, "Others")
            )
        )

        val expenses = ledger.categoryOptions(TransactionType.Expense)
        assertEquals(
            listOf("Food & drink", "Shopping", "Transport", "Bills", "Health", "Pets", "Others"),
            expenses
        )
        assertEquals(
            listOf("Salary", "Freelance", "Investments", "Gifts", "Bonus", "Others"),
            ledger.categoryOptions(TransactionType.Income)
        )
        assertEquals(listOf("Transfer"), ledger.categoryOptions(TransactionType.Transfer))
        assertEquals("Gift", ledger.categoryIconKey("pets", TransactionType.Expense))
        assertTrue(ledger.isCustomCategory("Pets", TransactionType.Expense))
        assertFalse(ledger.isCustomCategory("Food & drink", TransactionType.Expense))
        assertEquals(listOf("Entertainment"), ledger.hiddenBuiltInCategories(TransactionType.Expense))
    }

    @Test
    fun categoryOptionsRespectSavedOrderAndExposeCustomColors() {
        val original = Ledger(
            currencyCode = "INR",
            wallets = listOf(Wallet(1, "Bank", WalletType.Bank, 10_000)),
            transactions = emptyList(),
            customCategories = listOf(
                CustomCategory(1, "Pets", TransactionType.Expense, "Gift", 0xFFE65A8EL),
                CustomCategory(2, "Bonus", TransactionType.Income, "Money", 0xFF0E9F6EL)
            ),
            categoryOrders = mapOf(
                TransactionType.Expense to listOf("Pets", "Bills", "Food & drink"),
                TransactionType.Income to listOf("Bonus", "Salary")
            )
        )

        assertEquals(
            listOf("Pets", "Bills", "Food & drink", "Shopping", "Transport", "Health", "Entertainment", "Others"),
            original.categoryOptions(TransactionType.Expense)
        )
        assertEquals(
            listOf("Bonus", "Salary", "Freelance", "Investments", "Gifts", "Others"),
            original.categoryOptions(TransactionType.Income)
        )
        assertEquals(0xFFE65A8EL, original.categoryColorArgb("Pets", TransactionType.Expense))
        assertEquals(null, original.categoryColorArgb("Bills", TransactionType.Expense))
    }

    @Test
    fun repeatingMonthlyBudgetsResetPerMonthWhileCustomBudgetsTrackDateRange() {
        val wallets = listOf(Wallet(1, "Bank", WalletType.Bank, 500_000))
        val entries = listOf(
            Transaction(1, "Nov Groceries", 30_000, TransactionType.Expense, "Food & drink", Instant.parse("2026-11-15T10:00:00Z"), 1),
            Transaction(2, "Dec Groceries", 18_000, TransactionType.Expense, "Food & drink", Instant.parse("2026-12-05T10:00:00Z"), 1),
            Transaction(3, "Nov Trip", 12_000, TransactionType.Expense, "Transport", Instant.parse("2026-11-28T10:00:00Z"), 1),
            Transaction(4, "Dec Trip", 9_000, TransactionType.Expense, "Transport", Instant.parse("2026-12-03T10:00:00Z"), 1),
        )
        val budgets = listOf(
            Budget(
                id = 1,
                category = "Food & drink",
                amount = 25_000,
                startDate = LocalDate.of(2026, 11, 1),
                endDate = null,
                repeatsMonthly = true,
            ),
            Budget(
                id = 2,
                category = "Transport",
                amount = 20_000,
                startDate = LocalDate.of(2026, 11, 25),
                endDate = LocalDate.of(2026, 12, 10),
                repeatsMonthly = false,
            ),
        )
        val ledger = Ledger("INR", calculateBalances(wallets, entries), entries, budgets = budgets)

        val novProgress = ledger.budgetProgressForMonth(YearMonth.of(2026, 11), zone)
        val novFood = novProgress.first { it.budget.category == "Food & drink" }
        assertEquals(30_000L, novFood.spent)
        assertTrue(novFood.isOverBudget)
        assertEquals(5_000L, novFood.overAmount)

        val decProgress = ledger.budgetProgressForMonth(YearMonth.of(2026, 12), zone)
        val decFood = decProgress.first { it.budget.category == "Food & drink" }
        assertEquals(18_000L, decFood.spent)
        assertEquals(7_000L, decFood.remaining)
        assertFalse(decFood.isOverBudget)

        val decTransport = decProgress.first { it.budget.category == "Transport" }
        assertEquals(21_000L, decTransport.spent)
        assertTrue(decTransport.isOverBudget)

        val janProgress = ledger.budgetProgressForMonth(YearMonth.of(2027, 1), zone)
        assertEquals(listOf("Food & drink"), janProgress.map { it.budget.category })
        assertEquals(0L, janProgress.single().spent)
    }

    @Test
    fun subscriptionBillingDatesAndMonthlyScheduleHandleCyclesAndMonthClamping() {
        val subscriptions = listOf(
            Subscription(
                id = 1L,
                name = "Month-end bill",
                amount = 1_000L,
                category = "Bills",
                cycle = SubscriptionCycle.Monthly,
                startDate = LocalDate.of(2027, 1, 31),
                active = true,
            ),
            Subscription(
                id = 2L,
                name = "Weekly meal box",
                amount = 500L,
                category = "Food & drink",
                cycle = SubscriptionCycle.Weekly,
                startDate = LocalDate.of(2027, 2, 1),
                endDate = LocalDate.of(2027, 2, 15),
                active = true,
            ),
            Subscription(
                id = 3L,
                name = "Quarterly gym",
                amount = 3_000L,
                category = "Health",
                cycle = SubscriptionCycle.Quarterly,
                startDate = LocalDate.of(2026, 11, 15),
                active = true,
            ),
            Subscription(
                id = 4L,
                name = "Paused cloud",
                amount = 200L,
                category = "Entertainment",
                cycle = SubscriptionCycle.Monthly,
                startDate = LocalDate.of(2026, 11, 5),
                active = false,
            ),
            Subscription(
                id = 5L,
                name = "Annual domain",
                amount = 1_200L,
                category = "Others",
                cycle = SubscriptionCycle.Yearly,
                startDate = LocalDate.of(2026, 2, 10),
                active = true,
            ),
        )
        val ledger = Ledger("INR", emptyList(), emptyList(), subscriptions = subscriptions)

        val febSchedule = ledger.subscriptionScheduleForMonth(YearMonth.of(2027, 2))
        assertEquals(
            listOf("Weekly meal box", "Annual domain", "Quarterly gym", "Month-end bill"),
            febSchedule.map { it.subscription.name }
        )
        val febWeekly = febSchedule.first { it.subscription.id == 2L }
        assertEquals(
            listOf(LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 8), LocalDate.of(2027, 2, 15)),
            febWeekly.billingDates
        )
        assertEquals(1_500L, febWeekly.totalAmount)
        val febClamped = febSchedule.first { it.subscription.id == 1L }
        assertEquals(listOf(LocalDate.of(2027, 2, 28)), febClamped.billingDates)

        val marSchedule = ledger.subscriptionScheduleForMonth(YearMonth.of(2027, 3))
        assertEquals(listOf("Month-end bill"), marSchedule.map { it.subscription.name })
        assertEquals(listOf(LocalDate.of(2027, 3, 31)), marSchedule.single().billingDates)

        assertEquals(LocalDate.of(2027, 2, 28), subscriptions[0].nextBillingDate(LocalDate.of(2027, 2, 1)))
        assertEquals(null, subscriptions[3].nextBillingDate(LocalDate.of(2027, 2, 1)))
        assertEquals(1_000L, subscriptions[2].monthlyEquivalentAmount())
        assertEquals(100L, subscriptions[4].monthlyEquivalentAmount())
    }

    private fun entry(id: Long, amount: Long, type: TransactionType, date: String, toWallet: Long? = null) =
        Transaction(id, type.name, amount, type, type.name, Instant.parse(date), 1, toWallet)
}
