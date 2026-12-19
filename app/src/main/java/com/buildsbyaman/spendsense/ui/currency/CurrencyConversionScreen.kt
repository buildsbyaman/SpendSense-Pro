package com.buildsbyaman.spendsense.ui.currency

import com.buildsbyaman.spendsense.ui.components.AppBackHandler as BackHandler
import com.buildsbyaman.spendsense.ui.components.rememberDraftDismiss
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
import com.buildsbyaman.spendsense.ui.components.LedgerReportIndicator
import com.buildsbyaman.spendsense.ui.components.LedgerReportState
import com.buildsbyaman.spendsense.ui.components.LoadingSummarySkeleton
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.components.rememberLedgerReport
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardLavender
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardNegative
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import com.buildsbyaman.spendsense.ui.theme.negativeBalanceColor
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface ConversionCheck {
    data class Ready(
        val convertedTotalBalance: Long,
        val walletCount: Int,
        val transactionCount: Int
    ) : ConversionCheck

    data class Invalid(val message: String) : ConversionCheck
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CurrencyConversionScreen(
    ledger: Ledger,
    targetUnit: MoneyUnit,
    targetCustomSymbol: String?,
    targetCustomDigits: Int?,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onApply: suspend (CurrencySelectionResult) -> Unit
) {
    val sourceUnit = ledger.unit
    val hasLedgerData = ledger.wallets.isNotEmpty() || ledger.transactions.isNotEmpty()
    val totalBalance = remember(ledger.wallets) { ledger.wallets.sumOf { it.balance } }

    var convertAmounts by rememberSaveable(sourceUnit.code, targetUnit.code) {
        mutableStateOf(hasLedgerData)
    }
    var inverseDirection by rememberSaveable(sourceUnit.code, targetUnit.code) {
        mutableStateOf(false)
    }
    var rateInput by rememberSaveable(sourceUnit.code, targetUnit.code) {
        mutableStateOf(ledger.currencyRates[targetUnit.code].orEmpty())
    }

    val decimalSeparator = DecimalFormatSymbols.getInstance().decimalSeparator
    val normalizedRateText = rateInput.trim().replace(decimalSeparator, '.')
    val parsedInputRate = remember(normalizedRateText) {
        normalizedRateText.takeIf { it.matches(Regex("[0-9]*\\.?[0-9]+")) }
            ?.toBigDecimalOrNull()
            ?.takeIf { it.signum() > 0 && it.precision() <= 24 && it.scale() <= 16 }
    }

    val effectiveRate: BigDecimal? = remember(
        parsedInputRate,
        inverseDirection,
        convertAmounts,
        hasLedgerData,
        normalizedRateText
    ) {
        when {
            normalizedRateText.isEmpty() && (!convertAmounts || !hasLedgerData) -> BigDecimal.ONE
            parsedInputRate == null -> null
            !inverseDirection -> parsedInputRate
            else -> runCatching {
                BigDecimal.ONE.divide(parsedInputRate, 16, RoundingMode.HALF_UP).stripTrailingZeros()
            }.getOrNull()?.takeIf { it.signum() > 0 && it.precision() <= 24 && it.scale() in 0..16 }
        }
    }

    val storedInverseRate: BigDecimal? = if (inverseDirection && parsedInputRate != null) parsedInputRate else null

    val canCheckConversion = !convertAmounts || !hasLedgerData || effectiveRate != null
    val conversionReport = rememberLedgerReport(
        canCheckConversion,
        ledger, sourceUnit, targetUnit, effectiveRate, convertAmounts, hasLedgerData,
    ) {
        delay(160)
        withContext(Dispatchers.Default) {
            val applyRate = effectiveRate.takeIf { convertAmounts && hasLedgerData }
            var total = 0L
            for (wallet in ledger.wallets) {
                ensureActive()
                val opening = try {
                    sourceUnit.convert(wallet.openingBalance, targetUnit, applyRate)
                } catch (_: ArithmeticException) {
                    return@withContext ConversionCheck.Invalid(
                        "${targetUnit.code} uses ${targetUnit.digits} decimals. Select “Convert all amounts” to allow rounding."
                    )
                } catch (_: IllegalArgumentException) {
                    return@withContext ConversionCheck.Invalid(
                        "Wallet “${wallet.name}” exceeds the maximum supported amount at this rate."
                    )
                }
                total += opening
            }
            for (entry in ledger.transactions) {
                ensureActive()
                val amount = try {
                    sourceUnit.convert(entry.amount, targetUnit, applyRate)
                } catch (_: ArithmeticException) {
                    return@withContext ConversionCheck.Invalid(
                        "${targetUnit.code} uses ${targetUnit.digits} decimals. Select “Convert all amounts” to allow rounding."
                    )
                } catch (_: IllegalArgumentException) {
                    return@withContext ConversionCheck.Invalid(
                        "Transaction “${entry.title}” exceeds the maximum supported amount at this rate."
                    )
                }
                if (amount <= 0L) {
                    return@withContext ConversionCheck.Invalid(
                        "“${entry.title}” would round to 0 ${targetUnit.code}. Enter a higher rate or keep numbers as-is."
                    )
                }
                when (entry.type) {
                    TransactionType.Income -> total += amount
                    TransactionType.Expense -> total -= amount
                    TransactionType.Transfer -> Unit
                }
            }
            ConversionCheck.Ready(total, ledger.wallets.size, ledger.transactions.size)
        }
    }
    val conversionCheck = (conversionReport as? LedgerReportState.Ready)?.value

    var confirming by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val canApply = !saving &&
        effectiveRate != null &&
        conversionCheck is ConversionCheck.Ready

    val ctaLabel = if (convertAmounts && hasLedgerData) "Review & convert" else "Review & switch"

    val requestBack = rememberDraftDismiss(
        dirty = convertAmounts != hasLedgerData || inverseDirection || rateInput != ledger.currencyRates[targetUnit.code].orEmpty(),
        enabled = !saving,
        onDismiss = onBack,
    )
    BackHandler(onBack = requestBack)

    Box(modifier.fillMaxSize().imePadding().background(DashboardCanvas), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            LedgerEditorHeader(title = "Conversion & rate", onBack = requestBack, enabled = !saving)

            Column(
                Modifier.weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CurrencyPairCard(
                    sourceUnit = sourceUnit,
                    targetUnit = targetUnit,
                    totalBalance = totalBalance
                )

                if (!hasLedgerData) {
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(DashboardCard)
                            .border(1.dp, DashboardBorder, DashboardCard)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Ready to switch", style = dashboardType(15, medium = true))
                        Text(
                            "You don’t have any wallets or transactions yet. ${targetUnit.code} will be used for everything you add.",
                            style = dashboardType(13, color = DashboardMuted)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Existing amounts",
                            modifier = Modifier.semantics { heading() },
                            style = dashboardType(16, medium = true)
                        )
                        Row(
                            Modifier.fillMaxWidth().selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ConversionModePill(
                                label = "Convert amounts",
                                glyph = HomeGlyph.Transfer,
                                selected = convertAmounts,
                                enabled = !saving,
                                modifier = Modifier.weight(1f),
                                onClick = { convertAmounts = true }
                            )
                            ConversionModePill(
                                label = "Keep numbers",
                                glyph = HomeGlyph.Money,
                                selected = !convertAmounts,
                                enabled = !saving,
                                modifier = Modifier.weight(1f),
                                onClick = { convertAmounts = false }
                            )
                        }
                        Text(
                            if (convertAmounts) {
                                "Scales ${ledger.wallets.size} ${pluralWord(ledger.wallets.size, "wallet")} and ${ledger.transactions.size} ${pluralWord(ledger.transactions.size, "transaction")} using your rate."
                            } else {
                                "Switches currency display from ${sourceUnit.code} to ${targetUnit.code} without multiplying existing numbers."
                            },
                            style = dashboardType(12, color = DashboardMuted)
                        )
                    }
                }

                if (convertAmounts || !hasLedgerData) {
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(DashboardCard)
                            .border(1.dp, DashboardBorder, DashboardCard)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (hasLedgerData) "Conversion rate" else "Reference rate (optional)",
                                modifier = Modifier.semantics { heading() },
                                style = dashboardType(15, medium = true)
                            )
                            Row(
                                Modifier.clip(CircleShape)
                                    .background(DashboardSurface)
                                    .border(1.dp, DashboardBorder, CircleShape)
                                    .clickable(enabled = !saving, role = Role.Button) {
                                        inverseDirection = !inverseDirection
                                        parsedInputRate?.let { current ->
                                            rateInput = runCatching {
                                                BigDecimal.ONE.divide(current, 8, RoundingMode.HALF_UP)
                                                    .stripTrailingZeros()
                                                    .toPlainString()
                                            }.getOrDefault("")
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HomeIcon(HomeGlyph.Transfer, DashboardInk, Modifier.size(13.dp))
                                Text(
                                    if (inverseDirection) "1 ${targetUnit.code} → ${sourceUnit.code}"
                                    else "1 ${sourceUnit.code} → ${targetUnit.code}",
                                    style = dashboardType(11, medium = true)
                                )
                            }
                        }

                        val fromCode = if (inverseDirection) targetUnit.code else sourceUnit.code
                        val toCode = if (inverseDirection) sourceUnit.code else targetUnit.code
                        val rateInvalid = rateInput.isNotBlank() && parsedInputRate == null

                        OutlinedTextField(
                            value = rateInput,
                            onValueChange = { rateInput = it.take(32) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !saving,
                            singleLine = true,
                            shape = DashboardCard,
                            isError = rateInvalid,
                            label = { Text("1 $fromCode in $toCode", style = dashboardType(13)) },
                            placeholder = {
                                Text(
                                    if (hasLedgerData) "Enter custom rate" else "1",
                                    style = dashboardType(14, color = DashboardMuted)
                                )
                            },
                            prefix = { Text("1 $fromCode = ", style = dashboardType(14, color = DashboardMuted)) },
                            suffix = { Text(toCode, style = dashboardType(13, medium = true, color = DashboardMuted)) },
                            textStyle = dashboardType(16, medium = true),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = DashboardInk,
                                unfocusedBorderColor = DashboardBorder,
                                cursorColor = DashboardInk,
                                focusedLabelColor = DashboardInk,
                                unfocusedLabelColor = DashboardMuted,
                                errorBorderColor = DashboardDanger,
                                errorLabelColor = DashboardDanger,
                                errorCursorColor = DashboardInk
                            )
                        )

                        if (rateInvalid) {
                            Text(
                                "Enter a positive number with up to 16 decimal places.",
                                style = dashboardType(12, color = DashboardDanger)
                            )
                        }

                        val savedRate = ledger.currencyRates[targetUnit.code]
                        if (savedRate != null && savedRate != rateInput) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    Modifier.clip(CircleShape)
                                        .border(1.dp, DashboardBorder, CircleShape)
                                        .clickable(enabled = !saving, role = Role.Button) {
                                            inverseDirection = false
                                            rateInput = savedRate
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        "Use saved rate: 1 ${sourceUnit.code} = $savedRate ${targetUnit.code}",
                                        style = dashboardType(12, medium = true)
                                    )
                                }
                            }
                        }
                    }
                }

                when (val check = conversionCheck) {
                    is ConversionCheck.Ready -> {
                        if (hasLedgerData) {
                            ConversionImpactCard(
                                sourceUnit = sourceUnit,
                                targetUnit = targetUnit,
                                totalBalance = totalBalance,
                                convertedBalance = check.convertedTotalBalance,
                                walletCount = check.walletCount,
                                transactionCount = check.transactionCount,
                                effectiveRate = effectiveRate.takeIf { convertAmounts }
                            )
                        }
                    }
                    is ConversionCheck.Invalid -> {
                        Row(
                            Modifier.fillMaxWidth()
                                .clip(DashboardCard)
                                .background(DashboardDanger.copy(alpha = 0.12f))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                check.message,
                                style = dashboardType(13, medium = true, color = DashboardDanger)
                            )
                        }
                    }
                    null -> if (canCheckConversion && hasLedgerData) {
                        LedgerReportIndicator(conversionReport) {
                            LoadingSummarySkeleton("Loading conversion preview", Modifier.padding(14.dp))
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
            }

            LedgerEditorSaveButton(
                label = ctaLabel,
                enabled = canApply,
                saving = saving,
                onClick = {
                    focusManager.clearFocus()
                    confirming = true
                }
            )
        }
    }

    val showConfirm = confirming && effectiveRate != null && conversionCheck is ConversionCheck.Ready
    SpendSenseDialogHost(
        visible = showConfirm,
        onDismissRequest = { confirming = false },
    ) {
        val readyCheck = conversionCheck as? ConversionCheck.Ready
        val rateValue = effectiveRate
        if (rateValue != null && readyCheck != null) {
            val formattedRate = rateValue.stripTrailingZeros().toPlainString()
            val details = if (convertAmounts && hasLedgerData) {
                buildAnnotatedString {
                    append(
                        "1 ${sourceUnit.code} = $formattedRate ${targetUnit.code}.\n\n" +
                            "This converts ${readyCheck.walletCount} ${pluralWord(readyCheck.walletCount, "wallet")} " +
                            "and ${readyCheck.transactionCount} ${pluralWord(readyCheck.transactionCount, "transaction")}. " +
                            "Your total balance updates from ",
                    )
                    if (totalBalance < 0L) {
                        withStyle(SpanStyle(color = DashboardNegative)) {
                            append(sourceUnit.format(totalBalance))
                        }
                    } else {
                        append(sourceUnit.format(totalBalance))
                    }
                    append(" to ")
                    if (readyCheck.convertedTotalBalance < 0L) {
                        withStyle(SpanStyle(color = DashboardNegative)) {
                            append(targetUnit.format(readyCheck.convertedTotalBalance))
                        }
                    } else {
                        append(targetUnit.format(readyCheck.convertedTotalBalance))
                    }
                    append(".")
                }
            } else {
                buildAnnotatedString {
                    append(
                        "Switch active currency from ${sourceUnit.label} to ${targetUnit.label}. " +
                            "Existing wallet and transaction numbers will stay unchanged.",
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 400.dp),
                shape = RoundedCornerShape(26.dp),
                color = DashboardCanvas,
                border = BorderStroke(1.dp, DashboardBorder),
                shadowElevation = 16.dp,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Text(
                        if (convertAmounts && hasLedgerData) "Convert to ${targetUnit.code}?" else "Switch to ${targetUnit.code}?",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(20, medium = true),
                    )
                    Text(details, style = dashboardType(14, color = DashboardMuted))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(DashboardInk.copy(alpha = 0.06f))
                                .clickable(role = Role.Button, onClick = { confirming = false }),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Cancel", style = dashboardType(14, medium = true))
                        }
                        Button(
                            onClick = {
                                confirming = false
                                saving = true
                                scope.launch {
                                    try {
                                        onApply(
                                            CurrencySelectionResult(
                                                code = targetUnit.code,
                                                rate = rateValue,
                                                convert = convertAmounts && hasLedgerData,
                                                customSymbol = targetCustomSymbol,
                                                customDigits = targetCustomDigits,
                                                inverseRate = storedInverseRate,
                                            ),
                                        )
                                    } catch (error: CancellationException) {
                                        throw error
                                    } catch (error: Exception) {
                                        failure = (error as? IllegalArgumentException)?.message
                                            ?: "Couldn’t update the currency. No amounts were changed."
                                    } finally {
                                        saving = false
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DashboardInk,
                                contentColor = DashboardCanvas,
                            ),
                        ) {
                            Text(
                                if (convertAmounts && hasLedgerData) "Convert & apply" else "Apply",
                                style = dashboardType(14, medium = true, color = Color.Unspecified),
                            )
                        }
                    }
                }
            }
        }
    }

    SpendSenseDialogHost(
        targetState = failure,
        onDismissRequest = { failure = null },
    ) { errorText ->
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 380.dp),
            shape = RoundedCornerShape(26.dp),
            color = DashboardCanvas,
            border = BorderStroke(1.dp, DashboardBorder),
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text(
                    "Currency update failed",
                    modifier = Modifier.semantics { heading() },
                    style = dashboardType(20, medium = true),
                )
                Text(errorText, style = dashboardType(14, color = DashboardMuted))
                Button(
                    onClick = { failure = null },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardInk,
                        contentColor = DashboardCanvas,
                    ),
                ) {
                    Text("OK", style = dashboardType(14, medium = true, color = Color.Unspecified))
                }
            }
        }
    }
}

