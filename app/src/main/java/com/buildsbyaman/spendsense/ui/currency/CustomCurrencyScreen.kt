package com.buildsbyaman.spendsense.ui.currency

import com.buildsbyaman.spendsense.ui.components.AppBackHandler as BackHandler
import com.buildsbyaman.spendsense.ui.components.rememberDraftDismiss
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.finance.MoneyUnit
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.LedgerEditorHeader
import com.buildsbyaman.spendsense.ui.components.LedgerEditorSaveButton
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import java.math.BigDecimal
import java.math.RoundingMode

private val DecimalOptions = listOf(0, 2, 3)

@Composable
internal fun CustomCurrencyScreen(
    sourceCode: String,
    sourceLabel: String,
    currentSymbol: String?,
    currentDigits: Int?,
    codeInput: String,
    onCodeChange: (String) -> Unit,
    symbolInput: String,
    onSymbolChange: (String) -> Unit,
    selectedDigits: Int,
    onDigitsSelect: (Int) -> Unit,
    isoInfo: MoneyUnit?,
    targetUnit: MoneyUnit?,
    resolvedSymbol: String?,
    resolvedDigits: Int?,
    saving: Boolean,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onContinueToConversion: () -> Unit,
    onSaveMetadataOnly: () -> Unit,
    hasDraftChanges: Boolean = false,
) {
    val focusManager = LocalFocusManager.current
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = DashboardInk,
        unfocusedBorderColor = DashboardBorder,
        cursorColor = DashboardInk,
        focusedLabelColor = DashboardInk,
        unfocusedLabelColor = DashboardMuted,
        errorBorderColor = DashboardDanger,
        errorLabelColor = DashboardDanger,
        errorCursorColor = DashboardInk
    )

    val codeChanged = targetUnit != null && targetUnit.code != sourceCode
    val metadataChanged = targetUnit != null &&
        targetUnit.code == sourceCode &&
        (resolvedSymbol != currentSymbol || resolvedDigits != currentDigits)
    val canProceed = targetUnit != null && !saving && (codeChanged || metadataChanged)

    val ctaLabel = when {
        targetUnit == null -> "Enter a currency code or name"
        codeChanged -> "Continue to conversion"
        metadataChanged -> "Save currency"
        else -> "Already active"
    }

    val requestBack = rememberDraftDismiss(
        dirty = hasDraftChanges,
        enabled = !saving,
        onDismiss = onBack,
    )
    BackHandler(onBack = requestBack)

    Box(modifier.fillMaxSize().imePadding().background(DashboardCanvas), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            LedgerEditorHeader(title = "Custom currency", onBack = requestBack, enabled = !saving)

            Column(
                Modifier.weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Current currency · $sourceLabel",
                    style = dashboardType(13, color = DashboardMuted)
                )

                Column(
                    Modifier.fillMaxWidth()
                        .clip(DashboardCard)
                        .border(1.dp, DashboardBorder, DashboardCard)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        "Currency details",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(15, medium = true)
                    )

                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = onCodeChange,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !saving,
                        singleLine = true,
                        shape = DashboardCard,
                        label = { Text("Currency code or name", style = dashboardType(13)) },
                        placeholder = {
                            Text("e.g. SGD, CHF, BTC, Credits", style = dashboardType(14, color = DashboardMuted))
                        },
                        textStyle = dashboardType(16, medium = true),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Next
                        ),
                        colors = fieldColors
                    )

                    if (isoInfo != null && isoInfo.isStandardIso) {
                        val name = isoInfo.isoDisplayName ?: isoInfo.code
                        Text(
                            "Recognized ISO currency: $name (${isoInfo.isoDefaultSymbol}) · ${isoInfo.isoDefaultDigits} decimals",
                            style = dashboardType(12, color = DashboardMuted)
                        )
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = symbolInput,
                            onValueChange = onSymbolChange,
                            modifier = Modifier.weight(1f),
                            enabled = !saving,
                            singleLine = true,
                            shape = DashboardCard,
                            label = { Text("Symbol (optional)", style = dashboardType(13)) },
                            placeholder = {
                                Text(
                                    isoInfo?.isoDefaultSymbol ?: "e.g. S$, ₿",
                                    style = dashboardType(14, color = DashboardMuted)
                                )
                            },
                            textStyle = dashboardType(16, medium = true),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            colors = fieldColors
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Decimals", style = dashboardType(12, color = DashboardMuted))
                            Row(
                                Modifier.selectableGroup(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DecimalOptions.forEach { digits ->
                                    val active = selectedDigits == digits
                                    Box(
                                        Modifier.size(44.dp)
                                            .clip(CircleShape)
                                            .background(if (active) DashboardInk else DashboardCanvas)
                                            .border(1.dp, if (active) DashboardInk else DashboardBorder, CircleShape)
                                            .selectable(selected = active, enabled = !saving, role = Role.RadioButton) {
                                                onDigitsSelect(digits)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            digits.toString(),
                                            style = dashboardType(14, medium = active, color = if (active) DashboardCanvas else DashboardInk)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (targetUnit != null) {
                    val sampleMinor = BigDecimal("1250.50")
                        .movePointRight(targetUnit.digits)
                        .setScale(0, RoundingMode.DOWN)
                        .longValueExact()
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(DashboardCard)
                            .background(DashboardSurface)
                            .border(1.dp, DashboardBorder, DashboardCard)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Display preview", style = dashboardType(13, color = DashboardInk.copy(alpha = 0.72f)))
                        Text(targetUnit.format(sampleMinor), style = dashboardType(28, medium = true))
                        Text(
                            "${targetUnit.label} · ${targetUnit.digits} decimal ${if (targetUnit.digits == 1) "place" else "places"}",
                            style = dashboardType(12, color = DashboardInk.copy(alpha = 0.72f))
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
            }

            LedgerEditorSaveButton(
                label = ctaLabel,
                enabled = canProceed,
                saving = saving,
                onClick = {
                    focusManager.clearFocus()
                    if (codeChanged) {
                        onContinueToConversion()
                    } else if (metadataChanged) {
                        onSaveMetadataOnly()
                    }
                }
            )
        }
    }
}

@Preview(name = "Custom currency light", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun CustomCurrencyPreviewLight() {
    val preview = MoneyUnit("BTC", customSymbol = "₿", customDigits = 3)
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(containerColor = DashboardCanvas) { padding ->
            CustomCurrencyScreen(
                sourceCode = "INR",
                sourceLabel = "INR (₹)",
                currentSymbol = null,
                currentDigits = null,
                codeInput = "BTC",
                onCodeChange = {},
                symbolInput = "₿",
                onSymbolChange = {},
                selectedDigits = 3,
                onDigitsSelect = {},
                isoInfo = preview,
                targetUnit = preview,
                resolvedSymbol = "₿",
                resolvedDigits = 3,
                saving = false,
                modifier = Modifier.padding(padding),
                onBack = {},
                onContinueToConversion = {},
                onSaveMetadataOnly = {}
            )
        }
    }
}

@Preview(name = "Custom currency dark", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun CustomCurrencyPreviewDark() {
    val preview = MoneyUnit("SGD")
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Scaffold(containerColor = DashboardCanvas) { padding ->
                CustomCurrencyScreen(
                    sourceCode = "INR",
                    sourceLabel = "INR (₹)",
                    currentSymbol = null,
                    currentDigits = null,
                    codeInput = "SGD",
                    onCodeChange = {},
                    symbolInput = "",
                    onSymbolChange = {},
                    selectedDigits = 2,
                    onDigitsSelect = {},
                    isoInfo = preview,
                    targetUnit = preview,
                    resolvedSymbol = null,
                    resolvedDigits = null,
                    saving = false,
                    modifier = Modifier.padding(padding),
                    onBack = {},
                    onContinueToConversion = {},
                    onSaveMetadataOnly = {}
                )
            }
        }
    }
}
