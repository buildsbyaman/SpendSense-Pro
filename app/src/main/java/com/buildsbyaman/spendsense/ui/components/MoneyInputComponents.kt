package com.buildsbyaman.spendsense.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.insert
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardNegative
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import kotlinx.coroutines.awaitCancellation

internal fun isValidLedgerAmount(
    ledger: Ledger,
    text: CharSequence,
    fractionDigits: Int,
): Boolean {
    if (text.any { it !in '0'..'9' && it != '.' }) return false
    val decimal = text.indexOf('.')
    if (decimal >= 0 && (fractionDigits == 0 || text.length - decimal - 1 > fractionDigits)) return false
    return text.isEmpty() || text.contentEquals(".") || ledger.parseAmount(text.toString()) != null
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TransactionAmountInput(
    amount: TextFieldState,
    symbol: String,
    currencyCode: String,
    decimalSeparator: Char,
    fractionDigits: Int,
    zero: Boolean,
    enabled: Boolean,
    focusRequester: FocusRequester,
    isValidAmount: (CharSequence) -> Boolean,
    label: String = "Amount",
    negative: Boolean = false,
    onFocusChanged: (androidx.compose.ui.focus.FocusState) -> Unit = {},
    leading: (@Composable () -> Unit)? = null,
) {
    val raw = amount.text.toString()
    val grouped = formatIndianMoneyInput(AnnotatedString(raw), '.').text.text
    val visibleNumber = when {
        grouped.isEmpty() -> "0"
        grouped.startsWith('.') -> "0$grouped"
        else -> grouped
    }
    val signLength = if (negative) 1 else 0
    val totalLength = visibleNumber.length + symbol.length + signLength
    val size = when {
        totalLength > 18 -> 22
        totalLength > 14 -> 26
        totalLength > 11 -> 32
        totalLength > 8 -> 38
        else -> 44
    }
    val activeInk = if (negative && !zero) DashboardNegative else DashboardInk
    val numberStyle = dashboardType(
        size = size,
        medium = true,
        color = if (zero) DashboardInk.copy(alpha = 0.46f) else activeInk,
    ).copy(textAlign = TextAlign.Center)
    val symbolStyle = dashboardType(size, color = activeInk).copy(fontWeight = FontWeight.Bold)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val fieldWidth = with(density) {
        textMeasurer.measure(visibleNumber, style = numberStyle, softWrap = false, maxLines = 1).size.width.toDp()
    } + 4.dp
    val symbolWidth = with(density) {
        textMeasurer.measure(symbol, style = symbolStyle, softWrap = false, maxLines = 1).size.width.toDp()
    }

    Column(
        Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = dashboardType(12, true, DashboardMuted))
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val gap = 6.dp
            val sideWidth = symbolWidth.coerceAtMost(maxWidth / 3)
            val minusWidth = with(density) { (size * 0.42f).sp.toDp() }
            val minusSpacing = 3.dp
            val prefixWidth = sideWidth + if (negative) minusWidth + minusSpacing else 0.dp
            val availableNumberWidth = if (leading == null) {
                maxWidth - (sideWidth + gap) * 2
            } else {
                // Reserve equal space on both sides so the toggle cannot shift the balance.
                maxWidth - 104.dp - prefixWidth - gap
            }.coerceAtLeast(0.dp)
            Row(
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (negative) {
                        Canvas(Modifier.size(minusWidth, 6.dp)) {
                            drawLine(
                                activeInk,
                                start = Offset(0f, center.y),
                                end = Offset(this.size.width, center.y),
                                strokeWidth = 4.dp.toPx(),
                            )
                        }
                        Spacer(Modifier.width(minusSpacing))
                    }
                    Text(
                        symbol,
                        modifier = Modifier.width(sideWidth),
                        style = symbolStyle,
                        maxLines = 1,
                    )
                }
                InterceptPlatformTextInput(interceptor = { _, _ -> awaitCancellation() }) {
                    BasicTextField(
                        state = amount,
                        modifier = Modifier
                            .width(fieldWidth.coerceAtMost(availableNumberWidth))
                            .focusRequester(focusRequester)
                            .onFocusChanged(onFocusChanged)
                            .semantics { contentDescription = "Amount in $currencyCode" },
                        enabled = enabled,
                        textStyle = numberStyle,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        cursorBrush = SolidColor(activeInk),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            showKeyboardOnFocus = false,
                        ),
                        inputTransformation = InputTransformation {
                            val entered = asCharSequence().toString()
                            val localized = entered.replace(decimalSeparator, '.')
                            val dropsZero = originalText.contentEquals("0") &&
                                localized.startsWith('0') && localized.getOrNull(1)?.isDigit() == true
                            val normalized = if (dropsZero) localized.drop(1) else localized
                            if (!isValidAmount(normalized)) {
                                revertAllChanges()
                            } else if (shouldCollapseAmountZero(originalText, normalized, fractionDigits)) {
                                if (entered != "0") replace(0, length, "0")
                                if (!originalText.contentEquals(entered) || entered != "0") selection = TextRange(1)
                            } else if (normalized != entered) {
                                val cursor = selection
                                replace(0, length, normalized)
                                selection = if (dropsZero) {
                                    TextRange((cursor.start - 1).coerceAtLeast(0), (cursor.end - 1).coerceAtLeast(0))
                                } else {
                                    cursor
                                }
                            }
                        },
                        outputTransformation = OutputTransformation {
                            val text = asCharSequence().toString()
                            val formatted = formatIndianMoneyInput(AnnotatedString(text), '.').text.text
                            formatted.forEachIndexed { index, character ->
                                if (character == ',') insert(index, ",")
                            }
                            if (text.isEmpty() || text.startsWith('.')) insert(0, "0")
                        },
                    )
                }
                if (leading == null) Spacer(Modifier.width(sideWidth))
            }
            if (leading != null) Box(Modifier.align(Alignment.CenterStart)) { leading() }
        }
    }
}

