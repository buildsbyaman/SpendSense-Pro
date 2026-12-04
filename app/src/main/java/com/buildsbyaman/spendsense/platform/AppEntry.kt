package com.buildsbyaman.spendsense.platform

import android.content.Intent
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.notifications.EXTRA_OPEN_ADD_TRANSACTION

internal enum class AppEntry(val action: String, val transactionType: TransactionType? = null) {
    Expense("com.buildsbyaman.spendsense.action.ADD_EXPENSE", TransactionType.Expense),
    Income("com.buildsbyaman.spendsense.action.ADD_INCOME", TransactionType.Income),
    Transfer("com.buildsbyaman.spendsense.action.TRANSFER", TransactionType.Transfer),
    Wallets("com.buildsbyaman.spendsense.action.VIEW_WALLETS"),
    Budgets("com.buildsbyaman.spendsense.action.VIEW_BUDGETS"),
    Subscriptions("com.buildsbyaman.spendsense.action.VIEW_SUBSCRIPTIONS");

    companion object {
        fun fromIntent(intent: Intent?): AppEntry? =
            entries.firstOrNull { it.action == intent?.action }
                ?: Expense.takeIf { intent?.getBooleanExtra(EXTRA_OPEN_ADD_TRANSACTION, false) == true }
    }
}
