package com.buildsbyaman.spendsense.ui.transactions

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.LedgerDatePickerDialog
import com.buildsbyaman.spendsense.ui.components.AppBackHandler
import com.buildsbyaman.spendsense.ui.components.DiscardChangesDialog
import com.buildsbyaman.spendsense.ui.components.LedgerEditorHeader
import com.buildsbyaman.spendsense.ui.components.LedgerEditorSaveButton
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.components.TransactionAmountInput
import com.buildsbyaman.spendsense.ui.components.TransactionIconButton
import com.buildsbyaman.spendsense.ui.components.TransactionKeypad
import com.buildsbyaman.spendsense.ui.components.applyTransactionAmountKey
import com.buildsbyaman.spendsense.ui.components.isValidLedgerAmount
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.components.shouldCollapseAmountZero
import com.buildsbyaman.spendsense.ui.components.transactionCategoryGlyph
import com.buildsbyaman.spendsense.ui.components.walletGlyph
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private val TransactionSidePadding = 24.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TransactionEditorScreen(
    ledger: Ledger,
    existing: Transaction?,
    saving: Boolean,
    error: String?,
    onBack: () -> Unit,
    onSave: (Transaction) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    initialType: TransactionType? = null,
    initialCategory: String? = null
) {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val existingDate = existing?.date?.atZone(zone)?.toLocalDate()
    val decimalSeparator = DecimalFormatSymbols.getInstance().decimalSeparator
    val currency = ledger.unit
    val fractionDigits = currency.digits
    var type by rememberSaveable { mutableStateOf(existing?.type ?: initialType ?: TransactionType.Expense) }
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    val initialAmount = remember(existing, ledger.currencyCode, decimalSeparator) {
        existing?.let { entry ->
            ledger.amountForEditor(entry.amount).map {
                if (it == decimalSeparator) '.' else it.digitToIntOrNull()?.digitToChar() ?: it
            }.joinToString("")
        } ?: "0"
    }
    val amount = rememberTextFieldState(initialText = initialAmount)
    val amountFocus = remember { FocusRequester() }
    var walletId by rememberSaveable { mutableLongStateOf(existing?.walletId ?: ledger.wallets.first().id) }
    var destinationId by rememberSaveable { mutableStateOf(existing?.destinationId) }
    var category by rememberSaveable {
        mutableStateOf(
            existing?.category
                ?: initialCategory?.takeIf { it in ledger.categoryOptions(type) }
                ?: ledger.categoryOptions(type).first()
        )
    }
    var epochDay by rememberSaveable { mutableLongStateOf((existingDate ?: today).toEpochDay()) }
    var calendarOpen by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val originalType = existing?.type ?: initialType ?: TransactionType.Expense
    val originalCategories = ledger.categoryOptions(originalType)
    val originalCategory = existing?.category ?: initialCategory?.takeIf { it in originalCategories }
        ?: originalCategories.first()
    val dirty = title != existing?.title.orEmpty() || type != originalType || category != originalCategory ||
        !amount.text.contentEquals(initialAmount) || walletId != (existing?.walletId ?: ledger.wallets.first().id) ||
        destinationId != existing?.destinationId || epochDay != (existingDate ?: today).toEpochDay()
    val requestBack = { if (dirty) confirmDiscard = true else onBack() }
    AppBackHandler(enabled = !saving && dirty && !calendarOpen && !confirmDelete, onBack = requestBack)
    if (confirmDiscard) {
        DiscardChangesDialog(onKeepEditing = { confirmDiscard = false }, onDiscard = onBack)
    }

    val chosenDate = LocalDate.ofEpochDay(epochDay)
    val wallet = ledger.wallets.firstOrNull { it.id == walletId }
    val isTransfer = type == TransactionType.Transfer
    val destinations = remember(ledger.wallets, walletId) { ledger.wallets.filterNot { it.id == walletId } }
    val destination = destinations.firstOrNull { it.id == destinationId }
    val categories = ledger.categoryOptions(type)
    val minorAmount = ledger.parseAmount(amount.text.toString())?.takeIf { it > 0 }
    val canSave = minorAmount != null && wallet != null && (!isTransfer || destination != null)
    val focusManager = LocalFocusManager.current

    val amountText = amount.text
    val needsZeroCursor = shouldCollapseAmountZero(amountText, amountText, fractionDigits) &&
        (!amountText.contentEquals("0") || amount.selection == TextRange.Zero)
    LaunchedEffect(needsZeroCursor) {
        if (needsZeroCursor && shouldCollapseAmountZero(amount.text, amount.text, fractionDigits)) {
            amount.edit {
                replace(0, length, "0")
                selection = TextRange(1)
            }
        }
    }

    val isValidAmount: (CharSequence) -> Boolean = { text ->
        isValidLedgerAmount(ledger, text, fractionDigits)
    }

    BoxWithConstraints(modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        val showKeypad = !WindowInsets.isImeVisible
        val pinKeypad = maxHeight >= if (isTransfer) 836.dp else 792.dp
        val keypad: @Composable (Modifier) -> Unit = { keypadModifier ->
            val decimal = amount.text.indexOf('.')
            val selection = amount.selection
            TransactionKeypad(
                decimalEnabled = fractionDigits > 0 && (decimal == -1 || decimal in selection.min until selection.max),
                deleteEnabled = !amount.text.contentEquals("0") && selection.max > 0,
                enabled = !saving,
                modifier = keypadModifier,
                onKey = { key ->
                    applyTransactionAmountKey(amount, key, fractionDigits, isValidAmount)
                    if (pinKeypad) amountFocus.requestFocus()
                }
            )
        }
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            LedgerEditorHeader(
                title = if (existing == null) "Add transaction" else "Edit transaction",
                onBack = requestBack,
                enabled = !saving,
                trailing = {
                    TransactionIconButton(
                        HomeGlyph.Calendar, "Open calendar", { calendarOpen = true },
                        enabled = !saving
                    )
                }
            )

            Column(
                Modifier.weight(1f).fillMaxWidth()
                    .padding(horizontal = TransactionSidePadding)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TransactionDates(today, chosenDate) { epochDay = it.toEpochDay() }

                Row(
                    Modifier.fillMaxWidth().selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TransactionType.entries.forEach { option ->
                        TransactionPill(
                            label = option.name,
                            selected = option == type,
                            onClick = {
                                if (type != option) {
                                    type = option
                                    category = ledger.categoryOptions(option).first()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            glyph = when (option) {
                                TransactionType.Expense -> HomeGlyph.Expense
                                TransactionType.Income -> HomeGlyph.Income
                                TransactionType.Transfer -> HomeGlyph.Transfer
                            }
                        )
                    }
                }

                TransactionAmountInput(
                    amount = amount,
                    symbol = currency.symbol,
                    currencyCode = currency.code,
                    decimalSeparator = decimalSeparator,
                    fractionDigits = fractionDigits,
                    zero = minorAmount == null,
                    enabled = !saving,
                    focusRequester = amountFocus,
                    isValidAmount = isValidAmount
                )

                TransactionChoices(
                    label = if (isTransfer) "From wallet" else "Wallet",
                    options = ledger.wallets,
                    selected = wallet,
                    display = Wallet::name,
                    glyph = ::walletGlyph
                ) {
                    walletId = it.id
                    if (destinationId == it.id) destinationId = null
                }
                val reducedMotion = rememberReducedMotion()
                AnimatedContent(
                    targetState = isTransfer,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(snap()) togetherWith fadeOut(snap())
                        } else {
                            fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
                        }
                    },
                    label = "TransactionTransferOrCategory",
                ) { transferMode ->
                    if (transferMode) {
                        if (destinations.isEmpty()) {
                            Text("Transfers require two wallets.", style = dashboardType(13, color = DashboardMuted))
                        } else {
                            TransactionChoices(
                                label = "To wallet",
                                options = destinations,
                                selected = destination,
                                display = Wallet::name,
                                glyph = ::walletGlyph
                            ) { destinationId = it.id }
                        }
                    } else {
                        TransactionChoices(
                            label = "Category",
                            options = if (category in categories) categories else categories + category,
                            selected = category,
                            display = { it },
                            glyph = { item -> transactionCategoryGlyph(item, ledger.categoryIconKey(item, type)) },
                            onSelect = { category = it }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving,
                    label = { Text("Title or note (optional)", style = dashboardType(13)) },
                    textStyle = dashboardType(16),
                    singleLine = true,
                    shape = DashboardCard,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DashboardInk,
                        unfocusedBorderColor = DashboardBorder,
                        cursorColor = DashboardInk,
                        focusedLabelColor = DashboardInk,
                        unfocusedLabelColor = DashboardMuted
                    )
                )
                if (existing != null) {
                    TextButton(
                        onClick = { confirmDelete = true },
                        enabled = !saving,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Delete transaction", style = dashboardType(13, medium = true))
                    }
                }
                AnimatedVisibility(
                    visible = showKeypad && !pinKeypad,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    enter = expandVertically(spring(dampingRatio = 0.92f, stiffness = 420f)) + fadeIn(),
                    exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
                ) {
                    keypad(Modifier.padding(top = 8.dp))
                }
            }

            if (error != null) {
                Text(
                    error,
                    Modifier.padding(horizontal = TransactionSidePadding).padding(top = 4.dp),
                    style = dashboardType(13, medium = true)
                )
            }
            AnimatedVisibility(
                visible = showKeypad && pinKeypad,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                enter = expandVertically(spring(dampingRatio = 0.92f, stiffness = 420f)) + fadeIn(),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
            ) {
                keypad(Modifier.padding(top = 8.dp, bottom = 2.dp))
            }
            LedgerEditorSaveButton(
                label = "Save transaction",
                saving = saving,
                onClick = {
                    if (minorAmount != null && wallet != null && canSave) {
                        focusManager.clearFocus()
                        val timestamp = when (chosenDate) {
                            existingDate -> requireNotNull(existing).date
                            LocalDate.now(zone) -> Instant.now()
                            else -> chosenDate.atStartOfDay(zone).toInstant()
                        }
                        onSave(
                            Transaction(
                                id = existing?.id ?: 0,
                                title = title.trim().ifEmpty { category },
                                amount = minorAmount,
                                type = type,
                                category = category,
                                date = timestamp,
                                walletId = wallet.id,
                                destinationId = destination?.id.takeIf { isTransfer }
                            )
                        )
                    }
                },
                enabled = canSave
            )
        }
    }

    SpendSenseDialogHost(
        visible = calendarOpen,
        onDismissRequest = { calendarOpen = false },
    ) {
        LedgerDatePickerDialog(
            chosenDate = chosenDate,
            onDismiss = { calendarOpen = false },
            onSelect = {
                epochDay = it.toEpochDay()
                calendarOpen = false
            },
            yearRange = 1..9999,
        )
    }

    SpendSenseDialogHost(
        visible = confirmDelete,
        onDismissRequest = { confirmDelete = false },
    ) {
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .background(DashboardDanger.copy(alpha = 0.14f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(HomeGlyph.Delete, DashboardDanger, Modifier.size(20.dp))
                    }
                    Text(
                        "Delete transaction?",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(20, medium = true),
                    )
                }
                Text(
                    "This will also reverse its effect on your wallet balances.",
                    style = dashboardType(14, color = DashboardMuted),
                )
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
                            .clickable(role = Role.Button, onClick = { confirmDelete = false }),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Cancel", style = dashboardType(14, medium = true))
                    }
                    Button(
                        onClick = {
                            confirmDelete = false
                            onDelete()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DashboardDanger,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text("Delete", style = dashboardType(14, medium = true, color = Color.Unspecified))
                    }
                }
            }
        }
    }
}
