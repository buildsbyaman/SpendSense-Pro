package com.buildsbyaman.spendsense.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import java.text.DecimalFormatSymbols

internal object IndianMoneyTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText =
        formatIndianMoneyInput(text, DecimalFormatSymbols.getInstance().decimalSeparator)
}

internal fun formatIndianMoneyInput(text: AnnotatedString, decimalSeparator: Char): TransformedText {
    val amount = text.text
    val firstDigit = if (amount.firstOrNull() == '-' || amount.firstOrNull() == '+') 1 else 0
    val decimalIndex = amount.indexOfFirst { it == '.' || it == decimalSeparator }
    val integerEnd = if (decimalIndex == -1) amount.length else decimalIndex

    if (integerEnd < firstDigit ||
        (firstDigit until integerEnd).any { !amount[it].isDigit() } ||
        (integerEnd + 1 until amount.length).any { !amount[it].isDigit() }
    ) {
        return TransformedText(text, OffsetMapping.Identity)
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
    val offsets = object : OffsetMapping {
        override fun originalToTransformed(offset: Int): Int = inputOffsets[offset]
        override fun transformedToOriginal(offset: Int): Int = displayOffsets[offset]
    }
    return TransformedText(AnnotatedString(formatted), offsets)
}
