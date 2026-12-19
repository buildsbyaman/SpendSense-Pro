package com.buildsbyaman.spendsense.finance

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import java.time.LocalDate
import java.time.ZoneId

internal fun SQLiteDatabase.upsertBudget(budget: Budget) {
    val trimmedCategory = budget.category.trim()
    require(trimmedCategory.isNotEmpty()) { "Choose an expense category." }
    require(budget.amount > 0L) { "Enter a budget limit greater than zero." }
    require(budget.endDate?.isBefore(budget.startDate) != true) {
        "End date cannot be earlier than start date."
    }
    val previous = readLedger(includeTransactions = false, includeWalletBalances = false)
    val validCategories = previous.categoryOptions(TransactionType.Expense)
    val canonicalCategory = validCategories.firstOrNull { it.equals(trimmedCategory, ignoreCase = true) }
        ?: trimmedCategory.takeIf {
            budget.id > 0L && previous.budgets.any { existing ->
                existing.id == budget.id && existing.category.equals(it, ignoreCase = true)
            }
        }
        ?: throw IllegalArgumentException("Choose an active expense category.")
    val duplicate = previous.budgets.any {
        it.category.equals(canonicalCategory, ignoreCase = true) && it.id != budget.id
    }
    require(!duplicate) { "A budget for $canonicalCategory already exists." }

    val values = ContentValues().apply {
        put("category", canonicalCategory)
        put("amount", budget.amount)
        put("start_epoch_day", budget.startDate.toEpochDay())
        put("end_epoch_day", budget.endDate?.toEpochDay())
        put("repeats_monthly", if (budget.repeatsMonthly) 1 else 0)
    }
    if (budget.id == 0L) {
        insertOrThrow("budget", null, values)
    } else {
        check(update("budget", values, "id = ?", arrayOf(budget.id.toString())) == 1)
    }
}

internal fun SQLiteDatabase.removeBudget(id: Long) {
    delete("budget", "id = ?", arrayOf(id.toString()))
}

internal fun SQLiteDatabase.upsertSubscription(
    subscription: Subscription,
    today: LocalDate = LocalDate.now(),
) {
    val trimmedName = subscription.name.trim()
    require(trimmedName.isNotEmpty() && trimmedName.length <= 60) {
        "Enter a subscription name up to 60 characters."
    }
    val trimmedCategory = subscription.category.trim()
    require(trimmedCategory.isNotEmpty()) { "Choose an expense category." }
    require(subscription.amount > 0L) { "Enter an amount greater than zero." }
    require(subscription.endDate?.isBefore(subscription.startDate) != true) {
        "End date cannot be earlier than start date."
    }
    val previous = readLedger(includeTransactions = false, includeWalletBalances = false)
    val validCategories = previous.categoryOptions(TransactionType.Expense)
    val canonicalCategory = validCategories.firstOrNull { it.equals(trimmedCategory, ignoreCase = true) }
        ?: trimmedCategory.takeIf {
            subscription.id > 0L && previous.subscriptions.any { existing ->
                existing.id == subscription.id && existing.category.equals(it, ignoreCase = true)
            }
        }
        ?: throw IllegalArgumentException("Choose an active expense category.")
    val resolvedWalletId = subscription.walletId?.takeIf { id ->
        previous.wallets.any { it.id == id }
    } ?: throw IllegalArgumentException("Choose a payment wallet.")

    val values = ContentValues().apply {
        put("name", trimmedName)
        put("amount", subscription.amount)
        put("category", canonicalCategory)
        put("cycle", subscription.cycle.name)
        put("start_epoch_day", subscription.startDate.toEpochDay())
        put("end_epoch_day", subscription.endDate?.toEpochDay())
        put("wallet_id", resolvedWalletId)
        put("active", if (subscription.active) 1 else 0)
    }
    if (subscription.id == 0L) {
        values.put("auto_log_from_epoch_day", maxOf(subscription.startDate, today).toEpochDay())
        insertOrThrow("subscription", null, values)
    } else {
        val existing = previous.subscriptions.single { it.id == subscription.id }
        // Keep settled occurrences intact. Never apply new billing terms to earlier missed dates.
        if ((!existing.active && subscription.active) ||
            existing.startDate != subscription.startDate ||
            existing.endDate != subscription.endDate ||
            existing.cycle != subscription.cycle ||
            existing.walletId != resolvedWalletId ||
            existing.amount != subscription.amount ||
            existing.name != trimmedName ||
            existing.category != canonicalCategory
        ) {
            values.put("auto_log_from_epoch_day", maxOf(subscription.startDate, today).toEpochDay())
        }
        check(update("subscription", values, "id = ?", arrayOf(subscription.id.toString())) == 1)
    }
}

