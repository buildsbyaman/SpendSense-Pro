package com.buildsbyaman.spendsense.finance

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal enum class EntryOrder(val sql: String, val reverseSql: String) {
    Newest("date DESC, id DESC", "date ASC, id ASC"),
    Oldest("date ASC, id ASC", "date DESC, id DESC"),
    Highest("amount DESC, date DESC, id DESC", "amount ASC, date ASC, id ASC"),
    Lowest("amount ASC, date DESC, id DESC", "amount DESC, date ASC, id ASC"),
}

internal data class EntryQuery(
    val fromMillis: Long? = null,
    val untilMillis: Long? = null,
    val types: Set<TransactionType> = emptySet(),
    val categories: Set<String> = emptySet(),
    val walletIds: Set<Long> = emptySet(),
    val includeDestination: Boolean = true,
    val minimumAmount: Long? = null,
    val maximumAmount: Long? = null,
    val order: EntryOrder = EntryOrder.Newest,
    val text: String = "",
    val walletTextMatches: Set<Long> = emptySet(),
    val matchTypeName: Boolean = false,
    val searchLocale: Locale = Locale.getDefault(),
)

internal data class EntryPage(val entries: List<Transaction>, val next: Transaction?)

internal data class EntryGroup(
    val type: TransactionType,
    val category: String,
    val count: Long,
    val amount: Long,
)

internal suspend fun LedgerStore.entryPage(
    query: EntryQuery,
    after: Transaction?,
    limit: Int,
    backwards: Boolean = false,
): EntryPage = withContext(Dispatchers.IO) {
    require(limit in 1..1024)
    val entries = ArrayList<Transaction>(limit + 1)
    val candidateLimit = if (query.text.isEmpty()) limit + 1 else maxOf(256, limit + 1)
    var anchor = after
    while (entries.size <= limit) {
        var scanned = 0
        readableDatabase.entryCursor(
            EntryColumns, query, anchor, limit = candidateLimit, ordered = true, backwards = backwards,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                ensureActive()
                val entry = cursor.readTransaction()
                anchor = entry
                scanned++
                if (query.matchesText(entry)) entries.add(entry)
                if (entries.size > limit) break
            }
        }
        // Bound each candidate query even when a text filter matches only a few rows.
        if (scanned < candidateLimit) break
    }

    val hasMore = entries.size > limit
    if (hasMore) entries.removeAt(entries.lastIndex)
    val next = entries.lastOrNull().takeIf { hasMore }
    EntryPage(if (backwards) entries.asReversed() else entries, next)
}

internal suspend fun LedgerStore.entryGroups(query: EntryQuery): List<EntryGroup> = withContext(Dispatchers.IO) {
    val db = readableDatabase
    if (query.text.isEmpty()) {
        db.entryCursor("type, category, count(*), sum(amount)", query, grouped = true).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    ensureActive()
                    add(EntryGroup(TransactionType.valueOf(cursor.getString(0)), cursor.getString(1), cursor.getLong(2), cursor.getLong(3)))
                }
            }
        }
    } else {
        val groups = mutableMapOf<Pair<TransactionType, String>, EntryGroup>()
        db.entryCursor(EntryColumns, query).use { cursor ->
            while (cursor.moveToNext()) {
                ensureActive()
                val entry = cursor.readTransaction()
                if (!query.matchesText(entry)) continue
                val key = entry.type to entry.category
                val previous = groups[key]
                groups[key] = EntryGroup(entry.type, entry.category, (previous?.count ?: 0) + 1, Math.addExact(previous?.amount ?: 0, entry.amount))
            }
        }
        groups.values.toList()
    }
}

internal suspend fun LedgerStore.entryCount(query: EntryQuery): Long = withContext(Dispatchers.IO) {
    if (query.text.isNotEmpty()) {
        return@withContext readableDatabase.entryCursor(EntryColumns, query).use { cursor ->
            var count = 0L
            while (cursor.moveToNext()) {
                ensureActive()
                if (query.matchesText(cursor.readTransaction())) count++
            }
            count
        }
    }
    readableDatabase.entryCursor("count(*)", query).use { cursor ->
        check(cursor.moveToFirst())
        cursor.getLong(0)
    }
}

