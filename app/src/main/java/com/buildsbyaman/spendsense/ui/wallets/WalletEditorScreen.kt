package com.buildsbyaman.spendsense.ui.wallets

import androidx.compose.foundation.layout.Spacer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.InterceptPlatformTextInput
import kotlinx.coroutines.awaitCancellation
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import com.buildsbyaman.spendsense.ui.components.AppBackHandler
import com.buildsbyaman.spendsense.ui.components.DiscardChangesDialog
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.LedgerEditorHeader
import com.buildsbyaman.spendsense.ui.components.LedgerEditorSaveButton
import com.buildsbyaman.spendsense.ui.components.LoadingSkeleton
import com.buildsbyaman.spendsense.ui.components.SkeletonBlock
import com.buildsbyaman.spendsense.ui.components.TransactionAmountInput
import com.buildsbyaman.spendsense.ui.components.TransactionKeypad
import com.buildsbyaman.spendsense.ui.components.applyTransactionAmountKey
import com.buildsbyaman.spendsense.ui.components.isValidLedgerAmount
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.components.shouldCollapseAmountZero
import com.buildsbyaman.spendsense.ui.components.walletGlyph
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter

private enum class ActiveField {
    Balance, Statement, Due
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun WalletEditorScreen(
    ledger: Ledger,
    existing: Wallet?,
    saving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    loadNumber: suspend (Long) -> String?,
    onSave: (Wallet, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by rememberSaveable { mutableStateOf(existing?.name.orEmpty()) }
    var type by rememberSaveable { mutableStateOf(existing?.type ?: WalletType.Bank) }
    val decimalSeparator = java.text.DecimalFormatSymbols.getInstance().decimalSeparator
    val currency = ledger.unit
    val fractionDigits = currency.digits
    val initialBalance = remember(existing, decimalSeparator) {
        existing?.let { wallet ->
            ledger.amountForEditor(wallet.balance).mapNotNull { character ->
                if (character == decimalSeparator) '.' else character.digitToIntOrNull()?.digitToChar()
            }.joinToString("")
        } ?: "0"
    }
    val balance = rememberTextFieldState(initialBalance)
    var negativeBalance by rememberSaveable { mutableStateOf((existing?.balance ?: 0L) < 0) }
    var activeField by remember { mutableStateOf(ActiveField.Balance) }
    val amountFocus = remember { FocusRequester() }
    val isValidAmount: (CharSequence) -> Boolean = { text ->
        isValidLedgerAmount(ledger, text, fractionDigits)
    }
    var bankNumber by remember { mutableStateOf("") }
    var cardNumber by remember { mutableStateOf("") }
    var bankNumberEdited by remember { mutableStateOf(false) }
    var cardNumberEdited by remember { mutableStateOf(false) }
    val statement = rememberTextFieldState(existing?.statementDay?.toString().orEmpty())
    val due = rememberTextFieldState(existing?.paymentDueDay?.toString().orEmpty())
    var loadingNumber by remember { mutableStateOf(existing?.type == WalletType.Bank || existing?.type == WalletType.Card) }
    var numberUnavailable by remember { mutableStateOf(false) }

    LaunchedEffect(existing?.id) {
        if (existing != null && loadingNumber) {
            try {
                val saved = loadNumber(existing.id).orEmpty()
                if (existing.type == WalletType.Card) cardNumber = saved else bankNumber = saved
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                numberUnavailable = true
            } finally {
                loadingNumber = false
            }
        }
    }

    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val dirty = name != existing?.name.orEmpty() || type != (existing?.type ?: WalletType.Bank) ||
        !balance.text.contentEquals(initialBalance) || negativeBalance != ((existing?.balance ?: 0L) < 0) ||
        bankNumberEdited || cardNumberEdited ||
        !statement.text.contentEquals(existing?.statementDay?.toString().orEmpty()) ||
        !due.text.contentEquals(existing?.paymentDueDay?.toString().orEmpty())
    val requestDismiss = { if (dirty) confirmDiscard = true else onDismiss() }
    AppBackHandler(enabled = !saving && dirty, onBack = requestDismiss)
    if (confirmDiscard) {
        DiscardChangesDialog(onKeepEditing = { confirmDiscard = false }, onDiscard = onDismiss)
    }

    val isCard = type == WalletType.Card
    val showsNumber = type == WalletType.Bank || isCard
    val number = when (type) {
        WalletType.Bank -> bankNumber
        WalletType.Card -> cardNumber
        else -> ""
    }
    val numberEdited = when (type) {
        WalletType.Bank -> bankNumberEdited
        WalletType.Card -> cardNumberEdited
        else -> false
    }
    val statementDay = statement.text.toString().toIntOrNull()?.takeIf { it in 1..31 }
    val paymentDueDay = due.text.toString().toIntOrNull()?.takeIf { it in 1..31 }
    val invalidStatement = isCard && statement.text.isNotEmpty() && statementDay == null
    val invalidDue = isCard && due.text.isNotEmpty() && paymentDueDay == null
    val amount = ledger.parseAmount(balance.text.toString())?.let { if (negativeBalance) -it else it }
    val needsZeroCursor = shouldCollapseAmountZero(balance.text, balance.text, fractionDigits) &&
        (!balance.text.contentEquals("0") || balance.selection == androidx.compose.ui.text.TextRange.Zero)
    LaunchedEffect(needsZeroCursor) {
        if (needsZeroCursor && shouldCollapseAmountZero(balance.text, balance.text, fractionDigits)) {
            balance.edit {
                replace(0, length, "0")
                selection = androidx.compose.ui.text.TextRange(1)
            }
        }
    }
    val canSave = name.isNotBlank() && amount != null && !invalidStatement && !invalidDue && !loadingNumber

    BoxWithConstraints(modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        val density = LocalDensity.current
        var walletTypeChanged by remember { mutableStateOf(false) }
        var headerHeight by remember { mutableIntStateOf(0) }
        var formHeight by remember { mutableIntStateOf(0) }
        var saveHeight by remember { mutableIntStateOf(0) }
        var errorHeight by remember { mutableIntStateOf(0) }
        val occupiedHeight = with(density) {
            (headerHeight + formHeight + saveHeight + if (error == null) 0 else errorHeight).toDp()
        }
        // Reserve form padding, keypad padding, and the three gaps between key rows.
        val keySize = (maxHeight - occupiedHeight - 64.dp) / 4
        val keypadLayoutReady = headerHeight > 0 && formHeight > 0 && saveHeight > 0
        val showKeypad = keypadLayoutReady && !WindowInsets.isImeVisible
        val pinKeypad = keypadLayoutReady && keySize >= 48.dp
        val targetKeypadWidth = if (pinKeypad) {
            (keySize * 3 + 40.dp).coerceAtMost(250.dp)
        } else {
            184.dp
        }
        val animatedKeypadWidth by animateDpAsState(
            targetValue = targetKeypadWidth,
            animationSpec = if (walletTypeChanged) tween(durationMillis = 320) else snap(),
            label = "wallet keypad size"
        )
        // Use the measured width immediately on entry. Only a type selection enables animation.
        val keypadWidth = if (walletTypeChanged) animatedKeypadWidth else targetKeypadWidth
        val focusManager = LocalFocusManager.current
        val keyboard = LocalSoftwareKeyboardController.current
        val cardDetails = remember { BringIntoViewRequester() }
        var cardDetailsFocused by remember { mutableStateOf(false) }
        val ime = WindowInsets.ime
        val imeTarget = WindowInsets.imeAnimationTarget

        LaunchedEffect(isCard, cardDetailsFocused, density) {
            if (!isCard || !cardDetailsFocused) return@LaunchedEffect
            snapshotFlow { ime.getBottom(density) to imeTarget.getBottom(density) }
                .filter { (current, target) -> current == target }
                .collectLatest { cardDetails.bringIntoView() }
        }

        val keypad: @Composable (Modifier) -> Unit = { keypadModifier ->
            val decimal = balance.text.indexOf('.')
            val selection = balance.selection
            val decimalEnabled = activeField == ActiveField.Balance && fractionDigits > 0 && (decimal == -1 || decimal in selection.min until selection.max)
            val deleteEnabled = when (activeField) {
                ActiveField.Balance -> !balance.text.contentEquals("0") && selection.max > 0
                ActiveField.Statement -> statement.text.isNotEmpty()
                ActiveField.Due -> due.text.isNotEmpty()
            }
            TransactionKeypad(
                decimalEnabled = decimalEnabled,
                deleteEnabled = deleteEnabled,
                enabled = !saving,
                modifier = keypadModifier.padding(vertical = 8.dp),
                maxWidth = keypadWidth,
                onKey = { key ->
                    when (activeField) {
                        ActiveField.Balance -> applyTransactionAmountKey(balance, key, fractionDigits, isValidAmount)
                        ActiveField.Statement -> applyBillingDayKey(statement, key)
                        ActiveField.Due -> applyBillingDayKey(due, key)
                    }
                }
            )
        }

        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            LedgerEditorHeader(
                title = if (existing == null) "Add wallet" else "Edit wallet",
                onBack = requestDismiss,
                enabled = !saving,
                modifier = Modifier.onSizeChanged { headerHeight = it.height }
            )
            Column(
                modifier = Modifier.fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    Modifier.fillMaxWidth().onSizeChanged { formHeight = it.height },
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WalletTypePills(type, modifier = Modifier.padding(bottom = 8.dp)) { selected ->
                        if (type != selected) {
                            focusManager.clearFocus()
                            keyboard?.hide()
                            activeField = ActiveField.Balance
                            walletTypeChanged = true
                            type = selected
                        }
                    }
                    TransactionAmountInput(
                        amount = balance,
                        symbol = currency.symbol,
                        negative = negativeBalance,
                        currencyCode = currency.code,
                        decimalSeparator = decimalSeparator,
                        fractionDigits = fractionDigits,
                        zero = amount == 0L,
                        enabled = !saving,
                        focusRequester = amountFocus,
                        isValidAmount = isValidAmount,
                        label = if (existing == null) "Opening balance" else "Current balance",
                        onFocusChanged = { if (it.hasFocus) activeField = ActiveField.Balance },
                        leading = {
                            IconToggleButton(
                                checked = negativeBalance,
                                onCheckedChange = { negativeBalance = it },
                                enabled = !saving,
                                modifier = Modifier.size(48.dp).semantics {
                                    contentDescription = "Toggle balance sign"
                                    stateDescription = if (negativeBalance) "Negative" else "Positive"
                                }
                            ) {
                                val reducedMotion = rememberReducedMotion()
                                val toggleBg by animateColorAsState(
                                    targetValue = if (negativeBalance) DashboardInk.copy(alpha = 0.14f) else DashboardSurface,
                                    animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 1f, stiffness = 500f),
                                    label = "WalletSignToggleBg",
                                )
                                Box(
                                    Modifier.size(40.dp).background(toggleBg, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val ink = DashboardInk
                                    Canvas(Modifier.size(12.dp)) {
                                        val stroke = 2.dp.toPx()
                                        val plusY = size.height * 0.32f
                                        val minusY = size.height - stroke / 2
                                        val left = stroke / 2
                                        val right = size.width - left
                                        drawLine(ink, Offset(left, plusY), Offset(right, plusY), stroke)
                                        drawLine(
                                            ink,
                                            Offset(center.x, stroke / 2),
                                            Offset(center.x, plusY * 2 - stroke / 2),
                                            stroke
                                        )
                                        drawLine(ink, Offset(left, minusY), Offset(right, minusY), stroke)
                                    }
                                }
                            }
                        }
                    )
                    WalletField(
                        label = "Wallet name",
                        value = name,
                        onValueChange = { name = it },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        )
                    )

                    AnimatedVisibility(
                        visible = showsNumber,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(120)),
                    ) {
                        val detailsModifier = if (isCard) {
                            Modifier.bringIntoViewRequester(cardDetails)
                                .onFocusChanged { cardDetailsFocused = it.hasFocus }
                                .focusGroup()
                        } else {
                            Modifier
                        }
                        Column(detailsModifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (loadingNumber) {
                                LoadingSkeleton(if (isCard) "Loading card number" else "Loading account number") {
                                    SkeletonBlock(Modifier.fillMaxWidth().height(56.dp), DashboardCard)
                                }
                            } else {
                                WalletField(
                                    label = if (isCard) "Card number" else "Account number",
                                    value = number,
                                    onValueChange = { value ->
                                        if (isCard) {
                                            cardNumber = value.digitsOnly().take(19)
                                            cardNumberEdited = true
                                        } else {
                                            bankNumber = value.digitsOnly().take(34)
                                            bankNumberEdited = true
                                        }
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.NumberPassword,
                                        imeAction = if (isCard) ImeAction.Next else ImeAction.Done
                                    )
                                )
                            }
                            if (numberUnavailable && type == existing?.type && !numberEdited) {
                                Text(
                                    "Saved number is unavailable. Enter it again to replace it.",
                                    style = dashboardType(12, color = DashboardMuted)
                                )
                            }
                            AnimatedVisibility(
                                visible = isCard,
                                enter = fadeIn(tween(180)),
                                exit = fadeOut(tween(120)),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Monthly billing", style = dashboardType(15, medium = true))

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        WalletBillingDay(
                                            label = "Bill day",
                                            state = statement,
                                            imeAction = ImeAction.Next,
                                            modifier = Modifier.weight(1f),
                                            enabled = isCard && !saving,
                                            onFocused = {
                                                activeField = ActiveField.Statement
                                                keyboard?.hide()
                                            }
                                        )
                                        WalletBillingDay(
                                            label = "Due day",
                                            state = due,
                                            imeAction = ImeAction.Done,
                                            modifier = Modifier.weight(1f),
                                            enabled = isCard && !saving,
                                            onFocused = {
                                                activeField = ActiveField.Due
                                                keyboard?.hide()
                                            }
                                        )
                                    }
                                    Text("Repeats every month", style = dashboardType(12, color = DashboardMuted))
                                }
                            }
                        }
                    }
                }

                if (showKeypad && !pinKeypad) {
                    keypad(Modifier.align(Alignment.CenterHorizontally))
                }
            }

            if (error != null) {
                Text(
                    error,
                    Modifier.onSizeChanged { errorHeight = it.height }.padding(horizontal = 24.dp, vertical = 8.dp),
                    style = dashboardType(13, medium = true)
                )
            }
            if (showKeypad && pinKeypad) {
                keypad(Modifier.align(Alignment.CenterHorizontally))
            }

            LedgerEditorSaveButton(
                label = "Save wallet",
                saving = saving,
                onClick = {
                    if (amount != null && canSave) {
                        val activity = existing?.let { it.balance - it.openingBalance } ?: 0
                        val numberUpdate = number.takeIf { numberEdited || type != existing?.type }
                        onSave(
                            Wallet(
                                id = existing?.id ?: 0,
                                name = name.trim(),
                                type = type,
                                openingBalance = amount - activity,
                                numberEnding = existing?.numberEnding.takeIf { numberUpdate == null },
                                statementDay = statementDay.takeIf { isCard },
                                paymentDueDay = paymentDueDay.takeIf { isCard }
                            ),
                            numberUpdate
                        )
                    }
                },
                enabled = canSave,
                modifier = Modifier.onSizeChanged { saveHeight = it.height }
            )
        }
    }
}

