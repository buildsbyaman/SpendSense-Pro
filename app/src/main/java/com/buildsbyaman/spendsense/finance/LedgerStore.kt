package com.buildsbyaman.spendsense.finance

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

internal data class DeletedTransaction(
    val transaction: Transaction,
    val occurrences: List<Pair<Long, Long>>,
)

internal data class LedgerSnapshot(
    val ledger: Ledger,
    val encryptedWalletNumbers: Map<Long, ByteArray>,
) {
    fun walletNumbers(): Map<Long, String> = encryptedWalletNumbers.mapValues { WalletNumberCipher.decrypt(it.value) }
}

internal class LedgerStore(context: Context, databaseName: String = "spendsense_pro.db") :
    SQLiteOpenHelper(context.applicationContext, databaseName, null, LedgerSchema.Version) {

    private val _autoLogVersion = MutableStateFlow(0L)
    val autoLogVersion: StateFlow<Long> = _autoLogVersion.asStateFlow()

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) = LedgerSchema.create(db)

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) =
        LedgerSchema.migrate(db, oldVersion, newVersion)

    suspend fun load(): Ledger = withContext(Dispatchers.IO) {
        val db = readableDatabase
        db.beginTransactionNonExclusive()
        try {
            val ledger = db.readLedger()
            db.setTransactionSuccessful()
            ledger
        } finally {
            db.endTransaction()
        }
    }

    suspend fun loadOverview(): Ledger = withContext(Dispatchers.IO) {
        readableDatabase.readLedger(includeTransactions = false)
    }

    suspend fun loadReminderPlans(): Ledger = withContext(Dispatchers.IO) {
        readableDatabase.readLedger(includeTransactions = false, includeWalletBalances = false)
    }

    suspend fun loadTransaction(id: Long): Transaction? = withContext(Dispatchers.IO) {
        readableDatabase.loadTransactionById(id)
    }

    suspend fun countWalletTransactions(id: Long): Long = withContext(Dispatchers.IO) {
        readableDatabase.countTransactionsForWallet(id)
    }

    suspend fun snapshot(): LedgerSnapshot = withContext(Dispatchers.IO) {
        val db = readableDatabase
        db.beginTransactionNonExclusive()
        try {
            val numbers = db.rawQuery("SELECT id, encrypted_number FROM wallet WHERE encrypted_number IS NOT NULL", null)
                .use { cursor ->
                    buildMap { while (cursor.moveToNext()) put(cursor.getLong(0), cursor.getBlob(1)) }
                }
            LedgerSnapshot(db.readLedger(), numbers).also { db.setTransactionSuccessful() }
        } finally {
            db.endTransaction()
        }
    }

    suspend fun setCurrency(
        source: String,
        code: String,
        enteredRate: BigDecimal,
        convert: Boolean,
        customSymbol: String? = null,
        customDigits: Int? = null,
        inverseRate: BigDecimal? = null,
    ) = update { db ->
        db.updateCurrency(source, code, enteredRate, convert, customSymbol, customDigits, inverseRate)
    }

    suspend fun restoreBackup(
        backup: Ledger,
        walletNumbers: Map<Long, String> = emptyMap(),
        pendingPreferences: String? = null,
    ) = update { db ->
        if (pendingPreferences != null) {
            db.execSQL("INSERT INTO pending_restore (id, payload) VALUES (1, ?)", arrayOf(pendingPreferences))
        }
        db.replaceWithBackup(backup, walletNumbers)
    }

    suspend fun pendingRestorePreferences(): String? = withContext(Dispatchers.IO) {
        readableDatabase.rawQuery("SELECT payload FROM pending_restore WHERE id = 1", null).use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }

    suspend fun clearPendingRestorePreferences(payload: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete("pending_restore", "id = 1 AND payload = ?", arrayOf(payload))
    }

    suspend fun loadWalletNumber(walletId: Long): String? = withContext(Dispatchers.IO) {
        readableDatabase.loadEncryptedWalletNumber(walletId)
    }

    // Null leaves an existing number alone. An empty string clears it.
    suspend fun saveWallet(wallet: Wallet, number: String? = null, includeTransactions: Boolean = true) = update(includeTransactions) { db ->
        db.upsertWallet(wallet, number)
    }

    suspend fun saveWalletOrder(orderedIds: List<Long>, includeTransactions: Boolean = true) = update(includeTransactions) { db ->
        db.updateWalletOrder(orderedIds)
    }

    suspend fun saveTransaction(transaction: Transaction, includeTransactions: Boolean = true) =
        update(includeTransactions) { db ->
            db.upsertTransaction(transaction)
        }

    suspend fun deleteTransaction(id: Long) = update { db ->
        db.removeTransaction(id)
    }

    /** The undo data is valid for the current UI session only. */
    suspend fun deleteTransactionWithUndo(
        id: Long,
        includeTransactions: Boolean = true,
    ): Pair<Ledger, DeletedTransaction> =
        withContext(Dispatchers.IO) {
            val db = writableDatabase
            db.beginTransaction()
            try {
                val transaction = checkNotNull(db.loadTransactionById(id))
                val occurrences = db.rawQuery(
                    "SELECT subscription_id, billing_epoch_day FROM subscription_auto_log WHERE transaction_id = ?",
                    arrayOf(id.toString()),
                ).use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) add(cursor.getLong(0) to cursor.getLong(1))
                    }
                }
                db.removeTransaction(id)
                val ledger = db.readLedger(includeTransactions = includeTransactions)
                db.setTransactionSuccessful()
                ledger to DeletedTransaction(transaction, occurrences)
            } finally {
                db.endTransaction()
            }
        }

    suspend fun undoTransactionDeletion(deleted: DeletedTransaction, includeTransactions: Boolean = true) = update(includeTransactions) { db ->
        db.insertDeletedTransaction(deleted.transaction)
        for ((subscriptionId, billingDay) in deleted.occurrences) {
            db.execSQL(
                "UPDATE subscription_auto_log SET transaction_id = ? WHERE subscription_id = ? AND billing_epoch_day = ? AND transaction_id IS NULL",
                arrayOf(deleted.transaction.id, subscriptionId, billingDay),
            )
        }
    }

    suspend fun deleteWallet(id: Long, replacementWalletId: Long? = null, includeTransactions: Boolean = true) = update(includeTransactions) { db ->
        db.removeWallet(id, replacementWalletId)
    }

    suspend fun saveCategory(
        existingName: String?,
        type: TransactionType,
        name: String,
        iconKey: String,
        colorArgb: Long? = null,
        includeTransactions: Boolean = true,
    ) = update(includeTransactions) { db ->
        db.upsertCategory(existingName, type, name, iconKey, colorArgb)
    }

    suspend fun deleteCategory(type: TransactionType, name: String, includeTransactions: Boolean = true) = update(includeTransactions) { db ->
        db.removeCategory(type, name)
    }

    suspend fun restoreHiddenCategories(type: TransactionType, includeTransactions: Boolean = true) = update(includeTransactions) { db ->
        db.unhideBuiltInCategories(type)
    }

    suspend fun saveCategoryOrder(type: TransactionType, orderedNames: List<String>, includeTransactions: Boolean = true) = update(includeTransactions) { db ->
        db.replaceCategoryOrder(type, orderedNames)
    }

    suspend fun clearCategoryOrder(type: TransactionType, includeTransactions: Boolean = true) = update(includeTransactions) { db ->
        db.deleteCategoryOrder(type)
    }

    suspend fun saveBudget(budget: Budget, includeTransactions: Boolean = true) = update(includeTransactions) { db ->
        db.upsertBudget(budget)
    }

    suspend fun deleteBudget(id: Long, includeTransactions: Boolean = true) = update(includeTransactions) { db ->
        db.removeBudget(id)
    }

    suspend fun saveSubscription(subscription: Subscription, includeTransactions: Boolean = true) = update(includeTransactions) { db ->
        db.upsertSubscription(subscription)
        db.autoLogDueSubscriptions()
    }

    suspend fun syncDueSubscriptions(
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): Int = withContext(Dispatchers.IO) {
        val db = writableDatabase
        db.beginTransaction()
        val logged = try {
            db.autoLogDueSubscriptions(today, zone).also { db.setTransactionSuccessful() }
        } finally {
            db.endTransaction()
        }
        if (logged > 0) _autoLogVersion.update { it + 1 }
        logged
    }

    suspend fun deleteSubscription(id: Long, includeTransactions: Boolean = true) = update(includeTransactions) { db ->
        db.removeSubscription(id)
    }

    suspend fun deleteAllData(pendingReset: String? = null) = update { db ->
        db.clearAllLedgerData()
        if (pendingReset != null) {
            db.execSQL("INSERT INTO pending_restore (id, payload) VALUES (1, ?)", arrayOf(pendingReset))
        }
    }

    private suspend fun update(
        includeTransactions: Boolean = true,
        mutation: (SQLiteDatabase) -> Unit,
    ): Ledger = withContext(Dispatchers.IO) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            mutation(db)
            val ledger = db.readLedger(includeTransactions = includeTransactions)
            db.setTransactionSuccessful()
            ledger
        } finally {
            db.endTransaction()
        }
    }

    fun hasTransactionOnDate(date: LocalDate, zone: ZoneId): Boolean =
        readableDatabase.hasTransactionOnLocalDate(date, zone)

    companion object {
        @Volatile private var instance: LedgerStore? = null

        fun get(context: Context): LedgerStore = instance ?: synchronized(this) {
            instance ?: LedgerStore(context).also { instance = it }
        }
    }
}
