package com.buildsbyaman.spendsense.ui.components

import androidx.compose.ui.text.AnnotatedString

internal class FormattedMoney(
    val text: AnnotatedString,
    private val inputOffsets: IntArray? = null,
    private val displayOffsets: List<Int>? = null,
) {
    fun originalToTransformed(offset: Int) = inputOffsets?.get(offset) ?: offset
    fun transformedToOriginal(offset: Int) = displayOffsets?.get(offset) ?: offset
}

internal fun formatIndianMoneyInput(text: AnnotatedString, decimalSeparator: Char): FormattedMoney {
    val amount = text.text
    val firstDigit = if (amount.firstOrNull() == '-' || amount.firstOrNull() == '+') 1 else 0
    val decimalIndex = amount.indexOfFirst { it == '.' || it == decimalSeparator }
    val integerEnd = if (decimalIndex == -1) amount.length else decimalIndex

    if (integerEnd < firstDigit ||
        (firstDigit until integerEnd).any { !amount[it].isDigit() } ||
        (integerEnd + 1 until amount.length).any { !amount[it].isDigit() }
    ) {
        return FormattedMoney(text)
    }

    val inputOffsets = IntArray(amount.length + 1)
    val displayOffsets = mutableListOf(0)
    val formatted = buildString {
        for (index in amount.indices) {
            val digitsRemaining = integerEnd - index
            if (index > firstDigit && digitsRemaining >= 3 && (digitsRemaining - 3) % 2 == 0) {
                append(',')
                displayOffsets.add(index)
            }
            inputOffsets[index] = length
            append(if (index == decimalIndex) '.' else amount[index])
            displayOffsets.add(index + 1)
        }
        inputOffsets[amount.length] = length
    }
    return FormattedMoney(AnnotatedString(formatted), inputOffsets, displayOffsets)
}
