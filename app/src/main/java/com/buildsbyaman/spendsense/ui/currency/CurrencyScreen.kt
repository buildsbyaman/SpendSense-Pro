package com.buildsbyaman.spendsense.ui.currency

import com.buildsbyaman.spendsense.ui.components.AppBackHandler as BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.MoneyUnit
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.finance.calculateBalances
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.LedgerEditorHeader
import com.buildsbyaman.spendsense.ui.components.LedgerEditorSaveButton
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.components.StatusMessageDialog
import com.buildsbyaman.spendsense.ui.components.applePushContentTransform
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardLavender
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardOrange
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import com.buildsbyaman.spendsense.ui.theme.negativeBalanceColor
import java.math.BigDecimal
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal data class CurrencySelectionResult(
    val code: String,
    val rate: BigDecimal,
    val convert: Boolean,
    val customSymbol: String?,
    val customDigits: Int?,
    val inverseRate: BigDecimal?
)

private enum class CurrencyStep { Select, Custom, Convert }

private data class CurrencyPreset(
    val code: String,
    val country: String,
    val currencyName: String,
    val badgeSymbol: String,
    val isDefault: Boolean = false
)

private val CurrencyPresets = listOf(
    CurrencyPreset("INR", "India", "Indian Rupee", "₹", isDefault = true),
    CurrencyPreset("USD", "United States", "US Dollar", "$"),
    CurrencyPreset("EUR", "Euro area", "Euro", "€"),
    CurrencyPreset("GBP", "United Kingdom", "British Pound", "£"),
    CurrencyPreset("AED", "United Arab Emirates", "UAE Dirham", "AED"),
    CurrencyPreset("JPY", "Japan", "Japanese Yen", "¥"),
    CurrencyPreset("CAD", "Canada", "Canadian Dollar", "CA$"),
    CurrencyPreset("AUD", "Australia", "Australian Dollar", "A$")
)