internal suspend fun LedgerStore.entryCategories(includeBlank: Boolean = false): List<String> = withContext(Dispatchers.IO) {
    val where = if (includeBlank) "" else " WHERE category != ''"
    readableDatabase.rawQuery("SELECT DISTINCT category FROM ledger_entry$where ORDER BY category", null)
        .use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.getString(0)) } }
}

internal suspend fun LedgerStore.latestEntryDate(query: EntryQuery): Instant? = withContext(Dispatchers.IO) {
    readableDatabase.entryCursor("date", query, limit = 1).use { cursor ->
        if (cursor.moveToFirst()) Instant.ofEpochMilli(cursor.getLong(0)) else null
    }
}

internal fun LedgerStore.sumEntryPeriod(query: EntryQuery): Pair<Long, Long> =
    readableDatabase.entryCursor(
        "coalesce(sum(CASE WHEN type = 'Income' THEN amount END), 0), " +
            "coalesce(sum(CASE WHEN type = 'Expense' THEN amount END), 0)",
        query,
    ).use { cursor ->
        check(cursor.moveToFirst())
        cursor.getLong(0) to cursor.getLong(1)
    }

internal fun <T> LedgerStore.withEntryRows(query: EntryQuery, work: (Sequence<Transaction>) -> T): T =
    readableDatabase.entryCursor(EntryColumns, query, ordered = true).use { cursor ->
        val rows = generateSequence { if (cursor.moveToNext()) cursor.readTransaction() else null }
            .filter(query::matchesText)
        work(rows)
    }

private fun EntryQuery.matchesText(entry: Transaction): Boolean = text.isEmpty() ||
    (matchTypeName && entry.type.name.lowercase(searchLocale).contains(text)) ||
    entry.walletId in walletTextMatches || entry.destinationId in walletTextMatches ||
    entry.title.lowercase(searchLocale).contains(text) || entry.category.lowercase(searchLocale).contains(text)

private fun SQLiteDatabase.entryCursor(
    columns: String,
    query: EntryQuery,
    after: Transaction? = null,
    limit: Int? = null,
    grouped: Boolean = false,
    ordered: Boolean = false,
    backwards: Boolean = false,
): Cursor {
    val conditions = mutableListOf<String>()
    val args = mutableListOf<String>()
    fun add(condition: String, vararg values: Any) {
        conditions += condition
        values.forEach { args += it.toString() }
    }
    fun slots(values: Collection<*>) = values.joinToString(",") { "?" }

    query.fromMillis?.let { add("date >= ?", it) }
    query.untilMillis?.let { add("date < ?", it) }
    query.minimumAmount?.let { add("amount >= ?", it) }
    query.maximumAmount?.let { add("amount <= ?", it) }
    if (query.types.isNotEmpty()) add("type IN (${slots(query.types)})", *query.types.map { it.name }.toTypedArray())
    if (query.categories.isNotEmpty()) add("category IN (${slots(query.categories)})", *query.categories.toTypedArray())
    if (query.walletIds.isNotEmpty()) {
        val values = query.walletIds.map(Long::toString).toTypedArray()
        val placeholders = slots(query.walletIds)
        if (query.includeDestination) add("(wallet_id IN ($placeholders) OR destination_id IN ($placeholders))", *values, *values)
        else add("wallet_id IN ($placeholders)", *values)
    }
    if (after != null) {
        val date = after.date.toEpochMilli()
        val descending = if (backwards) ">" else "<"
        val ascending = if (backwards) "<" else ">"
        when (query.order) {
            EntryOrder.Newest -> add("(date, id) $descending (?, ?)", date, after.id)
            EntryOrder.Oldest -> add("(date, id) $ascending (?, ?)", date, after.id)
            EntryOrder.Highest -> add("(amount, date, id) $descending (?, ?, ?)", after.amount, date, after.id)
            EntryOrder.Lowest -> add(
                "(amount $ascending ? OR (amount = ? AND (date, id) $descending (?, ?)))",
                after.amount, after.amount, date, after.id,
            )
        }
    }

    val sql = buildString {
        append("SELECT $columns FROM ledger_entry")
        if (conditions.isNotEmpty()) append(conditions.joinToString(" AND ", prefix = " WHERE "))
        if (grouped) append(" GROUP BY type, category")
        if (ordered || limit != null || after != null) {
            append(" ORDER BY ${if (backwards) query.order.reverseSql else query.order.sql}")
        }
        if (limit != null) append(" LIMIT $limit")
    }
    return rawQuery(sql, args.toTypedArray())
}
