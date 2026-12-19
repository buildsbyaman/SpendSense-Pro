package com.buildsbyaman.spendsense.demo

import android.content.Context
import androidx.core.content.edit
import com.buildsbyaman.spendsense.preferences.commitChanges
import com.buildsbyaman.spendsense.finance.Budget
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.LedgerSnapshot
import com.buildsbyaman.spendsense.finance.LedgerStore
import com.buildsbyaman.spendsense.finance.MoneyUnit
import com.buildsbyaman.spendsense.finance.Subscription
import com.buildsbyaman.spendsense.finance.SubscriptionCycle
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.finance.calculateBalances
import com.buildsbyaman.spendsense.finance.readLedgerBackup
import com.buildsbyaman.spendsense.finance.toBackup
import com.buildsbyaman.spendsense.ui.backup.applyDemoLedgerChange
import com.buildsbyaman.spendsense.ui.backup.withStableLedgerSnapshot
import java.io.File
import java.io.FileOutputStream
import java.math.BigDecimal
import java.math.RoundingMode
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.Base64
import kotlin.random.Random
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object DemoDataSupport {
    private const val PREFS_NAME = "debug_demo_data"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_DEV_UNLOCKED = "developer_unlocked"
    private const val SNAPSHOT_FILE = "debug_pre_demo_backup.json"

    fun isDeveloperUnlocked(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DEV_UNLOCKED, false)

    fun setDeveloperUnlocked(context: Context, unlocked: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit { putBoolean(KEY_DEV_UNLOCKED, unlocked) }
    }

    fun isDemoDataEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)

    fun commitDemoEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        check(prefs.commitChanges { putBoolean(KEY_ENABLED, enabled) }) { "Couldn’t save Demo Mode state." }
        if (!enabled) File(appContext.filesDir, SNAPSHOT_FILE).delete()
    }

    fun clearState(context: Context, durable: Boolean = false) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (durable) {
            check(prefs.commitChanges { clear() }) { "Couldn’t clear demo settings." }
        } else {
            prefs.edit { clear() }
        }
        try {
            File(appContext.filesDir, SNAPSHOT_FILE).delete()
        } catch (_: SecurityException) {
            // Clearing demo preferences must still succeed if the snapshot is inaccessible.
        }
    }

    fun finishDemoAfterRestore(context: Context) {
        if (isDemoDataEnabled(context)) commitDemoEnabled(context, false)
    }

    suspend fun personalLedgerSnapshot(context: Context): LedgerSnapshot {
        val appContext = context.applicationContext
        val store = LedgerStore.get(appContext)
        return withStableLedgerSnapshot(store) {
            if (isDemoDataEnabled(appContext)) {
                withContext(Dispatchers.IO) { readSnapshot(File(appContext.filesDir, SNAPSHOT_FILE)) }
            } else {
                store.snapshot()
            }
        }
    }

    private fun readSnapshot(file: File): LedgerSnapshot {
        check(file.isFile) { "The saved personal ledger is missing." }
        val json = JSONObject(file.readText())
        val numbers = json.optJSONObject("localEncryptedWalletNumbers")
        val decoder = Base64.getDecoder()
        val encryptedNumbers = numbers?.keys()?.asSequence()?.associate { id ->
            id.toLong() to decoder.decode(numbers.getString(id))
        }.orEmpty()
        return LedgerSnapshot(readLedgerBackup(json.toString()), encryptedNumbers)
    }

    suspend fun setDemoData(
        context: Context,
        currentLedger: Ledger,
        enable: Boolean,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): Ledger {
        val appContext = context.applicationContext
        val store = LedgerStore.get(appContext)
        val snapshotFile = File(appContext.filesDir, SNAPSHOT_FILE)

        return applyDemoLedgerChange(appContext, store, enable) {
            if (enable) {
                if (!isDemoDataEnabled(appContext)) {
                    val snapshot = store.snapshot()
                    withContext(Dispatchers.IO) {
                        val encoder = Base64.getEncoder()
                        val snapshotJson = JSONObject(snapshot.ledger.toBackup()).apply {
                            put("localEncryptedWalletNumbers", JSONObject().apply {
                                snapshot.encryptedWalletNumbers.forEach { (id, bytes) ->
                                    put(id.toString(), encoder.encodeToString(bytes))
                                }
                            })
                        }
                        val staged = File(snapshotFile.parentFile, "${snapshotFile.name}.staged")
                        try {
                            FileOutputStream(staged).use { stream ->
                                stream.write(snapshotJson.toString().encodeToByteArray())
                                stream.fd.sync()
                            }
                            Files.move(staged.toPath(), snapshotFile.toPath(), StandardCopyOption.ATOMIC_MOVE)
                        } finally {
                            staged.delete()
                        }
                    }
                }
                val demoLedger = withContext(Dispatchers.Default) {
                    buildDemoLedger(
                        currencyCode = currentLedger.currencyCode,
                        currencySymbol = currentLedger.currencySymbol,
                        currencyDigits = currentLedger.currencyDigits,
                        now = now,
                    )
                }
                demoLedger to emptyMap()
            } else {
                withContext(Dispatchers.IO) {
                    val saved = readSnapshot(snapshotFile)
                    saved.ledger to saved.walletNumbers()
                }
            }
        }
    }

    fun buildDemoLedger(
        currencyCode: String = "INR",
        currencySymbol: String? = null,
        currencyDigits: Int? = null,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): Ledger {
        val unit = MoneyUnit(currencyCode, currencySymbol, currencyDigits)
        val digits = unit.digits
        val scale = if (currencyCode in HIGH_UNIT_CURRENCIES || digits == 0) 20.0 else 1.0

        fun money(baseMajor: Double): Long = BigDecimal.valueOf(baseMajor * scale)
            .movePointRight(digits)
            .setScale(0, RoundingMode.HALF_UP)
            .longValueExact()
            .coerceAtLeast(1L)

        val wallets = listOf(
            Wallet(
                id = 1L,
                name = "Main Bank",
                type = WalletType.Bank,
                openingBalance = money(3_400.0),
            ),
            Wallet(
                id = 2L,
                name = "Everyday Card",
                type = WalletType.Card,
                openingBalance = 0L,
                statementDay = 12,
                paymentDueDay = 28,
            ),
            Wallet(
                id = 3L,
                name = "UPI Wallet",
                type = WalletType.Digital,
                openingBalance = money(180.0),
            ),
            Wallet(
                id = 4L,
                name = "Cash",
                type = WalletType.Cash,
                openingBalance = money(95.0),
            ),
        )

        val firstDay = LocalDate.of(2026, 1, 1)
        val lastDay = firstDay.plusYears(1).minusDays(1)
        val budgets = listOf(
            Budget(id = 1L, category = "Food & drink", amount = money(1_100.0), startDate = firstDay),
            Budget(id = 2L, category = "Bills", amount = money(1_450.0), startDate = firstDay),
            Budget(id = 3L, category = "Transport", amount = money(700.0), startDate = firstDay),
            Budget(id = 4L, category = "Shopping", amount = money(850.0), startDate = firstDay),
        )
        val subscriptions = listOf(
            Subscription(1L, "Streaming & cloud", money(24.0), "Entertainment", SubscriptionCycle.Monthly, firstDay.withDayOfMonth(10), walletId = 2L),
            Subscription(2L, "Fiber & mobile plan", money(55.0), "Bills", SubscriptionCycle.Monthly, firstDay.withDayOfMonth(14), walletId = 3L),
            Subscription(3L, "Gym membership", money(165.0), "Health", SubscriptionCycle.Quarterly, firstDay.withDayOfMonth(18), walletId = 2L),
            Subscription(4L, "Design suite", money(180.0), "Others", SubscriptionCycle.Yearly, firstDay.withDayOfMonth(25), walletId = 1L),
        )
        val scheduledPayments = subscriptions.flatMap { subscription ->
            subscription.billingDatesInRange(firstDay, lastDay).map { it to subscription }
        }.groupBy({ it.first }, { it.second })
        val random = Random(firstDay.year)
        val transactions = buildList {
            for (day in generateSequence(firstDay) { it.plusDays(1).takeIf { next -> next <= lastDay } }) {
                fun record(
                    title: String,
                    type: TransactionType,
                    category: String,
                    amount: Long,
                    time: LocalTime,
                    walletId: Long,
                    destinationId: Long? = null,
                ) = add(
                    Transaction(
                        id = size.toLong() + 1,
                        title = title,
                        amount = amount,
                        type = type,
                        category = category,
                        date = day.atTime(time).atZone(now.zone).toInstant(),
                        walletId = walletId,
                        destinationId = destinationId,
                    ),
                )

                dailyPurchases.shuffled(random).take(random.nextInt(12, 21)).forEachIndexed { index, purchase ->
                    val time = LocalTime.of(8, 0).plusMinutes(index * 40L + random.nextLong(30))
                    val amount = money(purchase.majorAmount * random.nextDouble(0.75, 1.30))
                    record(purchase.title, TransactionType.Expense, purchase.category, amount, time, purchase.walletId)
                }
                if (day.dayOfYear % 7 == 1) {
                    record("UPI wallet top-up", TransactionType.Transfer, "Transfer", money(290.0), LocalTime.of(7, 45), 1L, 3L)
                    record("ATM cash withdrawal", TransactionType.Transfer, "Transfer", money(120.0), LocalTime.of(8, 15), 1L, 4L)
                    record("Weekly groceries", TransactionType.Expense, "Food & drink", money(random.nextDouble(65.0, 120.0)), LocalTime.of(17, 30), 2L)
                }
                when (day.dayOfMonth) {
                    1 -> record("Monthly salary", TransactionType.Income, "Salary", money(9_200.0), LocalTime.of(7, 0), 1L)
                    2 -> record("Rent & utilities", TransactionType.Expense, "Bills", money(1_150.0), LocalTime.of(9, 0), 1L)
                    12 -> record("Freelance project", TransactionType.Income, "Freelance", money(random.nextDouble(550.0, 1_050.0)), LocalTime.of(15, 30), 1L)
                    21 -> record("Investment payout", TransactionType.Income, "Investments", money(random.nextDouble(105.0, 280.0)), LocalTime.of(11, 0), 1L)
                    28 -> record("Card statement payment", TransactionType.Transfer, "Transfer", money(1_400.0), LocalTime.of(17, 0), 1L, 2L)
                }
                scheduledPayments[day].orEmpty().forEach { subscription ->
                    record(subscription.name, TransactionType.Expense, subscription.category, subscription.amount, LocalTime.of(6, 0), checkNotNull(subscription.walletId))
                }
            }
        }.sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id })

        return Ledger(
            currencyCode = currencyCode,
            wallets = calculateBalances(wallets, transactions),
            transactions = transactions,
            currencySymbol = currencySymbol,
            currencyDigits = currencyDigits,
            budgets = budgets,
            subscriptions = subscriptions,
        )
    }

    private data class DemoPurchase(
        val title: String,
        val category: String,
        val majorAmount: Double,
        val walletId: Long,
    )

    private val dailyPurchases = listOf(
        DemoPurchase("Morning coffee", "Food & drink", 4.5, 3L),
        DemoPurchase("Breakfast bakery", "Food & drink", 5.0, 4L),
        DemoPurchase("Lunch special", "Food & drink", 12.0, 2L),
        DemoPurchase("Fresh produce", "Food & drink", 7.5, 4L),
        DemoPurchase("Dinner delivery", "Food & drink", 18.0, 2L),
        DemoPurchase("Tea and snacks", "Food & drink", 3.0, 3L),
        DemoPurchase("Metro fare", "Transport", 4.0, 3L),
        DemoPurchase("Bus ticket", "Transport", 2.0, 4L),
        DemoPurchase("Ride share", "Transport", 11.0, 2L),
        DemoPurchase("Parking fee", "Transport", 3.0, 3L),
        DemoPurchase("Market supplies", "Shopping", 10.0, 3L),
        DemoPurchase("Household essentials", "Shopping", 16.0, 2L),
        DemoPurchase("Bookshop purchase", "Shopping", 8.0, 2L),
        DemoPurchase("Electricity top-up", "Bills", 8.0, 1L),
        DemoPurchase("Mobile data pack", "Bills", 3.0, 3L),
        DemoPurchase("Pharmacy purchase", "Health", 7.0, 2L),
        DemoPurchase("Wellness supplies", "Health", 6.0, 1L),
        DemoPurchase("Movie rental", "Entertainment", 5.0, 2L),
        DemoPurchase("Gaming credit", "Entertainment", 5.5, 3L),
        DemoPurchase("Stationery", "Others", 4.0, 3L),
    )

    private val HIGH_UNIT_CURRENCIES = setOf("INR", "JPY", "KRW", "IDR", "VND")
}