@Composable
internal fun CurrencyScreen(
    ledger: Ledger,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onApply: suspend (CurrencySelectionResult) -> Unit
) {
    val source = ledger.currencyCode
    val sourceUnit = ledger.unit
    val presetCodes = remember { CurrencyPresets.mapTo(mutableSetOf()) { it.code } }
    val activePreset = CurrencyPresets.firstOrNull { it.code == source }

    var step by rememberSaveable(source) { mutableStateOf(CurrencyStep.Select) }
    var convertReturnStep by rememberSaveable(source) { mutableStateOf(CurrencyStep.Select) }
    var hasPickedPreset by rememberSaveable(source) { mutableStateOf(source in presetCodes) }
    var selectedPreset by rememberSaveable(source) {
        mutableStateOf(source.takeIf { it in presetCodes } ?: "INR")
    }
    val initialCustomCode = if (source !in presetCodes) source else ""
    val initialCustomSymbol = if (source !in presetCodes) ledger.currencySymbol.orEmpty() else ""
    val initialCustomDigits = if (source !in presetCodes) ledger.currencyDigits else null
    var customCodeInput by rememberSaveable(source) { mutableStateOf(initialCustomCode) }
    var customSymbolInput by rememberSaveable(source, ledger.currencySymbol) { mutableStateOf(initialCustomSymbol) }
    var customDigitsChoice by rememberSaveable(source, ledger.currencyDigits) { mutableStateOf(initialCustomDigits) }

    val trimmedCustom = customCodeInput.trim()
    val normalizedCustomCode = remember(trimmedCustom) {
        if (trimmedCustom.matches(Regex("[a-zA-Z]{3}"))) {
            trimmedCustom.uppercase(Locale.ROOT)
        } else {
            trimmedCustom
        }
    }
    val customIsoInfo = remember(normalizedCustomCode) {
        runCatching { MoneyUnit(normalizedCustomCode) }.getOrNull()
    }
    val resolvedCustomSymbol: String? = customSymbolInput.trim().takeIf { it.isNotEmpty() }
    val resolvedCustomDigits: Int? = customDigitsChoice ?: if (customIsoInfo?.isStandardIso == true) null else 2
    val customTargetUnit = remember(normalizedCustomCode, resolvedCustomSymbol, resolvedCustomDigits) {
        runCatching { MoneyUnit(normalizedCustomCode, resolvedCustomSymbol, resolvedCustomDigits) }.getOrNull()
    }

    var saving by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()
    val layoutDirection = LocalLayoutDirection.current

    val activeStep = if (step == CurrencyStep.Convert) {
        val fromCustom = convertReturnStep == CurrencyStep.Custom
        val targetUnit = if (fromCustom) customTargetUnit else MoneyUnit(selectedPreset)
        if (targetUnit != null && targetUnit.code != source) CurrencyStep.Convert else CurrencyStep.Select
    } else {
        step
    }

    AnimatedContent(
        targetState = activeStep,
        modifier = modifier.fillMaxSize(),
        transitionSpec = {
            val isPush = targetState.ordinal >= initialState.ordinal
            applePushContentTransform(
                isPush = isPush,
                layoutDirection = layoutDirection,
                reducedMotion = reducedMotion,
            )
        },
        label = "CurrencyStepTransition",
    ) { currentStep ->
        when (currentStep) {
            CurrencyStep.Convert -> {
                val fromCustom = convertReturnStep == CurrencyStep.Custom
                val targetUnit = (if (fromCustom) customTargetUnit else MoneyUnit(selectedPreset))
                    ?: MoneyUnit(selectedPreset)
                CurrencyConversionScreen(
                    ledger = ledger,
                    targetUnit = targetUnit,
                    targetCustomSymbol = if (fromCustom) resolvedCustomSymbol else null,
                    targetCustomDigits = if (fromCustom) resolvedCustomDigits else null,
                    modifier = Modifier.fillMaxSize(),
                    onBack = { step = convertReturnStep },
                    onApply = onApply
                )
            }
            CurrencyStep.Custom -> {
                CustomCurrencyScreen(
                    sourceCode = source,
                    sourceLabel = sourceUnit.label,
                    currentSymbol = ledger.currencySymbol,
                    currentDigits = ledger.currencyDigits,
                    codeInput = customCodeInput,
                    onCodeChange = { customCodeInput = it.take(24) },
                    symbolInput = customSymbolInput,
                    onSymbolChange = { customSymbolInput = it.take(8) },
                    selectedDigits = resolvedCustomDigits ?: 2,
                    onDigitsSelect = { customDigitsChoice = it },
                    isoInfo = customIsoInfo,
                    targetUnit = customTargetUnit,
                    resolvedSymbol = resolvedCustomSymbol,
                    resolvedDigits = resolvedCustomDigits,
                    saving = saving,
                    modifier = Modifier.fillMaxSize(),
                    hasDraftChanges = customCodeInput != initialCustomCode ||
                        customSymbolInput != initialCustomSymbol || customDigitsChoice != initialCustomDigits,
                    onBack = {
                        customCodeInput = initialCustomCode
                        customSymbolInput = initialCustomSymbol
                        customDigitsChoice = initialCustomDigits
                        step = CurrencyStep.Select
                    },
                    onContinueToConversion = {
                        convertReturnStep = CurrencyStep.Custom
                        step = CurrencyStep.Convert
                    },
                    onSaveMetadataOnly = {
                        val unit = customTargetUnit ?: return@CustomCurrencyScreen
                        saving = true
                        scope.launch {
                            try {
                                onApply(
                                    CurrencySelectionResult(
                                        code = unit.code,
                                        rate = BigDecimal.ONE,
                                        convert = false,
                                        customSymbol = resolvedCustomSymbol,
                                        customDigits = resolvedCustomDigits,
                                        inverseRate = null
                                    )
                                )
                            } catch (error: CancellationException) {
                                throw error
                            } catch (error: Exception) {
                                failure = (error as? IllegalArgumentException)?.message
                                    ?: "Couldn’t update currency details."
                            } finally {
                                saving = false
                            }
                        }
                    }
                )
            }
            CurrencyStep.Select -> {
                val totalBalance = remember(ledger.wallets) { ledger.wallets.sumOf { it.balance } }
                val presetChanged = hasPickedPreset && selectedPreset != source
                val ctaLabel = if (presetChanged) "Continue to conversion" else "Select another currency"

                BackHandler { if (!saving) onBack() }

                Box(Modifier.fillMaxSize().imePadding().background(DashboardCanvas), contentAlignment = Alignment.TopCenter) {
                    Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
                        LedgerEditorHeader(title = "Currency", onBack = onBack, enabled = !saving)

                        Column(
                            Modifier.weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ActiveCurrencyCard(
                                ledger = ledger,
                                preset = activePreset,
                                totalBalance = totalBalance
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "Countries & currencies",
                                        modifier = Modifier.weight(1f).semantics { heading() },
                                        style = dashboardType(16, medium = true)
                                    )
                                    Text("INR default", style = dashboardType(12, color = DashboardMuted))
                                }

                                Column(
                                    Modifier.fillMaxWidth().selectableGroup(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CurrencyPresets.chunked(2).forEach { rowPresets ->
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            rowPresets.forEach { preset ->
                                                PresetCurrencyCard(
                                                    preset = preset,
                                                    selected = hasPickedPreset && selectedPreset == preset.code,
                                                    isActive = source == preset.code,
                                                    enabled = !saving,
                                                    modifier = Modifier.weight(1f),
                                                    onClick = {
                                                        hasPickedPreset = true
                                                        selectedPreset = preset.code
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                CustomCurrencyActionCard(
                                    activeCustomLabel = if (source !in presetCodes) sourceUnit.label else null,
                                    enabled = !saving,
                                    onClick = { step = CurrencyStep.Custom }
                                )
                            }

                            Spacer(Modifier.height(8.dp))
                        }

                        LedgerEditorSaveButton(
                            label = ctaLabel,
                            enabled = presetChanged && !saving,
                            saving = saving,
                            onClick = {
                                convertReturnStep = CurrencyStep.Select
                                step = CurrencyStep.Convert
                            }
                        )
                    }
                }
            }
        }
    }

    SpendSenseDialogHost(
        targetState = failure,
        onDismissRequest = { failure = null },
    ) { errorText ->
        StatusMessageDialog(
            title = "Currency update failed",
            message = errorText,
            dismissLabel = "OK",
            maxWidth = 380.dp,
            onDismiss = { failure = null },
        )
    }
}

@Composable
private fun ActiveCurrencyCard(
    ledger: Ledger,
    preset: CurrencyPreset?,
    totalBalance: Long
) {
    val unit = ledger.unit
    val title = preset?.let { "${it.country} · ${it.code}" } ?: unit.code
    val subtitle = preset?.currencyName ?: (unit.isoDisplayName ?: "Custom currency")
    val badgeText = when {
        preset?.isDefault == true -> "Default"
        preset == null -> "Custom"
        else -> "Active"
    }

    Column(
        Modifier.fillMaxWidth()
            .clip(DashboardCard)
            .background(DashboardSurface)
            .border(1.dp, DashboardBorder, DashboardCard)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.size(44.dp)
                    .background(DashboardCanvas, CircleShape)
                    .border(1.dp, DashboardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    unit.symbol.take(4),
                    style = dashboardType(if (unit.symbol.length > 2) 13 else 18, medium = true),
                    maxLines = 1
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = dashboardType(17, medium = true))
                Text(subtitle, style = dashboardType(13, color = DashboardInk.copy(alpha = 0.72f)))
            }
            Box(
                Modifier.clip(CircleShape)
                    .background(DashboardInk.copy(alpha = 0.1f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(badgeText, style = dashboardType(11, medium = true))
            }
        }
        HorizontalDivider(color = DashboardInk.copy(alpha = 0.12f))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Total across wallets", style = dashboardType(13, color = DashboardInk.copy(alpha = 0.72f)))
            Text(
                ledger.formatAmount(totalBalance),
                style = dashboardType(15, medium = true, color = negativeBalanceColor(totalBalance, DashboardInk)),
            )
        }
    }
}

@Composable
private fun PresetCurrencyCard(
    preset: CurrencyPreset,
    selected: Boolean,
    isActive: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val reducedMotion = rememberReducedMotion()
    val colorSpec = if (reducedMotion) snap<Color>() else spring(dampingRatio = 1f, stiffness = 500f)
    val container by animateColorAsState(if (selected) DashboardInk else DashboardCanvas, colorSpec, label = "PresetContainer")
    val primaryText by animateColorAsState(if (selected) DashboardCanvas else DashboardInk, colorSpec, label = "PresetPrimary")
    val secondaryText by animateColorAsState(if (selected) DashboardCanvas.copy(alpha = 0.72f) else DashboardMuted, colorSpec, label = "PresetSecondary")
    val badgeBg by animateColorAsState(if (selected) DashboardCanvas.copy(alpha = 0.14f) else DashboardSurface, colorSpec, label = "PresetBadge")
    val borderColor by animateColorAsState(if (selected) DashboardInk else DashboardBorder, colorSpec, label = "PresetBorder")

    Column(
        modifier = modifier
            .heightIn(min = 92.dp)
            .clip(DashboardCard)
            .background(container)
            .border(1.dp, borderColor, DashboardCard)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(34.dp).background(badgeBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    preset.badgeSymbol,
                    style = dashboardType(if (preset.badgeSymbol.length > 2) 11 else 15, medium = true, color = primaryText),
                    maxLines = 1
                )
            }
            when {
                isActive -> StatusTag("Current", selected)
                preset.isDefault -> StatusTag("Default", selected)
            }
        }
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                preset.country,
                style = dashboardType(14, medium = true, color = primaryText),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${preset.code} · ${preset.currencyName}",
                style = dashboardType(11, color = secondaryText),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatusTag(label: String, inverted: Boolean) {
    Box(
        Modifier.clip(CircleShape)
            .background(if (inverted) DashboardCanvas.copy(alpha = 0.16f) else DashboardInk.copy(alpha = 0.06f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            label,
            style = dashboardType(10, medium = true, color = if (inverted) DashboardCanvas else DashboardMuted)
        )
    }
}

@Composable
private fun CustomCurrencyActionCard(
    activeCustomLabel: String?,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(DashboardCard)
            .background(DashboardCanvas)
            .border(1.dp, if (activeCustomLabel != null) DashboardInk else DashboardBorder, DashboardCard)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(38.dp).background(DashboardSurface, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            HomeIcon(HomeGlyph.Edit, DashboardInk, Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Custom currency", style = dashboardType(15, medium = true))
            Text(
                activeCustomLabel?.let { "Active: $it" } ?: "Any currency code or custom unit",
                style = dashboardType(12, color = DashboardMuted),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        HomeIcon(HomeGlyph.Chevron, DashboardInk, Modifier.size(16.dp))
    }
}

@Preview(name = "Currency light", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun CurrencyScreenPreviewLight() {
    val wallets = listOf(Wallet(1, "Everyday", WalletType.Bank, 150_000_00))
    val transactions = listOf(
        Transaction(1, "Groceries", 250_00, TransactionType.Expense, "Food & drink", Instant.now(), 1)
    )
    val ledger = Ledger("INR", calculateBalances(wallets, transactions), transactions)
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(containerColor = DashboardCanvas) { padding ->
            CurrencyScreen(
                ledger = ledger,
                modifier = Modifier.padding(padding),
                onBack = {},
                onApply = {}
            )
        }
    }
}

@Preview(name = "Currency dark", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun CurrencyScreenPreviewDark() {
    val wallets = listOf(Wallet(1, "Everyday", WalletType.Bank, 50_000_00))
    val ledger = Ledger("INR", wallets, emptyList())
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Scaffold(containerColor = DashboardCanvas) { padding ->
                CurrencyScreen(
                    ledger = ledger,
                    modifier = Modifier.padding(padding),
                    onBack = {},
                    onApply = {}
                )
            }
        }
    }
}