@Composable
private fun CurrencyPairCard(
    sourceUnit: MoneyUnit,
    targetUnit: MoneyUnit,
    totalBalance: Long
) {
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
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CurrencyPairSide(
                label = "From",
                unit = sourceUnit,
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier.size(32.dp)
                    .background(DashboardCanvas, CircleShape)
                    .border(1.dp, DashboardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                HomeIcon(HomeGlyph.Chevron, DashboardInk, Modifier.size(16.dp))
            }
            CurrencyPairSide(
                label = "To",
                unit = targetUnit,
                modifier = Modifier.weight(1f),
                alignEnd = true
            )
        }
        HorizontalDivider(color = DashboardInk.copy(alpha = 0.12f))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Current total", style = dashboardType(13, color = DashboardInk.copy(alpha = 0.72f)))
            Text(
                sourceUnit.format(totalBalance),
                style = dashboardType(15, medium = true, color = negativeBalanceColor(totalBalance, DashboardInk)),
            )
        }
    }
}

@Composable
private fun CurrencyPairSide(
    label: String,
    unit: MoneyUnit,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, style = dashboardType(11, color = DashboardInk.copy(alpha = 0.68f)))
        Text(
            unit.code,
            style = dashboardType(20, medium = true),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            unit.isoDisplayName ?: unit.label,
            style = dashboardType(12, color = DashboardInk.copy(alpha = 0.72f)),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ConversionModePill(
    label: String,
    glyph: HomeGlyph,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ink = if (selected) DashboardCanvas else DashboardInk
    Row(
        modifier
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp)
            .clip(CircleShape)
            .background(if (selected) DashboardInk else DashboardCanvas)
            .border(1.dp, if (selected) DashboardInk else DashboardBorder, CircleShape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HomeIcon(glyph, ink, Modifier.size(15.dp))
        Text(
            label,
            style = dashboardType(13, medium = selected, color = ink),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ConversionImpactCard(
    sourceUnit: MoneyUnit,
    targetUnit: MoneyUnit,
    totalBalance: Long,
    convertedBalance: Long,
    walletCount: Int,
    transactionCount: Int,
    effectiveRate: BigDecimal?
) {
    Column(
        Modifier.fillMaxWidth()
            .clip(DashboardCard)
            .background(DashboardSurface)
            .border(1.dp, DashboardBorder, DashboardCard)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Preview", style = dashboardType(13, medium = true))
        if (effectiveRate != null) {
            val forward = effectiveRate.stripTrailingZeros().toPlainString()
            val reciprocal = runCatching {
                BigDecimal.ONE.divide(effectiveRate, 6, RoundingMode.HALF_UP)
                    .stripTrailingZeros()
                    .toPlainString()
            }.getOrNull()
            Text(
                buildString {
                    append("1 ${sourceUnit.code} = $forward ${targetUnit.code}")
                    if (reciprocal != null) {
                        append("  ·  1 ${targetUnit.code} = $reciprocal ${sourceUnit.code}")
                    }
                },
                style = dashboardType(12, medium = true)
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Before", style = dashboardType(11, color = DashboardInk.copy(alpha = 0.68f)))
                Text(
                    sourceUnit.format(totalBalance),
                    style = dashboardType(15, medium = true, color = negativeBalanceColor(totalBalance, DashboardInk)),
                )
            }
            HomeIcon(HomeGlyph.Chevron, DashboardInk, Modifier.size(16.dp))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("After", style = dashboardType(11, color = DashboardInk.copy(alpha = 0.68f)))
                Text(
                    targetUnit.format(convertedBalance),
                    style = dashboardType(16, medium = true, color = negativeBalanceColor(convertedBalance, DashboardInk)),
                )
            }
        }
        Text(
            "Applies to $walletCount ${pluralWord(walletCount, "wallet")} and $transactionCount ${pluralWord(transactionCount, "transaction")} everywhere in SpendSense Pro.",
            style = dashboardType(12, color = DashboardInk.copy(alpha = 0.72f))
        )
    }
}

private fun pluralWord(count: Int, singular: String): String =
    if (count == 1) singular else "${singular}s"

@Preview(name = "Conversion screen light", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun CurrencyConversionPreviewLight() {
    val wallets = listOf(Wallet(1, "Everyday", WalletType.Bank, 150_000_00))
    val transactions = listOf(
        Transaction(1, "Groceries", 250_00, TransactionType.Expense, "Food & drink", Instant.now(), 1)
    )
    val ledger = Ledger("INR", calculateBalances(wallets, transactions), transactions)
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(containerColor = DashboardCanvas) { padding ->
            CurrencyConversionScreen(
                ledger = ledger,
                targetUnit = MoneyUnit("USD"),
                targetCustomSymbol = null,
                targetCustomDigits = null,
                modifier = Modifier.padding(padding),
                onBack = {},
                onApply = {}
            )
        }
    }
}

@Preview(name = "Conversion screen dark", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun CurrencyConversionPreviewDark() {
    val wallets = listOf(Wallet(1, "Everyday", WalletType.Bank, 150_000_00))
    val ledger = Ledger("INR", wallets, emptyList())
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Scaffold(containerColor = DashboardCanvas) { padding ->
                CurrencyConversionScreen(
                    ledger = ledger,
                    targetUnit = MoneyUnit("BTC", customSymbol = "₿", customDigits = 3),
                    targetCustomSymbol = "₿",
                    targetCustomDigits = 3,
                    modifier = Modifier.padding(padding),
                    onBack = {},
                    onApply = {}
                )
            }
        }
    }
}
