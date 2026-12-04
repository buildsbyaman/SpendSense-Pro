package com.buildsbyaman.spendsense.finance

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase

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

internal fun SQLiteDatabase.upsertSubscription(subscription: Subscription) {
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
        insertOrThrow("subscription", null, values)
    } else {
        check(update("subscription", values, "id = ?", arrayOf(subscription.id.toString())) == 1)
    }
}

internal fun SQLiteDatabase.removeSubscription(id: Long) {
    delete("subscription", "id = ?", arrayOf(id.toString()))
}
