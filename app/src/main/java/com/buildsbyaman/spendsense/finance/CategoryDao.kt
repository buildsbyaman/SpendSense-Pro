package com.buildsbyaman.spendsense.finance

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase

internal fun SQLiteDatabase.upsertCategory(
    existingName: String?,
    type: TransactionType,
    name: String,
    iconKey: String,
    colorArgb: Long? = null,
) {
    require(type == TransactionType.Expense || type == TransactionType.Income) {
        "Only expense and income categories can be customized."
    }
    val trimmed = name.trim()
    require(trimmed.isNotEmpty() && trimmed.length <= 40) {
        "Enter a category name up to 40 characters."
    }
    val resolvedIcon = iconKey.trim().ifEmpty { "Categories" }
    val previous = readLedger(includeTransactions = false, includeWalletBalances = false)
    val duplicate = previous.categoryOptions(type).any { active ->
        active.equals(trimmed, ignoreCase = true) &&
            (existingName == null || !active.equals(existingName, ignoreCase = true))
    }
    require(!duplicate) { "A category named $trimmed already exists." }
    if (existingName == null || !existingName.equals(Ledger.FallbackCategory, ignoreCase = true)) {
        require(!trimmed.equals(Ledger.FallbackCategory, ignoreCase = true)) {
            "${Ledger.FallbackCategory} is reserved as the fallback category."
        }
    }

    val existingCustom = existingName?.let { target ->
        previous.customCategories.firstOrNull {
            it.type == type && it.name.equals(target, ignoreCase = true)
        }
    }
    val existingBuiltIn = existingName?.let { target ->
        Ledger.builtInCategories(type).firstOrNull { it.equals(target, ignoreCase = true) }
    }

    when {
        existingCustom != null -> {
            val values = ContentValues().apply {
                put("name", trimmed)
                put("icon_key", resolvedIcon)
                if (colorArgb != null) put("color_argb", colorArgb) else putNull("color_argb")
            }
            check(update("custom_category", values, "id = ?", arrayOf(existingCustom.id.toString())) == 1)
            if (existingCustom.name != trimmed) {
                execSQL(
                    "UPDATE ledger_entry SET category = ? WHERE type = ? AND category = ?",
                    arrayOf(trimmed, type.name, existingCustom.name),
                )
                execSQL(
                    "UPDATE category_order SET category_name = ? WHERE type = ? AND category_name = ?",
                    arrayOf(trimmed, type.name, existingCustom.name),
                )
                if (type == TransactionType.Expense) {
                    execSQL(
                        "UPDATE budget SET category = ? WHERE LOWER(category) = LOWER(?)",
                        arrayOf(trimmed, existingCustom.name),
                    )
                    execSQL(
                        "UPDATE subscription SET category = ? WHERE LOWER(category) = LOWER(?)",
                        arrayOf(trimmed, existingCustom.name),
                    )
                }
            }
        }
        existingBuiltIn != null -> {
            if (existingBuiltIn != Ledger.FallbackCategory) {
                insertWithOnConflict(
                    "hidden_category",
                    null,
                    ContentValues().apply {
                        put("type", type.name)
                        put("name", existingBuiltIn)
                    },
                    SQLiteDatabase.CONFLICT_IGNORE,
                )
            }
            val finalName = if (existingBuiltIn == Ledger.FallbackCategory) Ledger.FallbackCategory else trimmed
            insertOrThrow(
                "custom_category",
                null,
                ContentValues().apply {
                    put("name", finalName)
                    put("type", type.name)
                    put("icon_key", resolvedIcon)
                    if (colorArgb != null) put("color_argb", colorArgb) else putNull("color_argb")
                },
            )
            if (existingBuiltIn != finalName) {
                execSQL(
                    "UPDATE ledger_entry SET category = ? WHERE type = ? AND category = ?",
                    arrayOf(finalName, type.name, existingBuiltIn),
                )
                execSQL(
                    "UPDATE category_order SET category_name = ? WHERE type = ? AND category_name = ?",
                    arrayOf(finalName, type.name, existingBuiltIn),
                )
                if (type == TransactionType.Expense) {
                    execSQL(
                        "UPDATE budget SET category = ? WHERE LOWER(category) = LOWER(?)",
                        arrayOf(finalName, existingBuiltIn),
                    )
                    execSQL(
                        "UPDATE subscription SET category = ? WHERE LOWER(category) = LOWER(?)",
                        arrayOf(finalName, existingBuiltIn),
                    )
                }
            }
        }
        else -> {
            insertOrThrow(
                "custom_category",
                null,
                ContentValues().apply {
                    put("name", trimmed)
                    put("type", type.name)
                    put("icon_key", resolvedIcon)
                    if (colorArgb != null) put("color_argb", colorArgb) else putNull("color_argb")
                },
            )
        }
    }
}

