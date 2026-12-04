package com.buildsbyaman.spendsense.ui.home

import androidx.compose.ui.text.AnnotatedString
import com.buildsbyaman.spendsense.ui.components.formatIndianMoneyInput
import org.junit.Assert.assertEquals
import org.junit.Test

class IndianMoneyTransformationTest {
    @Test
    fun groupsTheIntegerPartAndPreservesSignsAndFractionDigits() {
        val examples = mapOf(
            "" to "",
            "999" to "999",
            "5000" to "5,000",
            "100000" to "1,00,000",
            "1234567.50" to "12,34,567.50",
            "-123456789.00" to "-12,34,56,789.00",
            "+1234." to "+1,234.",
            ".50" to ".50"
        )
        examples.forEach { (input, expected) ->
            assertEquals(expected, formatIndianMoneyInput(AnnotatedString(input), '.').text.text)
        }
        assertEquals(
            "12,34,567.50",
            formatIndianMoneyInput(AnnotatedString("1234567,50"), ',').text.text
        )
    }

    @Test
    fun mapsBothSidesOfACommaToTheSameCursorPosition() {
        val result = formatIndianMoneyInput(AnnotatedString("1234567.50"), '.')
        val offsets = result.offsetMapping

        assertEquals(3, offsets.originalToTransformed(2))
        assertEquals(2, offsets.transformedToOriginal(2))
        assertEquals(2, offsets.transformedToOriginal(3))
        assertEquals(6, offsets.originalToTransformed(4))
        assertEquals(4, offsets.transformedToOriginal(5))
        assertEquals(4, offsets.transformedToOriginal(6))
        assertEquals(12, offsets.originalToTransformed(10))
        assertEquals(10, offsets.transformedToOriginal(12))
    }
}
