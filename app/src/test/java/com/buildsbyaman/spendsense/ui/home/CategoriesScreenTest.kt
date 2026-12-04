package com.buildsbyaman.spendsense.ui.home

import com.buildsbyaman.spendsense.finance.CustomCategory
import com.buildsbyaman.spendsense.finance.HiddenCategory
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.ui.categories.buildCategoryItems
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.resolveCategoryColorArgb
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoriesScreenTest {
    private fun ledger(): Ledger {
        val now = Instant.parse("2026-12-01T10:00:00Z")
        return Ledger(
            currencyCode = "INR",
            currencySymbol = "₹",
            wallets = listOf(Wallet(1, "Bank", WalletType.Bank, 500_000)),
            transactions = listOf(
                Transaction(1, "Rent", 150_000, TransactionType.Expense, "Bills", now, 1),
                Transaction(2, "Groceries", 30_000, TransactionType.Expense, "Food & drink", now, 1),
                Transaction(3, "Coffee", 20_000, TransactionType.Expense, "Food & drink", now, 1),
                Transaction(4, "Dog food", 25_000, TransactionType.Expense, "Pets", now, 1),
                Transaction(5, "Salary", 400_000, TransactionType.Income, "Salary", now, 1),
            ),
            customCategories = listOf(
                CustomCategory(1, "Pets", TransactionType.Expense, HomeGlyph.Gift.name, 0xFFE65A8EL),
            ),
            hiddenCategories = setOf(
                HiddenCategory(TransactionType.Expense, "Entertainment"),
            ),
        )
    }

    @Test
    fun categoryItemsExcludeHiddenDefaultsAndIncludeCustomCategoriesWithColors() {
        val items = buildCategoryItems(
            ledger = ledger(),
            type = TransactionType.Expense,
        )

        assertEquals(
            listOf("Food & drink", "Shopping", "Transport", "Bills", "Health", "Pets", "Others"),
            items.map { it.name },
        )

        val food = items.first { it.name == "Food & drink" }
        assertTrue(food.isBuiltIn)
        assertFalse(food.isCustom)
        assertEquals(2, food.totalTransactionCount)
        assertEquals(resolveCategoryColorArgb("Food & drink"), food.colorArgb)

        val pets = items.first { it.name == "Pets" }
        assertTrue(pets.isCustom)
        assertFalse(pets.isBuiltIn)
        assertEquals(1, pets.totalTransactionCount)
        assertEquals(HomeGlyph.Gift.name, pets.iconKey)
        assertEquals(0xFFE65A8EL, pets.colorArgb)
    }

    @Test
    fun categoryItemsRespectUserPreferredOrderAndDeterministicDefaultColors() {
        val orderedLedger = ledger().copy(
            categoryOrders = mapOf(
                TransactionType.Expense to listOf("Pets", "Transport", "Bills", "Food & drink"),
            ),
        )

        val items = buildCategoryItems(
            ledger = orderedLedger,
            type = TransactionType.Expense,
        )

        assertEquals(
            listOf("Pets", "Transport", "Bills", "Food & drink", "Shopping", "Health", "Others"),
            items.map { it.name },
        )
        assertEquals(
            resolveCategoryColorArgb("Unmapped Category"),
            resolveCategoryColorArgb("Unmapped Category"),
        )
    }
}
