package com.buildsbyaman.spendsense.finance

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.json.JSONObject

@RunWith(AndroidJUnit4::class)
class LedgerExportTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    @Test
    fun negativeAmountsRemainNumericWhileUntrustedTextIsEscaped() {
        val entries = listOf("=1+1", " +SUM(A1)", "-12.34", "@SUM(A1)", "\t-3+4").mapIndexed { i, title ->
            Transaction(i + 1L, title, 100L, TransactionType.Expense, "Food", Instant.EPOCH, 1L)
        }
        val wallets = listOf(Wallet(1L, "-12.34", WalletType.Cash, -1234L))
        val ledger = Ledger(
            currencyCode = "INR",
            wallets = calculateBalances(wallets, entries),
            transactions = entries,
        )
        val request = ExportRequest(
            format = ExportFormat.Csv,
            includeTransactions = true,
            includeWallets = true,
            includeSummary = true,
            includePreferences = false,
            includeCategoriesAndPlans = false,
        )
        val csv = buildString { ledger.writeExport(this, request, zone) }
        assertTrue(csv.contains("\"Net Flow\",\"-5.00\""))
        assertTrue(csv.contains("\"Total Wallet Balance\",\"-17.34\""))
        assertTrue(csv.contains("\"'-12.34\",\"Cash\",\"-17.34\",\"-12.34\""))
        entries.forEach { assertTrue(csv.contains("\"'${it.title}\"")) }
    }

    @Test
    fun jsonAndCsvExportsIncludeSelectedMetadata() {
        val wallets = listOf(
            Wallet(3L, "Pocket Cash", WalletType.Cash, 5_000L),
            Wallet(1L, "Main Bank", WalletType.Bank, 100_000L, numberEnding = "4821"),
            Wallet(2L, "Main Bank", WalletType.Card, 0L, numberEnding = "9014", statementDay = 12, paymentDueDay = 28),
        )
        val entries = listOf(
            Transaction(10L, "Salary", 80_000L, TransactionType.Income, "Salary", Instant.parse("2026-12-01T09:00:00Z"), 1L),
            Transaction(11L, "Dining out", 4_500L, TransactionType.Expense, "Pets", Instant.parse("2026-12-02T13:15:00Z"), 2L),
            Transaction(12L, "Bill settle", 2_500L, TransactionType.Transfer, "Transfer", Instant.parse("2026-12-03T18:00:00Z"), 1L, 2L),
        )
        val customCategories = listOf(
            CustomCategory(7L, "Pets", TransactionType.Expense, "Gift", 0xFFE65A8EL),
            CustomCategory(8L, "Side gig", TransactionType.Income, "Money", 0xFF0E9F6EL),
        )
        val hiddenCategories = setOf(HiddenCategory(TransactionType.Expense, "Entertainment"))
        val categoryOrders = mapOf(
            TransactionType.Expense to listOf("Pets", "Bills", "Food & drink"),
            TransactionType.Income to listOf("Side gig", "Salary"),
        )
        val budgets = listOf(
            Budget(4L, "Pets", 15_000L, LocalDate.of(2026, 12, 1), null, repeatsMonthly = true),
            Budget(5L, "Bills", 30_000L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), repeatsMonthly = false),
        )
        val subscriptions = listOf(
            Subscription(
                id = 6L,
                name = "Cloud Vault",
                amount = 1_990L,
                category = "Pets",
                cycle = SubscriptionCycle.Monthly,
                startDate = LocalDate.of(2026, 12, 5),
                endDate = null,
                walletId = 2L,
                active = false,
            )
        )
        val rates = listOf(
            CurrencyRate("BTC", "INR", "8000000"),
            CurrencyRate("INR", "BTC", "0.000000125"),
        )
        val original = Ledger(
            currencyCode = "BTC",
            wallets = calculateBalances(wallets, entries),
            transactions = entries,
            monthStartDay = 5,
            currencyRates = mapOf("INR" to "8000000"),
            currencySymbol = "₿",
            currencyDigits = 3,
            customCategories = customCategories,
            hiddenCategories = hiddenCategories,
            categoryOrders = categoryOrders,
            budgets = budgets,
            subscriptions = subscriptions,
            allCurrencyRates = rates,
        )
        val prefs = BackupAppPreferences(
            profileName = "Aman",
            appearance = "Dark",
            refreshRate = "Hz120",
            monthStartDay = 5,
            appLock = true,
            expandWalletsOnScroll = true,
            primaryColorArgb = 0xFFC7E4FAL,
            secondaryColorArgb = 0xFF2563EBL,
            avatarBase64 = "AQIDBA==",
            includesAvatar = true,
            reminder = BackupReminderPreferences(
                enabled = true,
                hour = 21,
                minute = 30,
                type = "DailyWrapUp",
                frequency = "Weekdays",
                weeklyDay = "FRIDAY",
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
                    TransactionReminder(
                        id = "7162b77d-63c4-4ab1-95ab-f01e1c5cf6a4",
                        label = "Move savings",
                        type = TransactionType.Transfer,
                        firstDate = LocalDate.of(2026, 12, 15),
                        cadence = TransactionReminderCadence.Weekly,
                        enabled = false,
                    ),
                ),
            ),
        )

        val request = ExportRequest(
            format = ExportFormat.Json,
            includeTransactions = true,
            includeWallets = true,
            includeCategoriesAndPlans = true,
            includePreferences = true,
            includeSummary = true,
        )
        val jsonText = buildString { original.writeExport(this, request, zone, preferences = prefs) }
        val json = JSONObject(jsonText)
        assertEquals("spendsense-export", json.getString("format"))
        assertEquals(3, json.getInt("currencyDigits"))
        val card = json.getJSONArray("wallets").getJSONObject(2)
        assertEquals(2L, card.getLong("id"))
        assertEquals("9014", card.getString("numberEnding"))
        assertEquals(28, card.getInt("dueDay"))
        assertEquals(0xFFE65A8EL, json.getJSONArray("customCategories").getJSONObject(0).getLong("colorArgb"))
        assertEquals("Pets", json.getJSONObject("categoryOrders").getJSONArray("Expense").getString(0))
        assertEquals("AQIDBA==", json.getJSONObject("preferences").getString("avatarBase64"))
        assertEquals(true, json.getJSONObject("preferences").getBoolean("expandWalletsOnScroll"))
        assertEquals(0xFFC7E4FAL, json.getJSONObject("preferences").getLong("primaryColorArgb"))
        assertEquals(0xFF2563EBL, json.getJSONObject("preferences").getLong("secondaryColorArgb"))
        val restoredFromExport = FullBackup.readExport(
            (FullBackup.envelope(jsonText) as BackupEnvelope.JsonExport).json,
        )
        assertEquals(prefs.reminder, restoredFromExport.preferences?.reminder)

        val csv = buildString { original.writeExport(this, request.copy(format = ExportFormat.Csv), zone, preferences = prefs) }
        assertTrue(csv.contains("\"Transaction ID\",\"Wallet ID\",\"Destination Wallet ID\""))
        assertTrue(csv.lineSequence().any { it.endsWith(",\"12\",\"1\",\"2\"") })
        assertTrue(csv.contains("\"#FFE65A8E\""))
        assertTrue(csv.contains("\"Expand Wallets On Scroll\",\"true\""))
        assertTrue(csv.contains("\"Primary Color\",\"#FFC7E4FA\""))
        assertTrue(csv.contains("\"Secondary Color\",\"#FF2563EB\""))
        assertTrue(csv.contains("\"Transaction Reminders\""))
        assertTrue(csv.contains("\"8efc512e-3c04-4869-96ea-fc18e99f10cf\",\"Pay rent\",\"Expense\",\"2026-12-01\",\"Monthly\",\"true\""))
        assertTrue(csv.contains("\"7162b77d-63c4-4ab1-95ab-f01e1c5cf6a4\",\"Move savings\",\"Transfer\",\"2026-12-15\",\"Weekly\",\"false\""))
        assertTrue(csv.contains("\"Reminder Enabled\",\"true\""))
        assertTrue(csv.contains("\"Reminder Expense Check-In\",\"false\""))
        assertTrue(csv.contains("\"Reminder Type\",\"DailyWrapUp\""))
        assertTrue(csv.contains("\"Reminder Frequency\",\"Weekdays\""))
        assertTrue(csv.contains("\"Reminder Weekly Day\",\"FRIDAY\""))
        assertTrue(csv.contains("\"Reminder Skip If Logged\",\"true\""))
        assertTrue(csv.contains("\"Reminder Alert Style\",\"Silent\""))
        assertTrue(csv.contains("\"Reminder Budget Alerts\",\"true\""))
        assertTrue(csv.contains("\"Reminder Subscription Alerts\",\"true\""))
        assertTrue(csv.contains("\"Reminder Subscription Days Before\",\"2\""))
        assertTrue(csv.contains("\"Reminder Card Bill Alerts\",\"true\""))
        assertTrue(csv.contains("\"Reminder Card Bill Days Before\",\"3\""))
        assertTrue(csv.contains("\"Reminder Card Due Alerts\",\"true\""))
        assertTrue(csv.contains("\"Reminder Card Due Days Before\",\"5\""))
        assertTrue(csv.contains("\"Reminder Scheduled Reminders\",\"2\""))

        val defaultPrefs = BackupAppPreferences(
            expandWalletsOnScroll = false,
            primaryColorArgb = null,
            secondaryColorArgb = null,
            includesThemeColors = true,
        )
        val defaultJson = JSONObject(buildString { original.writeExport(this, request, zone, preferences = defaultPrefs) })
        val defaultPrefsJson = defaultJson.getJSONObject("preferences")
        assertEquals(false, defaultPrefsJson.getBoolean("expandWalletsOnScroll"))
        assertTrue(defaultPrefsJson.has("primaryColorArgb") && defaultPrefsJson.isNull("primaryColorArgb"))
        assertTrue(defaultPrefsJson.has("secondaryColorArgb") && defaultPrefsJson.isNull("secondaryColorArgb"))

        val defaultCsv = buildString { original.writeExport(this, request.copy(format = ExportFormat.Csv), zone, preferences = defaultPrefs) }
        assertTrue(defaultCsv.contains("\"Expand Wallets On Scroll\",\"false\""))
        assertTrue(defaultCsv.contains("\"Primary Color\",\"Default\""))
        assertTrue(defaultCsv.contains("\"Secondary Color\",\"Default\""))
    }
}
