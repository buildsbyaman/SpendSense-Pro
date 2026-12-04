package com.buildsbyaman.spendsense.finance

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

class MoneyUnit(
    val code: String,
    val customSymbol: String? = null,
    val customDigits: Int? = null
) {
    init {
        require(code.isNotBlank() && code == code.trim() && code.length <= 24 && code.none(Char::isISOControl))
        if (customSymbol != null) {
            require(
                customSymbol.isNotBlank() &&
                    customSymbol == customSymbol.trim() &&
                    customSymbol.length <= 8 &&
                    customSymbol.none(Char::isISOControl)
            )
        }
        if (customDigits != null) {
            require(customDigits in 0..4)
        }
    }

    private val standard = runCatching { Currency.getInstance(code) }.getOrNull()
    val isStandardIso: Boolean = standard != null
    val isoDisplayName: String? = standard?.runCatching { getDisplayName(Locale.getDefault()) }?.getOrNull()
    val isoDefaultDigits: Int = standard?.defaultFractionDigits?.coerceAtLeast(0) ?: 2
    val isoDefaultSymbol: String = standard?.symbol ?: code

    val digits: Int = customDigits ?: isoDefaultDigits
    val symbol: String = customSymbol?.takeIf { it.isNotBlank() } ?: isoDefaultSymbol
    val label: String = if (symbol == code) code else "$code ($symbol)"

    fun format(minor: Long): String {
        val value = BigDecimal.valueOf(minor, digits)
        val useStandardFormatter = standard != null && customSymbol == null && customDigits == null
        if (useStandardFormatter) {
            val formatter = NumberFormat.getCurrencyInstance().apply {
                currency = standard
                minimumFractionDigits = digits
                maximumFractionDigits = digits
            }
            return formatter.format(value)
        }
        val numberFormatter = NumberFormat.getNumberInstance().apply {
            minimumFractionDigits = digits
            maximumFractionDigits = digits
        }
        val formattedAbs = numberFormatter.format(value.abs())
        val prefix = if (minor < 0L) "-" else ""
        val separator = if (symbol.any(Char::isLetter)) " " else ""
        return "$prefix$symbol$separator$formattedAbs"
    }

    fun convert(minor: Long, target: MoneyUnit, rate: BigDecimal?): Long {
        val targetAmount = BigDecimal.valueOf(minor, digits)
            .multiply(rate ?: BigDecimal.ONE).movePointRight(target.digits)
        val result = targetAmount.setScale(0, if (rate == null) RoundingMode.UNNECESSARY else RoundingMode.HALF_UP)
        require(result.abs() <= BigDecimal.valueOf(Ledger.MaxAmount)) { "A converted amount exceeds the supported range." }
        return result.longValueExact()
    }
}