internal fun shouldCollapseAmountZero(
    previous: CharSequence,
    candidate: CharSequence,
    fractionDigits: Int,
): Boolean {
    if (candidate.any { it != '0' && it != '.' }) return false

    val decimalIndex = candidate.indexOf('.')
    // Keep an unfinished decimal so a user can type values such as 0.05.
    return decimalIndex == -1 ||
        candidate.length - decimalIndex - 1 >= fractionDigits ||
        previous.any { it in '1'..'9' }
}

internal fun applyTransactionAmountKey(
    amount: TextFieldState,
    key: String,
    fractionDigits: Int,
    isValid: (CharSequence) -> Boolean,
) {
    val text = amount.text.toString()
    val selection = if (text == "0" && amount.selection.collapsed) TextRange(1) else amount.selection
    val deleting = key == "Backspace"
    val replacesZero = text == "0" && key != "." && !deleting
    val start = when {
        replacesZero -> 0
        deleting && selection.collapsed -> (selection.min - 1).coerceAtLeast(0)
        else -> selection.min
    }
    val end = if (replacesZero) text.length else selection.max
    val replacesAll = start == 0 && end == text.length
    val replacement = when {
        deleting -> ""
        key == "." && replacesAll -> "0."
        else -> key
    }

    val candidate = text.replaceRange(start, end, replacement)
    if (!isValid(candidate)) return

    amount.edit {
        if (shouldCollapseAmountZero(text, candidate, fractionDigits)) {
            replace(0, length, "0")
            this.selection = TextRange(1)
        } else {
            replace(start, end, replacement)
            this.selection = TextRange(start + replacement.length)
        }
    }
}

private val TransactionKeys = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
    listOf(".", "0", "Backspace"),
)

@Composable
internal fun TransactionKeypad(
    decimalEnabled: Boolean,
    deleteEnabled: Boolean,
    enabled: Boolean,
    onKey: (String) -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 250.dp,
) {
    val view = LocalView.current
    Column(
        modifier.widthIn(max = maxWidth).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TransactionKeys.forEach { keys ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                keys.forEach { key ->
                    val keyEnabled = enabled && when (key) {
                        "." -> decimalEnabled
                        "Backspace" -> deleteEnabled
                        else -> true
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(DashboardInk.copy(alpha = if (key == "Backspace" && keyEnabled) 0.09f else 0.045f))
                            .clickable(enabled = keyEnabled, role = Role.Button) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onKey(key)
                            }
                            .then(
                                when (key) {
                                    "." -> Modifier.semantics { contentDescription = "Decimal point" }
                                    "Backspace" -> Modifier.semantics { contentDescription = "Delete digit" }
                                    else -> Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        val ink = if (keyEnabled) DashboardInk else DashboardMuted
                        if (key == "Backspace") {
                            HomeIcon(HomeGlyph.Backspace, ink, Modifier.size(24.dp))
                        } else {
                            Text(key, style = dashboardType(30, medium = true, color = ink))
                        }
                    }
                }
            }
        }
    }
}