internal fun SQLiteDatabase.removeCategory(type: TransactionType, name: String) {
    require(type == TransactionType.Expense || type == TransactionType.Income)
    require(!name.equals(Ledger.FallbackCategory, ignoreCase = true)) {
        "The fallback category cannot be removed."
    }
    val previous = readLedger(includeTransactions = false, includeWalletBalances = false)
    execSQL(
        "UPDATE ledger_entry SET category = ? WHERE type = ? AND category = ?",
        arrayOf(Ledger.FallbackCategory, type.name, name),
    )
    if (type == TransactionType.Expense) {
        val targetBudget = previous.budgets.firstOrNull { it.category.equals(name, ignoreCase = true) }
        if (targetBudget != null) {
            val othersBudget = previous.budgets.firstOrNull {
                it.category.equals(Ledger.FallbackCategory, ignoreCase = true)
            }
            if (othersBudget == null) {
                execSQL(
                    "UPDATE budget SET category = ? WHERE id = ?",
                    arrayOf<Any>(Ledger.FallbackCategory, targetBudget.id),
                )
            } else {
                require(othersBudget.amount <= Ledger.MaxAmount - targetBudget.amount) {
                    "The combined budget would exceed the supported limit. Adjust the budgets before deleting this category."
                }
                val combinedAmount = othersBudget.amount + targetBudget.amount
                execSQL(
                    "UPDATE budget SET amount = ? WHERE id = ?",
                    arrayOf<Any>(combinedAmount, othersBudget.id),
                )
                delete("budget", "id = ?", arrayOf(targetBudget.id.toString()))
            }
        }
        execSQL(
            "UPDATE subscription SET category = ? WHERE LOWER(category) = LOWER(?)",
            arrayOf(Ledger.FallbackCategory, name),
        )
    }
    delete(
        "custom_category",
        "type = ? AND LOWER(name) = LOWER(?)",
        arrayOf(type.name, name),
    )
    delete(
        "category_order",
        "type = ? AND LOWER(category_name) = LOWER(?)",
        arrayOf(type.name, name),
    )
    val builtIn = Ledger.builtInCategories(type).firstOrNull { it.equals(name, ignoreCase = true) }
    if (builtIn != null && builtIn != Ledger.FallbackCategory) {
        insertWithOnConflict(
            "hidden_category",
            null,
            ContentValues().apply {
                put("type", type.name)
                put("name", builtIn)
            },
            SQLiteDatabase.CONFLICT_IGNORE,
        )
    }
}

internal fun SQLiteDatabase.unhideBuiltInCategories(type: TransactionType) {
    require(type == TransactionType.Expense || type == TransactionType.Income)
    val previous = readLedger(includeTransactions = false, includeWalletBalances = false)
    previous.hiddenBuiltInCategories(type).forEach { hiddenName ->
        val collidesWithCustom = previous.customCategories.any {
            it.type == type && it.name.equals(hiddenName, ignoreCase = true)
        }
        if (!collidesWithCustom) {
            delete(
                "hidden_category",
                "type = ? AND name = ?",
                arrayOf(type.name, hiddenName),
            )
        }
    }
}

internal fun SQLiteDatabase.replaceCategoryOrder(type: TransactionType, orderedNames: List<String>) {
    require(type == TransactionType.Expense || type == TransactionType.Income)
    delete("category_order", "type = ?", arrayOf(type.name))
    orderedNames.forEachIndexed { index, categoryName ->
        val trimmed = categoryName.trim()
        if (trimmed.isNotEmpty()) {
            insertWithOnConflict(
                "category_order",
                null,
                ContentValues().apply {
                    put("type", type.name)
                    put("category_name", trimmed)
                    put("position", index)
                },
                SQLiteDatabase.CONFLICT_REPLACE,
            )
        }
    }
}

internal fun SQLiteDatabase.deleteCategoryOrder(type: TransactionType) {
    require(type == TransactionType.Expense || type == TransactionType.Income)
    delete("category_order", "type = ?", arrayOf(type.name))
}