internal fun SQLiteDatabase.autoLogDueSubscriptions(
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault(),
): Int {
    val activeSubscriptions = rawQuery(
        """
        SELECT id, name, amount, category, cycle, start_epoch_day, end_epoch_day, wallet_id, auto_log_from_epoch_day
        FROM subscription
        WHERE active = 1 AND wallet_id IS NOT NULL
        ORDER BY id ASC
        """.trimIndent(),
        null,
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                val subscription = Subscription(
                    id = cursor.getLong(0),
                    name = cursor.getString(1),
                    amount = cursor.getLong(2),
                    category = cursor.getString(3),
                    cycle = SubscriptionCycle.valueOf(cursor.getString(4)),
                    startDate = LocalDate.ofEpochDay(cursor.getLong(5)),
                    endDate = if (cursor.isNull(6)) null else LocalDate.ofEpochDay(cursor.getLong(6)),
                    walletId = cursor.getLong(7),
                    active = true,
                )
                add(subscription to cursor.getLong(8))
            }
        }
    }
    if (activeSubscriptions.isEmpty()) return 0

    val loggedPairs = rawQuery(
        """
        SELECT log.subscription_id, log.billing_epoch_day
        FROM subscription_auto_log AS log
        JOIN subscription AS sub ON sub.id = log.subscription_id
        WHERE sub.active = 1 AND sub.wallet_id IS NOT NULL
          AND log.billing_epoch_day BETWEEN sub.auto_log_from_epoch_day AND ?
        """.trimIndent(),
        arrayOf(today.toEpochDay().toString()),
    ).use { cursor ->
        buildSet {
            while (cursor.moveToNext()) {
                add(cursor.getLong(0) to cursor.getLong(1))
            }
        }
    }

    var loggedCount = 0
    for ((subscription, autoLogFromEpochDay) in activeSubscriptions) {
        val walletId = subscription.walletId ?: continue
        val fromDate = maxOf(subscription.startDate, LocalDate.ofEpochDay(autoLogFromEpochDay))
        if (fromDate.isAfter(today)) continue

        val dueDates = subscription.billingDatesInRange(fromDate, today)
        for (billingDate in dueDates) {
            val epochDay = billingDate.toEpochDay()
            if ((subscription.id to epochDay) in loggedPairs) continue

            val dayStart = billingDate.atStartOfDay(zone).toInstant().toEpochMilli()
            val dayEnd = billingDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val existingTransactionId = rawQuery(
                """
                SELECT id FROM ledger_entry
                WHERE type = 'Expense'
                  AND wallet_id = ?
                  AND amount = ?
                  AND lower(trim(title)) = lower(?)
                  AND date >= ? AND date < ?
                  AND NOT EXISTS (
                      SELECT 1 FROM subscription_auto_log AS assigned
                      WHERE assigned.transaction_id = ledger_entry.id
                  )
                ORDER BY id
                LIMIT 1
                """.trimIndent(),
                arrayOf(
                    walletId.toString(),
                    subscription.amount.toString(),
                    subscription.name,
                    dayStart.toString(),
                    dayEnd.toString(),
                ),
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else null }

            val transactionId = existingTransactionId ?: insertOrThrow(
                "ledger_entry",
                null,
                ContentValues().apply {
                    put("title", subscription.name)
                    put("amount", subscription.amount)
                    put("type", TransactionType.Expense.name)
                    put("category", subscription.category)
                    put("date", dayStart)
                    put("wallet_id", walletId)
                    putNull("destination_id")
                },
            ).also {
                loggedCount++
            }

            insertWithOnConflict(
                "subscription_auto_log",
                null,
                ContentValues().apply {
                    put("subscription_id", subscription.id)
                    put("billing_epoch_day", epochDay)
                    put("transaction_id", transactionId)
                },
                SQLiteDatabase.CONFLICT_IGNORE,
            )
        }
    }
    return loggedCount
}

internal fun SQLiteDatabase.removeSubscription(id: Long) {
    delete("subscription", "id = ?", arrayOf(id.toString()))
}
