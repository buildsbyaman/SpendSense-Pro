package com.buildsbyaman.spendsense.ui.components

import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import java.util.Locale
import kotlin.math.absoluteValue

internal val CategoryIconChoices = listOf(
    HomeGlyph.Utensils to "Dining",
    HomeGlyph.ShoppingBag to "Shopping",
    HomeGlyph.Car to "Travel",
    HomeGlyph.Receipt to "Bills",
    HomeGlyph.Medical to "Health",
    HomeGlyph.Play to "Media",
    HomeGlyph.Home to "Home",
    HomeGlyph.Wallet to "Wallet",
    HomeGlyph.Briefcase to "Work",
    HomeGlyph.Analytics to "Invest",
    HomeGlyph.Gift to "Gifts",
    HomeGlyph.Phone to "Tech",
    HomeGlyph.Card to "Card",
    HomeGlyph.Bank to "Bank",
    HomeGlyph.Subscriptions to "Recurring",
    HomeGlyph.Budget to "Savings",
    HomeGlyph.Appearance to "Lifestyle",
    HomeGlyph.Categories to "General",
)

internal val CategoryColorChoices = listOf(
    0xFFFF6B4AL to "Coral",
    0xFF4F7DF3L to "Cobalt",
    0xFF1BA99EL to "Teal",
    0xFFE09F1FL to "Amber",
    0xFF2FA866L to "Emerald",
    0xFF9B6EF3L to "Orchid",
    0xFFE65A8EL to "Rose",
    0xFF5C6BF2L to "Indigo",
    0xFFD96B27L to "Terracotta",
    0xFF0E9F6EL to "Mint",
    0xFF0284C7L to "Sky",
    0xFF7B7A85L to "Slate",
)

private val DefaultCategoryColors = mapOf(
    "food & drink" to 0xFFFF6B4AL,
    "shopping" to 0xFF4F7DF3L,
    "transport" to 0xFF1BA99EL,
    "bills" to 0xFFE09F1FL,
    "health" to 0xFF2FA866L,
    "entertainment" to 0xFF9B6EF3L,
    "salary" to 0xFF28965AL,
    "freelance" to 0xFF5C6BF2L,
    "investments" to 0xFF15948AL,
    "gifts" to 0xFFE65A8EL,
    "others" to 0xFF7B7A85L,
)

internal fun resolveCategoryColorArgb(name: String, customColorArgb: Long? = null): Long {
    if (customColorArgb != null) return customColorArgb
    val normalized = name.trim().lowercase(Locale.ROOT)
    DefaultCategoryColors[normalized]?.let { return it }
    val palette = CategoryColorChoices.dropLast(1)
    val index = (normalized.hashCode().absoluteValue) % palette.size
    return palette[index].first
}

internal fun transactionCategoryGlyph(category: String, iconKey: String? = null): HomeGlyph {
    if (!iconKey.isNullOrBlank()) {
        runCatching { HomeGlyph.valueOf(iconKey) }.getOrNull()?.let { return it }
    }
    return when (category) {
        "Food & drink" -> HomeGlyph.Utensils
        "Shopping" -> HomeGlyph.ShoppingBag
        "Transport" -> HomeGlyph.Car
        "Bills" -> HomeGlyph.Receipt
        "Health" -> HomeGlyph.Medical
        "Entertainment" -> HomeGlyph.Play
        "Salary" -> HomeGlyph.Wallet
        "Freelance" -> HomeGlyph.Briefcase
        "Investments" -> HomeGlyph.Analytics
        "Gifts" -> HomeGlyph.Gift
        "Transfer" -> HomeGlyph.Transfer
        "Others" -> HomeGlyph.More
        else -> HomeGlyph.Categories
    }
}

internal fun walletGlyph(type: WalletType): HomeGlyph = when (type) {
    WalletType.Bank -> HomeGlyph.Bank
    WalletType.Card -> HomeGlyph.Card
    WalletType.Digital -> HomeGlyph.Phone
    WalletType.Cash -> HomeGlyph.Wallet
}

internal fun walletGlyph(wallet: Wallet): HomeGlyph = walletGlyph(wallet.type)
