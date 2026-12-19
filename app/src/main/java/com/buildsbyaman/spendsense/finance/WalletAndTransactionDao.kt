package com.buildsbyaman.spendsense.finance

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import java.time.LocalDate
import java.time.ZoneId

internal fun SQLiteDatabase.loadTransactionById(id: Long): Transaction? =
    rawQuery("SELECT $EntryColumns FROM ledger_entry WHERE id = ?", arrayOf(id.toString())).use { cursor ->
        if (cursor.moveToFirst()) cursor.readTransaction() else null
    }

internal fun SQLiteDatabase.countTransactionsForWallet(id: Long): Long =
    rawQuery(
        "SELECT count(*) FROM ledger_entry WHERE wallet_id = ? OR destination_id = ?",
        arrayOf(id.toString(), id.toString()),
    ).use { cursor ->
        check(cursor.moveToFirst())
        cursor.getLong(0)
    }

internal fun SQLiteDatabase.hasTransactionOnLocalDate(date: LocalDate, zone: ZoneId): Boolean {
    val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
    val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    return rawQuery(
        "SELECT 1 FROM ledger_entry WHERE date >= ? AND date < ? LIMIT 1",
        arrayOf(start.toString(), end.toString()),
    ).use { cursor -> cursor.moveToFirst() }
}

internal fun SQLiteDatabase.loadEncryptedWalletNumber(walletId: Long): String? =
    rawQuery(
        "SELECT encrypted_number FROM wallet WHERE id = ?",
        arrayOf(walletId.toString()),
    ).use { cursor ->
        if (cursor.moveToFirst() && !cursor.isNull(0)) WalletNumberCipher.decrypt(cursor.getBlob(0))
        else null
    }

// Null leaves an existing number alone. An empty string clears it.
internal fun SQLiteDatabase.upsertWallet(wallet: Wallet, number: String? = null) {
    val newNumber = number?.takeIf(String::isNotEmpty)
    if (newNumber != null) {
        val maxLength = when (wallet.type) {
            WalletType.Bank -> 34
            WalletType.Card -> 19
            else -> 0
        }
        require(newNumber.length <= maxLength && newNumber.all { it in '0'..'9' })
    }
    val values = ContentValues().apply {
        put("name", wallet.name)
        put("type", wallet.type.name)
        put("opening_balance", wallet.openingBalance)
        val ending = if (number == null) {
            wallet.numberEnding
        } else {
            newNumber?.takeLast(4)?.takeIf { it.length == 4 }
        }
        put("number_ending", ending)
        if (number != null) put("encrypted_number", newNumber?.let(WalletNumberCipher::encrypt))
        put("statement_day", wallet.statementDay)
        put("payment_due_day", wallet.paymentDueDay)
    }
    if (wallet.id == 0L) {
        val nextPosition = rawQuery("SELECT COALESCE(MAX(position), -1) + 1 FROM wallet", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
        values.put("position", nextPosition)
        insertOrThrow("wallet", null, values)
    } else {
        check(update("wallet", values, "id = ?", arrayOf(wallet.id.toString())) == 1)
    }
}

internal fun SQLiteDatabase.updateWalletOrder(orderedIds: List<Long>) {
    val knownIds = rawQuery("SELECT id FROM wallet ORDER BY position ASC, id ASC", null).use { cursor ->
        buildList { while (cursor.moveToNext()) add(cursor.getLong(0)) }
    }
    val knownSet = knownIds.toHashSet()
    val seen = HashSet<Long>(knownIds.size)
    var position = 0
    for (id in orderedIds) {
        if (id in knownSet && seen.add(id)) {
            execSQL("UPDATE wallet SET position = ? WHERE id = ?", arrayOf<Any>(position++, id))
        }
    }
    for (id in knownIds) {
        if (seen.add(id)) {
            execSQL("UPDATE wallet SET position = ? WHERE id = ?", arrayOf<Any>(position++, id))
        }
    }
}

internal fun SQLiteDatabase.removeWallet(id: Long, replacementWalletId: Long? = null) {
    if (replacementWalletId == null) {
        execSQL("UPDATE subscription SET wallet_id = NULL, active = 0 WHERE wallet_id = ?", arrayOf(id))
    } else {
        require(replacementWalletId != id)
        check(rawQuery("SELECT 1 FROM wallet WHERE id = ?", arrayOf(replacementWalletId.toString()))
            .use { it.moveToFirst() })
        execSQL(
            "UPDATE subscription SET wallet_id = ?, auto_log_from_epoch_day = max(auto_log_from_epoch_day, ?) WHERE wallet_id = ?",
            arrayOf(replacementWalletId, java.time.LocalDate.now().toEpochDay(), id),
        )
    }
    delete("ledger_entry", "wallet_id = ? OR destination_id = ?", arrayOf(id.toString(), id.toString()))
    delete("wallet", "id = ?", arrayOf(id.toString()))
}

private fun Transaction.toEntryValues() = ContentValues().apply {
    put("title", this@toEntryValues.title)
    put("amount", this@toEntryValues.amount)
    put("type", this@toEntryValues.type.name)
    put("category", this@toEntryValues.category)
    put("date", this@toEntryValues.date.toEpochMilli())
    put("wallet_id", this@toEntryValues.walletId)
    put("destination_id", this@toEntryValues.destinationId)
}

internal fun SQLiteDatabase.insertDeletedTransaction(transaction: Transaction) {
    val values = transaction.toEntryValues().apply { put("id", transaction.id) }
    insertOrThrow("ledger_entry", null, values)
}

internal fun SQLiteDatabase.upsertTransaction(transaction: Transaction) {
    val values = transaction.toEntryValues()
    if (transaction.id == 0L) {
        insertOrThrow("ledger_entry", null, values)
    } else {
        check(update("ledger_entry", values, "id = ?", arrayOf(transaction.id.toString())) == 1)
    }
}

internal fun SQLiteDatabase.removeTransaction(id: Long) {
    delete("ledger_entry", "id = ?", arrayOf(id.toString()))
}