@Composable
private fun WalletTypePills(
    type: WalletType,
    modifier: Modifier = Modifier,
    onSelect: (WalletType) -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth()
            .selectableGroup()
            .semantics { contentDescription = "Wallet type" },
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val reducedMotion = rememberReducedMotion()
        val colorSpec = if (reducedMotion) snap<Color>() else spring(dampingRatio = 1f, stiffness = 500f)
        WalletType.entries.forEach { option ->
            val selected = option == type
            val pillBg by animateColorAsState(if (selected) DashboardInk else DashboardCanvas, colorSpec, label = "WalletTypeBg")
            val pillBorder by animateColorAsState(if (selected) DashboardInk else DashboardBorder, colorSpec, label = "WalletTypeBorder")
            val pillInk by animateColorAsState(if (selected) DashboardCanvas else DashboardInk, colorSpec, label = "WalletTypeInk")
            Box(
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    .padding(vertical = 7.dp).clip(CircleShape)
                    .background(pillBg)
                    .border(1.dp, pillBorder, CircleShape)
                    .selectable(selected = selected, role = Role.RadioButton) { onSelect(option) }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                HomeIcon(
                    walletGlyph(option),
                    pillInk,
                    Modifier.size(14.dp)
                )
                Text(
                    option.name,
                    style = dashboardType(
                        12, medium = selected, color = pillInk
                    ),
                    textAlign = TextAlign.Center
                )
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun WalletBillingDay(
    label: String,
    state: TextFieldState,
    imeAction: ImeAction,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onFocused: () -> Unit,
) {
    val dayTextStyle = dashboardType(22, medium = true)
    InterceptPlatformTextInput(interceptor = { _, _ -> awaitCancellation() }) {
        androidx.compose.foundation.text.BasicTextField(
            state = state,
            modifier = modifier
                .fillMaxWidth()
                .onFocusChanged { if (it.isFocused) onFocused() }
                .semantics { contentDescription = label },
            enabled = enabled,
            textStyle = dayTextStyle,
            lineLimits = androidx.compose.foundation.text.input.TextFieldLineLimits.SingleLine,
            cursorBrush = androidx.compose.ui.graphics.SolidColor(DashboardInk),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                showKeyboardOnFocus = false,
                imeAction = imeAction,
            ),
            inputTransformation = androidx.compose.foundation.text.input.InputTransformation {
                // Keypad presses edit the state directly. Reject edits from the text field.
                if (changes.changeCount > 0) revertAllChanges()
            },
            decorator = { innerTextField ->
                androidx.compose.material3.Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = DashboardSurface,
                ) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text(label, style = dashboardType(12, color = DashboardInk))
                        Spacer(Modifier.height(2.dp))
                        Box {
                            if (state.text.isEmpty()) {
                                Text("1–31", style = dayTextStyle, color = DashboardMuted)
                            }
                            innerTextField()
                        }
                    }
                }
            }
        )
    }
}

