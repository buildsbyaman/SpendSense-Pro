package com.buildsbyaman.spendsense

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.buildsbyaman.spendsense.finance.BackupAppPreferences
import com.buildsbyaman.spendsense.finance.BackupEnvelope
import com.buildsbyaman.spendsense.finance.Budget
import com.buildsbyaman.spendsense.finance.CurrencyRate
import com.buildsbyaman.spendsense.finance.FullBackup
import com.buildsbyaman.spendsense.finance.HiddenCategory
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.LedgerStore
import com.buildsbyaman.spendsense.finance.Subscription
import com.buildsbyaman.spendsense.finance.SubscriptionCycle
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.finance.readLedgerBackup
import com.buildsbyaman.spendsense.finance.toBackup
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeFlowTest {
    @Test
    fun walletAndTransactionChangesSurviveDatabaseReopenAndUpdateHome() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "home-test-${UUID.randomUUID()}.db"
        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        val month = YearMonth.from(now.atZone(zone))

        try {
            val transactionId = LedgerStore(context, databaseName).use { store ->
                assertTrue(store.load().wallets.isEmpty())
                val opened = store.saveWallet(Wallet(name = "Everyday", type = WalletType.Bank, openingBalance = 10_000))
                val wallet = opened.wallets.single()
                val added = store.saveTransaction(
                    Transaction(
                        title = "Lunch",
                        amount = 2_500,
                        type = TransactionType.Expense,
                        category = "Food & drink",
                        date = now,
                        walletId = wallet.id
                    )
                )
                val summary = added.homeSummary(month, zone)
                assertEquals(7_500L, summary.balance)
                assertEquals(2_500L, summary.expenses)
                summary.recent.single().id
            }

            LedgerStore(context, databaseName).use { store ->
                val reopened = store.load()
                val transaction = reopened.transactions.single()
                assertEquals(transactionId, transaction.id)

                val edited = store.saveTransaction(transaction.copy(amount = 3_000)).homeSummary(month, zone)
                assertEquals(7_000L, edited.balance)
                assertEquals(3_000L, edited.expenses)
                assertEquals("Lunch", edited.recent.single().title)

                val deleted = store.deleteTransaction(transactionId).homeSummary(month, zone)
                assertEquals(10_000L, deleted.balance)
                assertEquals(0L, deleted.expenses)
                assertTrue(deleted.recent.isEmpty())

                val extra = store.saveWallet(Wallet(name = "Cash", type = WalletType.Cash, openingBalance = 5_000))
                val cash = extra.wallets.first { it.type == WalletType.Cash }
                val everyday = extra.wallets.first { it.type == WalletType.Bank }
                store.saveTransaction(
                    Transaction(
                        title = "Transfer",
                        amount = 1_500,
                        type = TransactionType.Transfer,
                        category = "Transfer",
                        date = now,
                        walletId = everyday.id,
                        destinationId = cash.id
                    )
                )
                val afterWalletDelete = store.deleteWallet(cash.id)
                assertEquals(1, afterWalletDelete.wallets.size)
                assertEquals(10_000L, afterWalletDelete.wallets.single().balance)
                assertTrue(afterWalletDelete.transactions.isEmpty())
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun existingLedgerMigratesAndKeepsEncryptedWalletNumbers() = runBlocking {
        val accountNumber = "0000000000000042"
        val cardNumber = "4000000000000123"
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "wallet-migration-test-${UUID.randomUUID()}.db"
        try {
            context.openOrCreateDatabase(databaseName, 0, null).use { db ->
                db.execSQL("CREATE TABLE settings (currency TEXT NOT NULL)")
                db.execSQL("INSERT INTO settings VALUES ('USD')")
                db.execSQL(
                    "CREATE TABLE wallet (id INTEGER PRIMARY KEY, name TEXT NOT NULL, " +
                        "type TEXT NOT NULL, opening_balance INTEGER NOT NULL)"
                )
                db.execSQL("INSERT INTO wallet VALUES (1, 'Everyday', 'Bank', 10000)")
                db.execSQL(
                    "CREATE TABLE ledger_entry (id INTEGER PRIMARY KEY, title TEXT NOT NULL, amount INTEGER NOT NULL, " +
                        "type TEXT NOT NULL, category TEXT NOT NULL, date INTEGER NOT NULL, " +
                        "wallet_id INTEGER NOT NULL, destination_id INTEGER)"
                )
                db.execSQL("INSERT INTO ledger_entry VALUES (1, 'Groceries', 2500, 'Expense', 'Food & drink', 0, 1, NULL)")
                db.version = 1
            }

            LedgerStore(context, databaseName).use { store ->
                val migrated = store.load()
                val bank = migrated.wallets.single()
                assertEquals(7_500L, bank.balance)
                assertEquals("Groceries", migrated.transactions.single().title)
                assertNull(bank.numberEnding)
                assertNull(bank.statementDay)
                assertNull(bank.paymentDueDay)

                store.saveWallet(bank, accountNumber)
                store.saveWallet(
                    Wallet(
                        name = "Credit card",
                        type = WalletType.Card,
                        openingBalance = 0,
                        statementDay = 1,
                        paymentDueDay = 31
                    ),
                    cardNumber
                )
            }

            LedgerStore(context, databaseName).use { store ->
                val wallets = store.load().wallets
                val bank = wallets.first { it.type == WalletType.Bank }
                val card = wallets.first { it.type == WalletType.Card }
                assertEquals("0042", bank.numberEnding)
                assertEquals("0123", card.numberEnding)
                assertEquals(1, card.statementDay)
                assertEquals(31, card.paymentDueDay)
                assertEquals(accountNumber, store.loadWalletNumber(bank.id))
                assertEquals(cardNumber, store.loadWalletNumber(card.id))
                store.readableDatabase.rawQuery(
                    "SELECT encrypted_number FROM wallet WHERE id = ?", arrayOf(card.id.toString())
                ).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    val stored = cursor.getBlob(0)
                    assertTrue(stored.size > cardNumber.length)
                    assertTrue(!stored.decodeToString().contains(cardNumber))
                }
                store.saveWallet(card.copy(name = "Renamed card"))
                assertEquals(cardNumber, store.loadWalletNumber(card.id))
                val cleared = store.saveWallet(card.copy(statementDay = null, paymentDueDay = null), "")
                    .wallets.first { it.id == card.id }
                assertNull(store.loadWalletNumber(card.id))
                assertNull(cleared.numberEnding)
                assertNull(cleared.statementDay)
                assertNull(cleared.paymentDueDay)
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun defaultCurrencyIsInrAndConvertsWalletsAndTransactionsToCustomAndPredefinedCurrencies() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "currency-flow-test-${UUID.randomUUID()}.db"
        val now = Instant.now()
        try {
            LedgerStore(context, databaseName).use { store ->
                val initial = store.load()
                assertEquals("INR", initial.currencyCode)

                val bank = store.saveWallet(
                    Wallet(name = "Primary", type = WalletType.Bank, openingBalance = 100_000)
                ).wallets.single()
                val cash = store.saveWallet(
                    Wallet(name = "Cash", type = WalletType.Cash, openingBalance = 20_000)
                ).wallets.first { it.type == WalletType.Cash }

                store.saveTransaction(
                    Transaction(
                        title = "Coffee",
                        amount = 10_000,
                        type = TransactionType.Expense,
                        category = "Food & drink",
                        date = now,
                        walletId = bank.id
                    )
                )
                store.saveTransaction(
                    Transaction(
                        title = "ATM",
                        amount = 5_000,
                        type = TransactionType.Transfer,
                        category = "Transfer",
                        date = now,
                        walletId = bank.id,
                        destinationId = cash.id
                    )
                )

                val usdLedger = store.setCurrency(
                    source = "INR",
                    code = "USD",
                    enteredRate = "0.012".toBigDecimal(),
                    convert = true,
                    inverseRate = "83.33".toBigDecimal()
                )
                assertEquals("USD", usdLedger.currencyCode)
                assertEquals("83.33", usdLedger.currencyRates["INR"])
                val usdBank = usdLedger.wallets.first { it.id == bank.id }
                val usdCash = usdLedger.wallets.first { it.id == cash.id }
                // 1000.00 INR * 0.012 = 12.00 USD (1200 minor) opening; -1.20 expense; -0.60 transfer => 10.20 USD (1020 minor)
                assertEquals(1_200L, usdBank.openingBalance)
                assertEquals(1_020L, usdBank.balance)
                // 200.00 INR * 0.012 = 2.40 USD (240 minor) opening; +0.60 transfer => 3.00 USD (300 minor)
                assertEquals(240L, usdCash.openingBalance)
                assertEquals(300L, usdCash.balance)

                val customLedger = store.setCurrency(
                    source = "USD",
                    code = "Credits",
                    enteredRate = "10".toBigDecimal(),
                    convert = true,
                    customSymbol = "CR",
                    customDigits = 0
                )
                assertEquals("Credits", customLedger.currencyCode)
                assertEquals("CR", customLedger.currencySymbol)
                assertEquals(0, customLedger.currencyDigits)
                // 12.00 USD * 10 = 120 Credits (0 decimals)
                assertEquals(120L, customLedger.wallets.first { it.id == bank.id }.openingBalance)
                assertEquals(102L, customLedger.wallets.first { it.id == bank.id }.balance)
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun categoryCrudPropagatesToTransactionsAndPersistsAcrossReopen() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "category-flow-test-${UUID.randomUUID()}.db"
        val now = Instant.now()
        try {
            LedgerStore(context, databaseName).use { store ->
                val bank = store.saveWallet(
                    Wallet(name = "Everyday", type = WalletType.Bank, openingBalance = 50_000)
                ).wallets.single()

                val created = store.saveCategory(
                    existingName = null,
                    type = TransactionType.Expense,
                    name = "Pets",
                    iconKey = "Gift",
                    colorArgb = 0xFFE65A8EL
                )
                assertTrue("Pets" in created.categoryOptions(TransactionType.Expense))
                assertEquals("Gift", created.categoryIconKey("Pets", TransactionType.Expense))
                assertEquals(0xFFE65A8EL, created.categoryColorArgb("Pets", TransactionType.Expense))

                val ordered = store.saveCategoryOrder(
                    TransactionType.Expense,
                    listOf("Pets", "Bills", "Food & drink")
                )
                assertEquals(
                    listOf("Pets", "Bills", "Food & drink"),
                    ordered.categoryOptions(TransactionType.Expense).take(3)
                )

                store.saveTransaction(
                    Transaction(
                        title = "Vet visit",
                        amount = 2_000,
                        type = TransactionType.Expense,
                        category = "Pets",
                        date = now,
                        walletId = bank.id
                    )
                )
                store.saveTransaction(
                    Transaction(
                        title = "Coffee",
                        amount = 500,
                        type = TransactionType.Expense,
                        category = "Food & drink",
                        date = now,
                        walletId = bank.id
                    )
                )

                val renamedCustom = store.saveCategory(
                    existingName = "Pets",
                    type = TransactionType.Expense,
                    name = "Pet care",
                    iconKey = "Medical",
                    colorArgb = 0xFF0E9F6EL
                )
                assertTrue("Pet care" in renamedCustom.categoryOptions(TransactionType.Expense))
                assertTrue("Pets" !in renamedCustom.categoryOptions(TransactionType.Expense))
                assertEquals("Pet care", renamedCustom.categoryOptions(TransactionType.Expense).first())
                assertEquals(0xFF0E9F6EL, renamedCustom.categoryColorArgb("Pet care", TransactionType.Expense))
                assertEquals(
                    "Pet care",
                    renamedCustom.transactions.first { it.title == "Vet visit" }.category
                )

                val renamedBuiltIn = store.saveCategory(
                    existingName = "Food & drink",
                    type = TransactionType.Expense,
                    name = "Dining",
                    iconKey = "Utensils",
                    colorArgb = 0xFFFF6B4AL
                )
                assertTrue("Dining" in renamedBuiltIn.categoryOptions(TransactionType.Expense))
                assertTrue("Food & drink" !in renamedBuiltIn.categoryOptions(TransactionType.Expense))
                assertEquals(
                    listOf("Pet care", "Bills", "Dining"),
                    renamedBuiltIn.categoryOptions(TransactionType.Expense).take(3)
                )
                assertEquals(
                    "Dining",
                    renamedBuiltIn.transactions.first { it.title == "Coffee" }.category
                )

                val afterHide = store.deleteCategory(TransactionType.Expense, "Entertainment")
                assertTrue("Entertainment" !in afterHide.categoryOptions(TransactionType.Expense))
                assertTrue("Entertainment" in afterHide.hiddenBuiltInCategories(TransactionType.Expense))

                val afterDelete = store.deleteCategory(TransactionType.Expense, "Pet care")
                assertTrue("Pet care" !in afterDelete.categoryOptions(TransactionType.Expense))
                assertEquals("Bills", afterDelete.categoryOptions(TransactionType.Expense).first())
                assertEquals(
                    "Others",
                    afterDelete.transactions.first { it.title == "Vet visit" }.category
                )

                val afterClearOrder = store.clearCategoryOrder(TransactionType.Expense)
                assertTrue(afterClearOrder.categoryOrders[TransactionType.Expense].isNullOrEmpty())

                val restored = store.restoreHiddenCategories(TransactionType.Expense)
                assertTrue("Entertainment" in restored.categoryOptions(TransactionType.Expense))
                assertTrue("Food & drink" in restored.categoryOptions(TransactionType.Expense))

                store.saveCategoryOrder(
                    TransactionType.Expense,
                    listOf("Bills", "Dining", "Entertainment")
                )
            }

            LedgerStore(context, databaseName).use { reopened ->
                val snapshot = reopened.load()
                assertTrue("Entertainment" in snapshot.categoryOptions(TransactionType.Expense))
                assertEquals(0xFFFF6B4AL, snapshot.categoryColorArgb("Dining", TransactionType.Expense))
                assertEquals(
                    listOf("Bills", "Dining", "Entertainment"),
                    snapshot.categoryOptions(TransactionType.Expense).take(3)
                )

                val jsonBackup = snapshot.toBackup()
                val parsed = readLedgerBackup(jsonBackup)
                assertEquals(snapshot.customCategories, parsed.customCategories)
                assertEquals(snapshot.categoryOrders, parsed.categoryOrders)
                assertEquals(0xFFFF6B4AL, parsed.categoryColorArgb("Dining", TransactionType.Expense))
                assertEquals(
                    listOf("Bills", "Dining", "Entertainment"),
                    parsed.categoryOptions(TransactionType.Expense).take(3)
                )
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun deletingCategoryDoesNotSilentlyReduceACombinedBudget() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "category-budget-merge-${UUID.randomUUID()}.db"
        try {
            LedgerStore(context, databaseName).use { store ->
                val date = LocalDate.of(2026, 8, 1)
                store.saveBudget(Budget(category = Ledger.FallbackCategory, amount = Ledger.MaxAmount, startDate = date))
                val original = store.saveBudget(Budget(category = "Shopping", amount = 1L, startDate = date))

                val result = runCatching { store.deleteCategory(TransactionType.Expense, "Shopping") }

                assertTrue(result.exceptionOrNull() is IllegalArgumentException)
                assertEquals(original, store.load())
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun repeatingAndCustomBudgetsPersistAcrossReopenAndBackup() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "budget-flow-test-${UUID.randomUUID()}.db"
        try {
            LedgerStore(context, databaseName).use { store ->
                val afterMonthly = store.saveBudget(
                    Budget(
                        category = "Food & drink",
                        amount = 50_000L,
                        startDate = LocalDate.of(2026, 12, 1),
                        endDate = null,
                        repeatsMonthly = true,
                    )
                )
                val monthly = afterMonthly.budgets.single()
                assertTrue(monthly.repeatsMonthly)

                val afterCustom = store.saveBudget(
                    Budget(
                        category = "Shopping",
                        amount = 20_000L,
                        startDate = LocalDate.of(2026, 12, 1),
                        endDate = LocalDate.of(2026, 12, 31),
                        repeatsMonthly = false,
                    )
                )
                assertEquals(2, afterCustom.budgets.size)
            }

            LedgerStore(context, databaseName).use { reopened ->
                val snapshot = reopened.load()
                val food = snapshot.budgets.first { it.category == "Food & drink" }
                val shopping = snapshot.budgets.first { it.category == "Shopping" }
                assertTrue(food.repeatsMonthly)
                assertTrue(!shopping.repeatsMonthly)

                val parsed = readLedgerBackup(snapshot.toBackup())
                assertEquals(snapshot.budgets.map { it.category to it.repeatsMonthly }, parsed.budgets.map { it.category to it.repeatsMonthly })

                val afterDelete = reopened.deleteBudget(shopping.id)
                assertEquals(listOf("Food & drink"), afterDelete.budgets.map { it.category })
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun subscriptionsPersistEditPauseCascadeAndBackupRoundTrip() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "subscription-flow-test-${UUID.randomUUID()}.db"
        try {
            LedgerStore(context, databaseName).use { store ->
                val withWallets = store.saveWallet(Wallet(name = "Main Card", type = WalletType.Card, openingBalance = 0L))
                val cardId = withWallets.wallets.single().id
                val withBank = store.saveWallet(Wallet(name = "Main Bank", type = WalletType.Bank, openingBalance = 100_000L))
                val bankId = withBank.wallets.first { it.name == "Main Bank" }.id

                val missingWallet = runCatching {
                    store.saveSubscription(
                        Subscription(
                            name = "No wallet",
                            amount = 1_000L,
                            category = "Bills",
                            cycle = SubscriptionCycle.Monthly,
                            startDate = LocalDate.of(2026, 12, 1),
                            walletId = null,
                        )
                    )
                }.exceptionOrNull()
                assertTrue(missingWallet is IllegalArgumentException)

                val withFirst = store.saveSubscription(
                    Subscription(
                        name = "Streaming",
                        amount = 64_900L,
                        category = "Entertainment",
                        cycle = SubscriptionCycle.Monthly,
                        startDate = LocalDate.of(2026, 12, 10),
                        walletId = cardId,
                        active = true,
                    )
                )
                val first = withFirst.subscriptions.single()
                assertEquals("Streaming", first.name)
                assertEquals(cardId, first.walletId)

                val withSecond = store.saveSubscription(
                    Subscription(
                        name = "Domain",
                        amount = 120_000L,
                        category = "Others",
                        cycle = SubscriptionCycle.Yearly,
                        startDate = LocalDate.of(2026, 12, 20),
                        walletId = bankId,
                        active = true,
                    )
                )
                assertEquals(2, withSecond.subscriptions.size)

                val afterPause = store.saveSubscription(first.copy(amount = 69_900L, active = false))
                val updatedFirst = afterPause.subscriptions.first { it.id == first.id }
                assertEquals(69_900L, updatedFirst.amount)
                assertTrue(!updatedFirst.active)

                val afterRename = store.saveCategory(
                    existingName = "Entertainment",
                    type = TransactionType.Expense,
                    name = "Media",
                    iconKey = "Play",
                    colorArgb = 0xFF9B6EF3L,
                )
                assertEquals("Media", afterRename.subscriptions.first { it.id == first.id }.category)

                val afterWalletDelete = store.deleteWallet(cardId)
                assertEquals(null, afterWalletDelete.subscriptions.first { it.id == first.id }.walletId)
            }

            LedgerStore(context, databaseName).use { reopened ->
                val snapshot = reopened.load()
                assertEquals(2, snapshot.subscriptions.size)
                val streaming = snapshot.subscriptions.first { it.name == "Streaming" }
                assertEquals("Media", streaming.category)
                assertEquals(69_900L, streaming.amount)
                assertTrue(!streaming.active)
                assertEquals(null, streaming.walletId)

                val parsed = readLedgerBackup(snapshot.toBackup())
                assertEquals(
                    snapshot.subscriptions.map { listOf(it.name, it.amount, it.category, it.cycle, it.active) },
                    parsed.subscriptions.map { listOf(it.name, it.amount, it.category, it.cycle, it.active) }
                )

                val afterDelete = reopened.deleteSubscription(streaming.id)
                assertEquals(listOf("Domain"), afterDelete.subscriptions.map { it.name })
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun walletOrderPersistsAcrossReopenAndBackup() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "wallet-order-test-${UUID.randomUUID()}.db"
        try {
            val reorderedIds = LedgerStore(context, databaseName).use { store ->
                val w1 = store.saveWallet(Wallet(name = "Main Bank", type = WalletType.Bank, openingBalance = 100_000)).wallets.last()
                val w2 = store.saveWallet(Wallet(name = "Everyday Card", type = WalletType.Card, openingBalance = 0)).wallets.last()
                val w3 = store.saveWallet(Wallet(name = "Cash", type = WalletType.Cash, openingBalance = 20_000)).wallets.last()

                val targetOrder = listOf(w3.id, w1.id, w2.id)
                val afterSave = store.saveWalletOrder(targetOrder)
                assertEquals(targetOrder, afterSave.wallets.map { it.id })
                targetOrder
            }

            LedgerStore(context, databaseName).use { reopened ->
                val snapshot = reopened.load()
                assertEquals(reorderedIds, snapshot.wallets.map { it.id })

                val parsed = readLedgerBackup(snapshot.toBackup())
                assertEquals(reorderedIds, parsed.wallets.map { it.id })
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun deleteAllDataWipesLedgerAndResetsCurrencyToDefault() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "delete-all-test-${UUID.randomUUID()}.db"
        val now = Instant.now()
        try {
            LedgerStore(context, databaseName).use { store ->
                val wallet = store.saveWallet(
                    Wallet(name = "Main Bank", type = WalletType.Bank, openingBalance = 100_000)
                ).wallets.single()
                store.saveTransaction(
                    Transaction(
                        title = "Groceries",
                        amount = 2_500,
                        type = TransactionType.Expense,
                        category = "Food & drink",
                        date = now,
                        walletId = wallet.id,
                    )
                )
                store.saveCategory(null, TransactionType.Expense, "Pets", "Gift", 0xFFE65A8EL)
                store.deleteCategory(TransactionType.Expense, "Entertainment")
                store.saveCategoryOrder(TransactionType.Expense, listOf("Pets", "Bills"))
                store.saveBudget(
                    Budget(
                        category = "Food & drink",
                        amount = 50_000L,
                        startDate = LocalDate.of(2026, 12, 1),
                        endDate = null,
                        repeatsMonthly = true,
                    )
                )
                store.saveSubscription(
                    Subscription(
                        name = "Streaming",
                        amount = 10_000L,
                        category = "Bills",
                        cycle = SubscriptionCycle.Monthly,
                        startDate = LocalDate.of(2026, 12, 1),
                        walletId = wallet.id,
                    )
                )
                store.setCurrency(
                    source = "INR",
                    code = "USD",
                    enteredRate = "0.012".toBigDecimal(),
                    convert = true,
                )

                val wiped = store.deleteAllData()
                assertEquals("INR", wiped.currencyCode)
                assertNull(wiped.currencySymbol)
                assertNull(wiped.currencyDigits)
                assertTrue(wiped.wallets.isEmpty())
                assertTrue(wiped.transactions.isEmpty())
                assertTrue(wiped.customCategories.isEmpty())
                assertTrue(wiped.hiddenCategories.isEmpty())
                assertTrue(wiped.categoryOrders.isEmpty())
                assertTrue(wiped.budgets.isEmpty())
                assertTrue(wiped.subscriptions.isEmpty())
                assertTrue(wiped.currencyRates.isEmpty())
            }

            LedgerStore(context, databaseName).use { reopened ->
                val snapshot = reopened.load()
                assertEquals("INR", snapshot.currencyCode)
                assertTrue(snapshot.wallets.isEmpty())
                assertTrue(snapshot.transactions.isEmpty())
                assertTrue(snapshot.budgets.isEmpty())
                assertTrue(snapshot.subscriptions.isEmpty())
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun fullBackupRestorePreservesWalletOrderNumberEndingCategoriesColorsRatesBudgetsAndSubscriptions() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "full-restore-test-${UUID.randomUUID()}.db"
        try {
            val password = "home flow test password"
            val backup = LedgerStore(context, databaseName).use { store ->
                val w1 = store.saveWallet(
                    Wallet(name = "Main Bank", type = WalletType.Bank, openingBalance = 120_000L),
                    number = "123456784821",
                ).wallets.last()
                val w2 = store.saveWallet(
                    Wallet(
                        name = "Travel Card",
                        type = WalletType.Card,
                        openingBalance = 0L,
                        statementDay = 7,
                        paymentDueDay = 24,
                    ),
                    number = "4111111111119014",
                ).wallets.last()
                val w3 = store.saveWallet(
                    Wallet(name = "Pocket Cash", type = WalletType.Cash, openingBalance = 15_000L),
                ).wallets.last()

                store.saveWalletOrder(listOf(w3.id, w1.id, w2.id))
                store.saveTransaction(
                    Transaction(
                        title = "Coffee",
                        amount = 4_500L,
                        type = TransactionType.Expense,
                        category = "Food & drink",
                        date = Instant.parse("2026-12-01T10:00:00Z"),
                        walletId = w2.id,
                    )
                )
                store.saveCategory(null, TransactionType.Expense, "Pets", "Gift", 0xFFE65A8EL)
                store.deleteCategory(TransactionType.Expense, "Entertainment")
                store.saveCategoryOrder(TransactionType.Expense, listOf("Pets", "Food & drink", "Bills"))
                store.saveBudget(
                    Budget(
                        category = "Pets",
                        amount = 25_000L,
                        startDate = LocalDate.of(2026, 12, 1),
                        endDate = LocalDate.of(2026, 12, 31),
                        repeatsMonthly = false,
                    )
                )
                store.saveSubscription(
                    Subscription(
                        name = "Vet Plan",
                        amount = 9_900L,
                        category = "Pets",
                        cycle = SubscriptionCycle.Monthly,
                        startDate = LocalDate.of(2026, 12, 5),
                        walletId = w2.id,
                        active = false,
                    )
                )
                store.setCurrency(
                    source = "INR",
                    code = "USD",
                    enteredRate = "0.012".toBigDecimal(),
                    convert = true,
                    inverseRate = "83.33".toBigDecimal(),
                )
                val snapshot = store.snapshot()
                FullBackup.write(snapshot.ledger, BackupAppPreferences(), snapshot.walletNumbers(), password)
            }

            LedgerStore(context, databaseName).use { store ->
                store.deleteAllData()
                val envelope = FullBackup.envelope(backup) as BackupEnvelope.Encrypted
                val parsed = FullBackup.read(envelope.json, password)
                store.restoreBackup(parsed.ledger, parsed.walletNumbers)
            }

            LedgerStore(context, databaseName).use { reopened ->
                val restored = reopened.load()
                assertEquals("USD", restored.currencyCode)
                assertEquals(listOf("Pocket Cash", "Main Bank", "Travel Card"), restored.wallets.map { it.name })
                assertEquals("4821", restored.wallets[1].numberEnding)
                assertEquals("9014", restored.wallets[2].numberEnding)
                assertEquals(7, restored.wallets[2].statementDay)
                assertEquals(24, restored.wallets[2].paymentDueDay)
                assertEquals(0xFFE65A8EL, restored.categoryColorArgb("Pets", TransactionType.Expense))
                assertTrue(HiddenCategory(TransactionType.Expense, "Entertainment") in restored.hiddenCategories)
                assertEquals(
                    listOf("Pets", "Food & drink", "Bills"),
                    restored.categoryOptions(TransactionType.Expense).take(3),
                )
                assertEquals(1, restored.budgets.size)
                assertEquals(false, restored.budgets.single().repeatsMonthly)
                assertEquals(1, restored.subscriptions.size)
                assertEquals(false, restored.subscriptions.single().active)
                assertEquals(restored.wallets[2].id, restored.subscriptions.single().walletId)
                assertEquals(
                    setOf(
                        CurrencyRate("INR", "USD", "0.012"),
                        CurrencyRate("USD", "INR", "83.33"),
                    ),
                    restored.allCurrencyRates.toSet(),
                )
                assertEquals("83.33", restored.currencyRates["INR"])
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }
}
