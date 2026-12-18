package com.buildsbyaman.spendsense.finance

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.buildsbyaman.spendsense.demo.DemoDataSupport
import com.buildsbyaman.spendsense.notifications.ReminderPreferences
import com.buildsbyaman.spendsense.preferences.ProfilePreferences
import com.buildsbyaman.spendsense.preferences.deleteProfileAvatar
import com.buildsbyaman.spendsense.preferences.restoreProfileAvatarFromBase64
import com.buildsbyaman.spendsense.ui.backup.UnsupportedBackupSettingException
import com.buildsbyaman.spendsense.ui.backup.applyRestoredBackup
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.util.Base64
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FullBackupTest {
    private val password = "a unique backup password"
    private val cardNumber = "0000123456789876"
    private val bankNumber = "000001234567890"
    private val numbers = mapOf(51L to cardNumber, 11L to bankNumber)
    private val date = LocalDate.parse("2026-08-21")

    private val ledger = Ledger(
        currencyCode = "TST",
        currencySymbol = "¤",
        currencyDigits = 3,
        wallets = listOf(
            Wallet(51, "Travel card", WalletType.Card, -321_005L, numberEnding = "9876", statementDay = 4, paymentDueDay = 23),
            Wallet(11, "Savings", WalletType.Bank, 9_007_199_254_740_993L, numberEnding = "7890"),
        ),
        transactions = listOf(
            Transaction(90, "Transfer", 48_007, TransactionType.Transfer, Ledger.FallbackCategory,
                Instant.parse("2026-08-21T21:45:10.123Z"), 11, 51),
            Transaction(41, "Train ticket", 1_732, TransactionType.Expense, "Rail",
                Instant.parse("2026-08-20T09:11:12.896Z"), 51),
        ),
        customCategories = listOf(
            CustomCategory(17, "Rail", TransactionType.Expense, "DirectionsRailway", 0xFF1849A9),
            CustomCategory(31, "Rewards", TransactionType.Income, "Star", null),
        ),
        hiddenCategories = setOf(HiddenCategory(TransactionType.Expense, "Shopping")),
        categoryOrders = mapOf(
            TransactionType.Expense to listOf("Rail", "Food & drink"),
            TransactionType.Income to listOf("Rewards", "Salary"),
        ),
        budgets = listOf(
            Budget(21, "Rail", 12_345, date, null, false),
            Budget(39, "Food & drink", 20_349, date, date.plusMonths(2), true),
        ),
        subscriptions = listOf(
            Subscription(71, "Train pass", 4_321, "Rail", SubscriptionCycle.Quarterly, date, date.plusMonths(8), 51, false),
            Subscription(87, "Snacks", 7_200, "Food & drink", SubscriptionCycle.Weekly, date.plusDays(2)),
        ),
        allCurrencyRates = listOf(
            CurrencyRate("TST", "INR", "1.23004000"),
            CurrencyRate("INR", "USD", "0.010807"),
        ),
    )

    private val preferences = BackupAppPreferences(
        profileName = "Test Profile",
        appearance = "Dark",
        refreshRate = "Hz120",
        monthStartDay = 17,
        appLock = true,
        expandWalletsOnScroll = true,
        primaryColorArgb = 0xFFBEDCF5L,
        secondaryColorArgb = 0xFFE67E22L,
        avatarBase64 = Base64.getEncoder().encodeToString(createAvatar()),
        includesAvatar = true,
        reminder = BackupReminderPreferences(
            true, 7, 35, "ExpenseCheckIn", "Weekly", "FRIDAY", "Silent", true,
            expenseCheckIn = false, budgetAlerts = true, subscriptionAlerts = true,
            cardBillAlerts = true, cardDueAlerts = true, cardBillDaysBefore = 2, cardDueDaysBefore = 5,
            subscriptionDaysBefore = 3,
            transactionReminders = listOf(TransactionReminder(
                id = "8efc512e-3c04-4869-96ea-fc18e99f10cf",
                label = "Move to savings",
                type = TransactionType.Transfer,
                firstDate = LocalDate.parse("2025-03-31"),
                cadence = TransactionReminderCadence.Monthly,
            )),
        ),
    )

    @Test
    fun completeBackupRestoresLedgerAndWalletNumbersIntoAnotherDatabase() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sourceName = "backup-source-${UUID.randomUUID()}.db"
        val targetName = "backup-target-${UUID.randomUUID()}.db"
        val source = LedgerStore(context, sourceName)
        val target = LedgerStore(context, targetName)
        try {
            // A full backup must preserve history beyond the UI's bounded paging window.
            val additionalTransactions = List(4_096) { index ->
                ledger.transactions[index % ledger.transactions.size].copy(
                    id = 1_000L + index,
                    date = Instant.parse("2026-08-21T00:00:00Z").plusSeconds(index.toLong()),
                )
            }
            val sourceLedger = source.restoreBackup(
                ledger.copy(transactions = ledger.transactions + additionalTransactions),
                numbers,
            )
            val snapshot = source.snapshot()
            assertEquals(4_098, snapshot.ledger.transactions.size)
            assertEquals(sourceLedger, snapshot.ledger)
            assertEquals(listOf(51L, 11L), snapshot.ledger.wallets.map(Wallet::id))
            assertEquals(ledger.categoryOrders, snapshot.ledger.categoryOrders)
            assertEquals(ledger.customCategories.associateBy(CustomCategory::id), snapshot.ledger.customCategories.associateBy(CustomCategory::id))
            assertEquals(numbers, snapshot.walletNumbers())
            val backupFile = File.createTempFile("spendsense-backup-test-", ".json", context.cacheDir)
            val file = try {
                backupFile.writeText(FullBackup.write(snapshot.ledger, preferences, snapshot.walletNumbers(), password))
                backupFile.readText()
            } finally {
                backupFile.delete()
            }

            assertFalse(file.contains(cardNumber))
            assertFalse(file.contains(bankNumber))
            assertFalse(file.contains("Travel card"))
            val restored = FullBackup.read(encryptedEnvelope(file), password)
            assertEquals(preferences, restored.preferences)
            assertEquals(17, restored.ledger.monthStartDay)
            assertEquals(numbers, restored.walletNumbers)
            val avatar = checkNotNull(restored.preferences?.avatarBase64)
            val avatarFile = checkNotNull(restoreProfileAvatarFromBase64(context, avatar))
            try {
                assertArrayEquals(Base64.getDecoder().decode(avatar), File(context.filesDir, avatarFile).readBytes())
            } finally {
                deleteProfileAvatar(context, avatarFile)
            }

            assertEquals(sourceLedger, target.restoreBackup(restored.ledger, restored.walletNumbers))
            target.saveWallet(Wallet(name = "Replace me", type = WalletType.Cash, openingBalance = 10))
            repeat(2) {
                assertEquals(sourceLedger, target.restoreBackup(restored.ledger, restored.walletNumbers))
                assertEquals(sourceLedger, target.load())
            }
            assertEquals(cardNumber, target.loadWalletNumber(51))
            assertEquals(bankNumber, target.loadWalletNumber(11))
        } finally {
            source.close()
            target.close()
            context.deleteDatabase(sourceName)
            context.deleteDatabase(targetName)
        }
    }

    @Test
    fun invalidBackupDoesNotChangeExistingData() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "backup-invalid-${UUID.randomUUID()}.db"
        try {
            LedgerStore(context, name).use { store ->
                val original = store.restoreBackup(ledger, numbers)
                val invalidLedgers = listOf(
                    ledger.copy(customCategories = ledger.customCategories + ledger.customCategories.first()),
                    ledger.copy(budgets = ledger.budgets + ledger.budgets.last().copy(id = ledger.budgets.first().id)),
                    ledger.copy(categoryOrders = mapOf(TransactionType.Expense to listOf("Rail", "Rail"))),
                    ledger.copy(subscriptions = ledger.subscriptions.map { it.copy(walletId = Long.MAX_VALUE) }),
                    ledger.copy(transactions = listOf(ledger.transactions.first().copy(destinationId = null))),
                )
                for (invalid in invalidLedgers) {
                    val failure = runCatching { store.restoreBackup(invalid, numbers, pendingPreferences = "{}") }.exceptionOrNull()
                    assertEquals(true, failure is IllegalArgumentException)
                    assertEquals(original, store.load())
                    assertEquals(null, store.pendingRestorePreferences())
                    assertEquals(numbers, store.snapshot().walletNumbers())
                }
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun sqliteFailureAfterReplacingRowsRollsBackLedgerAndRecoveryRecord() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "restore-write-failure-${UUID.randomUUID()}.db"
        try {
            LedgerStore(context, name).use { store ->
                val original = store.restoreBackup(ledger, numbers)
                store.writableDatabase.execSQL(
                    """
                    CREATE TRIGGER reject_restored_plan BEFORE INSERT ON subscription
                    BEGIN SELECT RAISE(ABORT, 'Injected restore failure'); END
                    """.trimIndent(),
                )
                val replacement = ledger.copy(wallets = ledger.wallets.map { it.copy(name = "Replacement") })
                val failure = runCatching {
                    store.restoreBackup(replacement, numbers, pendingPreferences = "{}")
                }.exceptionOrNull()
                assertEquals(true, failure is android.database.sqlite.SQLiteConstraintException)
                assertEquals(original, store.load())
                assertEquals(numbers, store.snapshot().walletNumbers())
                assertEquals(null, store.pendingRestorePreferences())
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun damagedCollectionsAndDuplicateRatesAreRejected() {
        val wrongType = ledger.backupJson(preferences).apply { put("budgets", "missing rows") }
        assertThrows(org.json.JSONException::class.java) { readLedgerBackupInternal(wrongType) }
        val duplicateRate = ledger.backupJson(preferences).apply {
            val rates = getJSONArray("currencyRates")
            rates.put(rates.getJSONObject(0))
        }
        assertThrows(IllegalArgumentException::class.java) { readLedgerBackupInternal(duplicateRate) }
        val coercedName = ledger.backupJson(preferences).apply {
            getJSONArray("wallets").getJSONObject(0).put("name", 123)
        }
        assertThrows(IllegalArgumentException::class.java) { readLedgerBackupInternal(coercedName) }
        val fractional = ledger.backupJson(preferences).apply {
            getJSONArray("transactions").getJSONObject(0).put("amount", 1.5)
        }
        assertThrows(IllegalArgumentException::class.java) { readLedgerBackupInternal(fractional) }
    }

    @Test
    fun interruptedRestoreCompletesProfileAfterReopeningVersion12Ledger() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val id = UUID.randomUUID().toString()
        val dbName = "restore-recovery-$id.db"
        val isolatedPreferences = object : android.content.ContextWrapper(context) {
            override fun getApplicationContext(): android.content.Context = this

            override fun getSharedPreferences(name: String, mode: Int): android.content.SharedPreferences =
                super.getSharedPreferences("$name-$id", mode)

            override fun getSystemService(name: String): Any? =
                if (name == android.content.Context.ALARM_SERVICE) null else super.getSystemService(name)
        }
        try {
            val original = LedgerStore(context, dbName).use { store ->
                val saved = store.restoreBackup(ledger, numbers)
                store.writableDatabase.execSQL("DROP TABLE pending_restore")
                store.writableDatabase.version = 12
                saved
            }

            val payload = org.json.JSONObject().apply {
                put("name", "Recovered Profile")
                put("appearance", "Dark")
                put("refreshRate", "Hz120")
                put("monthStartDay", 17)
                put("appLock", true)
                put("expandWalletsOnScroll", true)
                put("reminder", org.json.JSONObject().apply {
                    put("enabled", true)
                    put("hour", 7)
                    put("minute", 35)
                    put("type", "ExpenseCheckIn")
                    put("frequency", "Weekly")
                    put("weeklyDay", "FRIDAY")
                    put("alertStyle", "Silent")
                    put("skipIfLoggedToday", true)
                })
            }.toString()
            LedgerStore(context, dbName).use { store ->
                assertEquals(original, store.load())
                store.restoreBackup(ledger, numbers, pendingPreferences = payload)
                assertEquals(payload, store.pendingRestorePreferences())
            }

            LedgerStore(context, dbName).use { store ->
                com.buildsbyaman.spendsense.ui.backup.finishPendingBackupRestore(isolatedPreferences, store)
                assertEquals(null, store.pendingRestorePreferences())
                assertEquals("Recovered Profile", com.buildsbyaman.spendsense.preferences.ProfilePreferences.loadName(isolatedPreferences))
                val settings = com.buildsbyaman.spendsense.preferences.ProfilePreferences.loadSettings(isolatedPreferences)
                assertEquals(17, settings.monthStartDay)
                assertEquals(true, settings.appLock)
                assertEquals(true, settings.expandWalletsOnScroll)
                assertEquals("Dark", settings.appearance.name)
                assertEquals("Hz120", settings.refreshRate.name)
                val reminder = com.buildsbyaman.spendsense.notifications.ReminderPreferences.load(isolatedPreferences)
                assertEquals(
                    com.buildsbyaman.spendsense.notifications.ReminderSettings(
                        enabled = true,
                        hour = 7,
                        minute = 35,
                        frequency = com.buildsbyaman.spendsense.notifications.ReminderFrequency.Weekly,
                        weeklyDay = java.time.DayOfWeek.FRIDAY,
                        alertStyle = com.buildsbyaman.spendsense.notifications.ReminderAlertStyle.Silent,
                        skipIfLoggedToday = true,
                    ),
                    reminder,
                )
                assertEquals(original, store.load())
                assertEquals(numbers, store.snapshot().walletNumbers())
                com.buildsbyaman.spendsense.ui.backup.finishPendingBackupRestore(isolatedPreferences, store)

                val fullReminderPayload = org.json.JSONObject(payload).apply {
                    getJSONObject("reminder").apply {
                        put("expenseCheckIn", false)
                        put("budgetAlerts", true)
                        put("subscriptionAlerts", true)
                        put("cardBillAlerts", true)
                        put("cardDueAlerts", true)
                        put("cardBillDaysBefore", 2)
                        put("cardDueDaysBefore", 5)
                        put("subscriptionDaysBefore", 3)
                        put(
                            "transactionReminders",
                            checkNotNull(preferences.reminder).transactionReminders.toReminderJson(),
                        )
                    }
                }.toString()
                store.restoreBackup(ledger, numbers, pendingPreferences = fullReminderPayload)
                com.buildsbyaman.spendsense.ui.backup.finishPendingBackupRestore(isolatedPreferences, store)
                val recoveredReminder = com.buildsbyaman.spendsense.notifications.ReminderPreferences.load(isolatedPreferences)
                assertEquals(false, recoveredReminder.expenseCheckIn)
                assertEquals(true, recoveredReminder.budgetAlerts)
                assertEquals(true, recoveredReminder.subscriptionAlerts)
                assertEquals(true, recoveredReminder.cardBillAlerts)
                assertEquals(true, recoveredReminder.cardDueAlerts)
                assertEquals(2, recoveredReminder.cardBillDaysBefore)
                assertEquals(5, recoveredReminder.cardDueDaysBefore)
                assertEquals(3, recoveredReminder.subscriptionDaysBefore)
                assertEquals(checkNotNull(preferences.reminder).transactionReminders, recoveredReminder.transactionReminders)
            }
        } finally {
            context.deleteDatabase(dbName)
            context.deleteSharedPreferences("profile-$id")
            context.deleteSharedPreferences("reminders-$id")
            context.deleteSharedPreferences("debug_demo_data-$id")
        }
    }

    @Test
    fun interruptedDemoModeChangesAreReplayedAfterDatabaseReopen() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val id = UUID.randomUUID().toString()
        val databaseName = "demo-mode-recovery-$id.db"
        val isolatedFiles = File(context.cacheDir, id).apply { check(mkdir()) }
        val isolated = object : android.content.ContextWrapper(context) {
            override fun getApplicationContext(): android.content.Context = this
            override fun getFilesDir() = isolatedFiles
            override fun getSharedPreferences(name: String, mode: Int): android.content.SharedPreferences =
                super.getSharedPreferences("$name-$id", mode)
        }
        try {
            for (enabled in listOf(true, false)) {
                val saved = LedgerStore(context, databaseName).use { store ->
                    store.restoreBackup(ledger, numbers, """{"demoModeEnabled":$enabled}""")
                }
                assertEquals(!enabled, DemoDataSupport.isDemoDataEnabled(isolated))
                LedgerStore(context, databaseName).use { store ->
                    com.buildsbyaman.spendsense.ui.backup.finishPendingBackupRestore(isolated, store)
                    assertEquals(enabled, DemoDataSupport.isDemoDataEnabled(isolated))
                    assertEquals(saved, store.load())
                    assertEquals(null, store.pendingRestorePreferences())
                    assertEquals(null, ProfilePreferences.loadName(isolated))
                }
            }
        } finally {
            context.deleteDatabase(databaseName)
            context.deleteSharedPreferences("debug_demo_data-$id")
            context.deleteSharedPreferences("profile-$id")
            isolatedFiles.deleteRecursively()
        }
    }

    @Test
    fun deletingAllDataAlsoDiscardsAnInterruptedRestore() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "delete-pending-restore-${UUID.randomUUID()}.db"
        try {
            LedgerStore(context, databaseName).use { store ->
                val payload = """{"name":"Previous profile"}"""
                store.restoreBackup(ledger, numbers, payload)
                assertEquals(payload, store.pendingRestorePreferences())

                store.deleteAllData()

                assertEquals(null, store.pendingRestorePreferences())
                assertEquals(emptyList<Wallet>(), store.load().wallets)
                assertEquals(emptyList<Transaction>(), store.load().transactions)
                assertEquals(emptyMap<Long, String>(), store.snapshot().walletNumbers())
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun appRestoreReplacesProfileAndRemindersAndRejectsUnknownSettingsBeforeWriting() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val id = UUID.randomUUID()
        val dbName = "restore-profile-$id.db"
        val isolated = object : android.content.ContextWrapper(context) {
            override fun getApplicationContext(): android.content.Context = this
            override fun getSharedPreferences(name: String, mode: Int): android.content.SharedPreferences =
                super.getSharedPreferences("$name-$id", mode)
            override fun getSystemService(name: String): Any? =
                if (name == android.content.Context.ALARM_SERVICE) null else super.getSystemService(name)
        }
        var avatarFile: String? = null
        try {
            LedgerStore(context, dbName).use { store ->
                val file = FullBackup.write(ledger, preferences, numbers, password)
                val restored = FullBackup.read(encryptedEnvelope(file), password)
                var publishedLedger: Ledger? = null
                suspend fun restore(result: RestoredBackupResult, fresh: Boolean) = applyRestoredBackup(
                    context = isolated,
                    store = store,
                    restoredResult = result,
                    profileName = ProfilePreferences.loadName(isolated) ?: "SpendSense",
                    profileSettings = ProfilePreferences.loadSettings(isolated),
                    isWelcomeRestore = fresh,
                    onLedgerUpdated = { publishedLedger = it },
                    onRename = {},
                    onRestoredProfileSettingsChange = {},
                    onReminderSettingsUpdated = {},
                )

                restore(restored, fresh = true)
                val appliedProfile = ProfilePreferences.loadSettings(isolated)
                val appliedAvatar = checkNotNull(appliedProfile.avatarFile)
                avatarFile = appliedAvatar
                assertEquals(preferences.profileName, ProfilePreferences.loadName(isolated))
                assertEquals(preferences.appearance, appliedProfile.appearance.name)
                assertEquals(preferences.refreshRate, appliedProfile.refreshRate.name)
                assertEquals(preferences.monthStartDay, appliedProfile.monthStartDay)
                assertEquals(preferences.appLock, appliedProfile.appLock)
                assertEquals(preferences.expandWalletsOnScroll, appliedProfile.expandWalletsOnScroll)
                assertEquals(preferences.primaryColorArgb, appliedProfile.primaryColorArgb)
                assertEquals(preferences.secondaryColorArgb, appliedProfile.secondaryColorArgb)
                assertArrayEquals(
                    Base64.getDecoder().decode(checkNotNull(preferences.avatarBase64)),
                    File(context.filesDir, appliedAvatar).readBytes(),
                )
                val appliedReminder = ReminderPreferences.load(isolated)
                val expectedReminder = checkNotNull(preferences.reminder)
                assertEquals(expectedReminder.enabled, appliedReminder.enabled)
                assertEquals(expectedReminder.hour, appliedReminder.hour)
                assertEquals(expectedReminder.minute, appliedReminder.minute)
                assertEquals(expectedReminder.type, appliedReminder.type.name)
                assertEquals(expectedReminder.frequency, appliedReminder.frequency.name)
                assertEquals(expectedReminder.weeklyDay, appliedReminder.weeklyDay.name)
                assertEquals(expectedReminder.alertStyle, appliedReminder.alertStyle.name)
                assertEquals(expectedReminder.skipIfLoggedToday, appliedReminder.skipIfLoggedToday)
                assertEquals(expectedReminder.expenseCheckIn, appliedReminder.expenseCheckIn)
                assertEquals(expectedReminder.budgetAlerts, appliedReminder.budgetAlerts)
                assertEquals(expectedReminder.subscriptionAlerts, appliedReminder.subscriptionAlerts)
                assertEquals(expectedReminder.cardBillAlerts, appliedReminder.cardBillAlerts)
                assertEquals(expectedReminder.cardDueAlerts, appliedReminder.cardDueAlerts)
                assertEquals(expectedReminder.cardBillDaysBefore, appliedReminder.cardBillDaysBefore)
                assertEquals(expectedReminder.cardDueDaysBefore, appliedReminder.cardDueDaysBefore)
                assertEquals(expectedReminder.subscriptionDaysBefore, appliedReminder.subscriptionDaysBefore)
                assertEquals(expectedReminder.transactionReminders, appliedReminder.transactionReminders)
                assertEquals(publishedLedger, store.load())
                assertEquals(numbers, store.snapshot().walletNumbers())

                val invalid = restored.copy(preferences = preferences.copy(refreshRate = "Unknown"))
                store.saveWallet(Wallet(name = "Keep until valid restore", type = WalletType.Cash, openingBalance = 1))
                val before = store.load()
                val failure = runCatching { restore(invalid, fresh = false) }.exceptionOrNull()
                assertEquals(true, failure is UnsupportedBackupSettingException)
                assertEquals(before, store.load())
                assertEquals(appliedProfile, ProfilePreferences.loadSettings(isolated))
                assertEquals(appliedReminder, ReminderPreferences.load(isolated))
                assertEquals(null, store.pendingRestorePreferences())

                val oldAvatar = File(context.filesDir, appliedAvatar)
                restore(restored, fresh = false)
                avatarFile = ProfilePreferences.loadSettings(isolated).avatarFile
                assertFalse(oldAvatar.exists())
                assertEquals(appliedProfile.copy(avatarFile = avatarFile), ProfilePreferences.loadSettings(isolated))
                assertEquals(publishedLedger, store.load())
                assertFalse(store.load().wallets.any { it.name == "Keep until valid restore" })
                assertEquals(null, store.pendingRestorePreferences())

                val withoutPreferences = ledger.backupJson(null).apply { remove("monthStartDay") }
                val legacy = FullBackup.readLegacy(withoutPreferences)
                restore(legacy, fresh = false)
                assertEquals(null, legacy.preferences)
                assertEquals(appliedProfile.copy(avatarFile = avatarFile), ProfilePreferences.loadSettings(isolated))
                assertEquals(appliedReminder, ReminderPreferences.load(isolated))
                assertEquals(ledger.transactions, store.load().transactions)
                assertEquals(emptyMap<Long, String>(), store.snapshot().walletNumbers())
            }
        } finally {
            deleteProfileAvatar(context, avatarFile)
            context.deleteDatabase(dbName)
            context.deleteSharedPreferences("profile-$id")
            context.deleteSharedPreferences("reminders-$id")
            context.deleteSharedPreferences("debug_demo_data-$id")
        }
    }

    @Test
    fun envelopeRejectsTrailingObjectsAndDirectReadsRequireTheNativeHeader() {
        val encrypted = FullBackup.write(ledger, preferences, numbers, password)
        assertThrows(IllegalArgumentException::class.java) { FullBackup.envelope(encrypted + "{}") }
        val envelope = encryptedEnvelope(encrypted)
        envelope.put("version", 2)
        assertThrows(IllegalArgumentException::class.java) { FullBackup.read(envelope, password) }
    }

    @Test
    fun malformedSettingsCannotSilentlyDisableAppLockOrChangeTheReportingPeriod() {
        val invalidLock = ledger.backupJson(preferences).apply {
            getJSONObject("preferences").put("appLock", "invalid")
        }
        assertThrows(IllegalArgumentException::class.java) { readLedgerBackupInternal(invalidLock) }
        val invalidExpand = ledger.backupJson(preferences).apply {
            getJSONObject("preferences").put("expandWalletsOnScroll", "invalid")
        }
        assertThrows(IllegalArgumentException::class.java) { readLedgerBackupInternal(invalidExpand) }
        val invalidPrimaryColor = ledger.backupJson(preferences).apply {
            getJSONObject("preferences").put("primaryColorArgb", "not-a-color")
        }
        assertThrows(IllegalArgumentException::class.java) { readLedgerBackupInternal(invalidPrimaryColor) }
        val invalidStart = ledger.backupJson(preferences).apply {
            getJSONObject("preferences").put("monthStartDay", 32)
        }
        assertThrows(IllegalArgumentException::class.java) { readLedgerBackupInternal(invalidStart) }
        val invalidPrecision = ledger.backupJson(preferences).apply { put("currencyDigits", 2.5) }
        assertThrows(IllegalArgumentException::class.java) { readLedgerBackupInternal(invalidPrecision) }
        assertThrows(IllegalArgumentException::class.java) {
            FullBackup.write(ledger, preferences, numbers + (51L to "1234"), password)
        }
    }

    private fun createAvatar(): ByteArray {
        val bitmap = Bitmap.createBitmap(3, 3, Bitmap.Config.ARGB_8888)
        return try {
            ByteArrayOutputStream().use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
                output.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun encryptionRejectsWrongPasswordsAndModifiedFilesAndUsesFreshRandomness() {
        val first = FullBackup.write(ledger, preferences, numbers, password)
        val second = FullBackup.write(ledger, preferences, numbers, password)
        val envelope = encryptedEnvelope(first)
        val other = encryptedEnvelope(second)
        assertNotEquals(envelope.getString("nonce"), other.getString("nonce"))
        assertNotEquals(envelope.getString("salt"), other.getString("salt"))
        assertThrows(IllegalArgumentException::class.java) { FullBackup.read(envelope, "incorrect password") }
        val data = Base64.getDecoder().decode(envelope.getString("data"))
        data[0] = (data[0].toInt() xor 1).toByte()
        envelope.put("data", Base64.getEncoder().encodeToString(data))
        assertThrows(IllegalArgumentException::class.java) { FullBackup.read(envelope, password) }
    }

    private fun encryptedEnvelope(file: String) = (FullBackup.envelope(file) as BackupEnvelope.Encrypted).json

    @Test
    fun legacyLedgerBackupPreservesRelationshipsAndRejectsCsvExports() {
        val envelope = FullBackup.envelope(ledger.toBackup(preferences)) as BackupEnvelope.LegacyUnencrypted
        val restored = FullBackup.readLegacy(envelope.json)
        assertEquals(true, restored.isLegacy)
        assertEquals(ledger.wallets.map(Wallet::id), restored.ledger.wallets.map(Wallet::id))
        assertEquals(ledger.transactions, restored.ledger.transactions)
        assertEquals(ledger.categoryOrders, restored.ledger.categoryOrders)
        assertEquals(preferences.reminder, restored.preferences?.reminder)
        assertEquals(emptyMap<Long, String>(), restored.walletNumbers)

        val legacyReminderEnvelope = FullBackup.envelope(
            ledger.backupJson(preferences).apply {
                getJSONObject("preferences").getJSONObject("reminder").apply {
                    remove("cardBillDaysBefore")
                    remove("cardDueDaysBefore")
                    put("cardReminderDaysBefore", 4)
                    put("recurringAlerts", true)
                }
            }.toString(),
        ) as BackupEnvelope.LegacyUnencrypted
        val legacyRestored = FullBackup.readLegacy(legacyReminderEnvelope.json)
        assertEquals(4, legacyRestored.preferences?.reminder?.cardBillDaysBefore)
        assertEquals(4, legacyRestored.preferences?.reminder?.cardDueDaysBefore)

        val request = ExportRequest(includeTransactions = true, includeWallets = true)
        val csv = buildString { ledger.writeExport(this, request) }
        assertThrows(IllegalArgumentException::class.java) { FullBackup.envelope(csv) }
        assertFalse(csv.contains(cardNumber))
        assertFalse(csv.contains(bankNumber))
    }

    @Test
    fun exportedJsonRestoresAllIncludedDataAndReportsMissingWalletNumbers() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val id = UUID.randomUUID()
        val dbName = "export-restore-full-$id.db"
        val isolated = object : android.content.ContextWrapper(context) {
            override fun getApplicationContext(): android.content.Context = this
            override fun getSharedPreferences(name: String, mode: Int): android.content.SharedPreferences =
                super.getSharedPreferences("$name-$id", mode)
            override fun getSystemService(name: String): Any? =
                if (name == android.content.Context.ALARM_SERVICE) null else super.getSystemService(name)
        }
        var avatarFile: String? = null
        try {
            val request = ExportRequest(
                format = ExportFormat.Json,
                includeTransactions = true,
                includeWallets = true,
                includeCategoriesAndPlans = true,
                includePreferences = true,
                includeSummary = true,
            )
            val jsonText = buildString { ledger.writeExport(this, request, preferences = preferences) }
            assertFalse(jsonText.contains(cardNumber))
            assertFalse(jsonText.contains(bankNumber))

            val envelope = FullBackup.envelope(jsonText) as BackupEnvelope.JsonExport
            val restored = FullBackup.readExport(envelope.json)
            val expectedWallets = calculateBalances(ledger.wallets, ledger.transactions)
            assertEquals("exported JSON", restored.sourceLabel)
            assertEquals(expectedWallets.map(Wallet::id), restored.ledger.wallets.map(Wallet::id))
            assertEquals(expectedWallets.map(Wallet::balance), restored.ledger.wallets.map(Wallet::balance))
            assertEquals(ledger.transactions.toSet(), restored.ledger.transactions.toSet())
            assertEquals(ledger.customCategories, restored.ledger.customCategories)
            assertEquals(ledger.hiddenCategories, restored.ledger.hiddenCategories)
            assertEquals(ledger.categoryOrders, restored.ledger.categoryOrders)
            assertEquals(ledger.budgets, restored.ledger.budgets)
            assertEquals(ledger.subscriptions, restored.ledger.subscriptions)
            assertEquals(preferences, restored.preferences)
            assertEquals(
                listOf("Full bank account and card numbers (only last 4 digits are preserved)"),
                restored.missingDetails,
            )

            LedgerStore(context, dbName).use { store ->
                applyRestoredBackup(
                    context = isolated,
                    store = store,
                    restoredResult = restored,
                    profileName = "SpendSense",
                    profileSettings = ProfilePreferences.loadSettings(isolated),
                    isWelcomeRestore = true,
                    onLedgerUpdated = {},
                    onRename = {},
                    onRestoredProfileSettingsChange = {},
                    onReminderSettingsUpdated = {},
                )
                val appliedSettings = ProfilePreferences.loadSettings(isolated)
                avatarFile = appliedSettings.avatarFile
                assertEquals(preferences.profileName, ProfilePreferences.loadName(isolated))
                assertEquals(true, appliedSettings.expandWalletsOnScroll)
                assertEquals(0xFFBEDCF5L, appliedSettings.primaryColorArgb)
                assertEquals(0xFFE67E22L, appliedSettings.secondaryColorArgb)
                assertEquals(expectedWallets, store.load().wallets)

                // Restoring a Default-theme + scroll-off backup (both full and JSON export) resets theme & scroll.
                val defaultPrefs = BackupAppPreferences(
                    profileName = "Default User",
                    appearance = "Light",
                    refreshRate = "Hz90",
                    monthStartDay = 1,
                    appLock = false,
                    expandWalletsOnScroll = false,
                    primaryColorArgb = null,
                    secondaryColorArgb = null,
                    includesThemeColors = true,
                    includesAvatar = true,
                    reminder = preferences.reminder,
                )
                val defaultJsonText = buildString { ledger.writeExport(this, request, preferences = defaultPrefs) }
                val defaultJsonObj = org.json.JSONObject(defaultJsonText).getJSONObject("preferences")
                assertEquals(true, defaultJsonObj.has("primaryColorArgb"))
                assertEquals(true, defaultJsonObj.has("secondaryColorArgb"))
                assertEquals(false, defaultJsonObj.getBoolean("expandWalletsOnScroll"))

                val defaultJsonRestored = FullBackup.readExport(
                    (FullBackup.envelope(defaultJsonText) as BackupEnvelope.JsonExport).json,
                )
                assertEquals(true, defaultJsonRestored.preferences?.includesThemeColors)
                assertEquals(null, defaultJsonRestored.preferences?.primaryColorArgb)
                assertEquals(null, defaultJsonRestored.preferences?.secondaryColorArgb)
                assertEquals(false, defaultJsonRestored.preferences?.expandWalletsOnScroll)
                assertEquals(
                    listOf("Full bank account and card numbers (only last 4 digits are preserved)"),
                    defaultJsonRestored.missingDetails,
                )

                val defaultFullEncrypted = FullBackup.write(ledger, defaultPrefs, numbers, password)
                val defaultFullRestored = FullBackup.read(encryptedEnvelope(defaultFullEncrypted), password)
                applyRestoredBackup(
                    context = isolated,
                    store = store,
                    restoredResult = defaultFullRestored,
                    profileName = "SpendSense",
                    profileSettings = ProfilePreferences.loadSettings(isolated),
                    isWelcomeRestore = false,
                    onLedgerUpdated = {},
                    onRename = {},
                    onRestoredProfileSettingsChange = {},
                    onReminderSettingsUpdated = {},
                )
                val resetSettings = ProfilePreferences.loadSettings(isolated)
                assertEquals(false, resetSettings.expandWalletsOnScroll)
                assertEquals(null, resetSettings.primaryColorArgb)
                assertEquals(null, resetSettings.secondaryColorArgb)
            }
        } finally {
            deleteProfileAvatar(context, avatarFile)
            context.deleteDatabase(dbName)
            context.deleteSharedPreferences("profile-$id")
            context.deleteSharedPreferences("reminders-$id")
            context.deleteSharedPreferences("debug_demo_data-$id")
        }
    }

    @Test
    fun partialAndBlankExportedJsonOmitsBlankFieldsAndReportsWhatIsMissing() {
        val partialRequest = ExportRequest(
            format = ExportFormat.Json,
            includeTransactions = true,
            includeWallets = false,
            includeCategoriesAndPlans = false,
            includePreferences = true,
            columns = setOf(ExportColumn.Amount, ExportColumn.Wallet, ExportColumn.Destination),
            startDate = LocalDate.parse("2026-08-01"),
        )
        val raw = org.json.JSONObject(
            buildString {
                ledger.writeExport(
                    this,
                    partialRequest,
                    preferences = BackupAppPreferences(
                        profileName = "",
                        appearance = "",
                        refreshRate = null,
                        monthStartDay = 5,
                        expandWalletsOnScroll = true,
                        includesAvatar = false,
                    ),
                )
            },
        )
        val txs = raw.getJSONArray("transactions")
        txs.getJSONObject(0).put("title", "")
        txs.getJSONObject(0).put("category", "")
        txs.getJSONObject(0).put("type", "")
        txs.getJSONObject(1).remove("amount")
        txs.getJSONObject(1).remove("amountMinor")
        raw.getJSONObject("preferences").put("profileName", "")
        raw.getJSONObject("preferences").put("appearance", "")

        val envelope = FullBackup.envelope(raw.toString()) as BackupEnvelope.JsonExport
        val restored = FullBackup.readExport(envelope.json)

        assertEquals(1, restored.ledger.transactions.size)
        assertEquals(TransactionType.Transfer, restored.ledger.transactions.single().type)
        assertEquals(2, restored.ledger.wallets.size)
        assertEquals(true, restored.preferences?.expandWalletsOnScroll)
        assertEquals(null, restored.preferences?.profileName)
        assertEquals(null, restored.preferences?.appearance)
        assertEquals(true, restored.missingDetails.any { it.contains("Full bank account and card numbers") })
        assertEquals(true, restored.missingDetails.any { it.contains("Wallets (not included; placeholder wallets created") })
        assertEquals(true, restored.missingDetails.any { it.contains("Transaction titles (defaulted where blank)") })
        assertEquals(true, restored.missingDetails.any { it.contains("Transaction types (defaulted where blank)") })
        assertEquals(true, restored.missingDetails.any { it.contains("Transaction categories (defaulted where blank)") })
        assertEquals(true, restored.missingDetails.any { it.contains("Transaction dates (defaulted to export time where blank)") })
        assertEquals(true, restored.missingDetails.any { it.contains("1 transaction skipped (missing or zero amount)") })
        assertEquals(true, restored.missingDetails.any { it.contains("Custom categories, category order, budgets, and subscriptions") })
        assertEquals(true, restored.missingDetails.any { it.contains("Omitted preferences: profile name, appearance, refresh rate, app lock setting, profile photo, reminder settings, theme colors") })
        assertEquals(true, restored.missingDetails.any { it.contains("export filters") })
    }

    @Test
    fun backupJsonRejectsDuplicateFieldsAndExcessiveNesting() {
        val duplicate = """{"format":0,"format":1,"wallets":[],"transactions":[]}"""
        val nested = """{"format":1,"wallets":[],"transactions":[],"nested":""" +
            "[".repeat(40) + "0" + "]".repeat(40) + "}"
        for (file in listOf(duplicate, nested)) {
            assertThrows(IllegalArgumentException::class.java) { FullBackup.envelope(file) }
        }
    }

    @Test
    fun restoreRejectsUnsupportedEncryptedBackupVersions() {
        val file = """{"format":"spendsense-encrypted-backup","version":0}"""
        assertThrows(IllegalArgumentException::class.java) { FullBackup.envelope(file) }
    }
}