private fun applyBillingDayKey(
    state: TextFieldState,
    key: String,
) {
    val text = state.text.toString()
    val selection = state.selection
    val deleting = key == "Backspace"
    val start = if (deleting && selection.collapsed) (selection.min - 1).coerceAtLeast(0) else selection.min
    val end = selection.max

    val candidate = if (deleting) {
        text.replaceRange(start, end, "")
    } else if (key != ".") {
        text.replaceRange(start, end, key)
    } else {
        text
    }

    val intVal = candidate.toIntOrNull()
    if (candidate.isNotEmpty() && (candidate.length > 2 || candidate.startsWith('0') || intVal == null || intVal !in 1..31)) {
        return
    }

    state.edit {
        if (deleting) {
            replace(start, end, "")
            this.selection = androidx.compose.ui.text.TextRange(start)
        } else if (key != ".") {
            replace(start, end, key)
            this.selection = androidx.compose.ui.text.TextRange(start + key.length)
        }
    }
}

@Composable
private fun WalletField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    suffix: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    error: String? = null,
    invalid: Boolean = false,
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label, style = dashboardType(13)) },
        placeholder = placeholder?.let { { Text(it, style = dashboardType(15, color = DashboardMuted)) } },
        suffix = suffix?.let { { Text(it, style = dashboardType(12, medium = true, color = DashboardMuted)) } },
        supportingText = error?.let { { Text(it, style = dashboardType(12)) } },
        singleLine = true,
        enabled = enabled,
        isError = invalid || error != null,
        textStyle = dashboardType(16),
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = keyboardOptions,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = DashboardInk,
            unfocusedBorderColor = DashboardBorder,
            cursorColor = DashboardInk,
            focusedLabelColor = DashboardInk,
            unfocusedLabelColor = DashboardMuted,
            errorLabelColor = DashboardInk,
            errorBorderColor = DashboardDanger,
            errorCursorColor = DashboardInk
        )
    )
}

private fun String.digitsOnly(): String = mapNotNull { it.digitToIntOrNull() }.joinToString("")
