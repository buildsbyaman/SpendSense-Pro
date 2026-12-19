package com.buildsbyaman.spendsense.ui.subscriptions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Subscription
import com.buildsbyaman.spendsense.finance.SubscriptionCycle
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.ui.budgets.BudgetCategoryIcon
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.rememberDraftDismiss
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.LedgerDatePickerDialog
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialog
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.components.resolveCategoryColorArgb
import com.buildsbyaman.spendsense.ui.components.transactionCategoryGlyph
import com.buildsbyaman.spendsense.ui.components.walletGlyph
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
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private enum class SubscriptionDateField { Start, End }

@Composable
internal fun SubscriptionEditorDialog(
    ledger: Ledger,
    existing: Subscription?,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Subscription) -> Unit,
    defaultStartDate: LocalDate? = null,
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss,
    ) {
        SubscriptionEditorDialogContent(
            ledger = ledger,
            existing = existing,
            saving = saving,
            onDismiss = onDismiss,
            onSave = onSave,
            defaultStartDate = defaultStartDate,
        )
    }
}

@Composable
internal fun SubscriptionEditorDialogContent(
    ledger: Ledger,
    existing: Subscription?,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Subscription) -> Unit,
    defaultStartDate: LocalDate? = null,
) {
    val focusManager = LocalFocusManager.current
    val today = LocalDate.now()
    val initialStart = existing?.startDate ?: defaultStartDate ?: today
    val categories = remember(ledger, existing) {
        val options = ledger.categoryOptions(TransactionType.Expense)
        if (existing != null && options.none { it.equals(existing.category, ignoreCase = true) }) {
            listOf(existing.category) + options
        } else {
            options
        }
    }
    val isEditing = existing != null

    var name by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.name.orEmpty())
    }
    var cycle by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.cycle ?: SubscriptionCycle.Monthly)
    }
    var category by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.category ?: categories.singleOrNull())
    }
    var amount by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.let { ledger.amountForEditor(it.amount) }.orEmpty())
    }
    var walletId by rememberSaveable(existing?.id) {
        mutableStateOf(
            if (existing == null) {
                ledger.wallets.singleOrNull()?.id
            } else {
                // A deleted payment wallet must be explicitly replaced by the user.
                existing.walletId?.takeIf { id -> ledger.wallets.any { it.id == id } }
            },
        )
    }
    var active by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.active ?: true)
    }
    var startEpochDay by rememberSaveable(existing?.id, initialStart) {
        mutableLongStateOf(initialStart.toEpochDay())
    }
    var endEpochDay by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.endDate?.toEpochDay())
    }
    var showOptionalEnd by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.endDate != null)
    }
    var dateField by rememberSaveable { mutableStateOf<SubscriptionDateField?>(null) }

    val startDate = LocalDate.ofEpochDay(startEpochDay)
    val requestDismiss = rememberDraftDismiss(
        dirty = name != existing?.name.orEmpty() || cycle != (existing?.cycle ?: SubscriptionCycle.Monthly) ||
            category != (existing?.category ?: categories.singleOrNull()) ||
            amount != existing?.let { ledger.amountForEditor(it.amount) }.orEmpty() ||
            walletId != (if (existing == null) ledger.wallets.singleOrNull()?.id else
                existing.walletId?.takeIf { id -> ledger.wallets.any { it.id == id } }) ||
            active != (existing?.active ?: true) || startEpochDay != initialStart.toEpochDay() ||
            endEpochDay != existing?.endDate?.toEpochDay() || showOptionalEnd != (existing?.endDate != null),
        enabled = !saving,
        onDismiss = onDismiss,
    )
    val endDate = endEpochDay?.let(LocalDate::ofEpochDay)
    val dateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val decimalSeparator = remember { DecimalFormatSymbols.getInstance().decimalSeparator }
    val trimmedName = name.trim()
    val nameTooLong = trimmedName.length > 60
    val minorAmount = amount.trim().takeIf { entered ->
        entered.isNotEmpty() && entered.all { (it.isDigit() || it == '.' || it == decimalSeparator) }
    }?.let(ledger::parseAmount)?.takeIf { it > 0L }
    val invalidAmount = amount.isNotBlank() && minorAmount == null
    val invalidDates = endDate?.isBefore(startDate) == true
    val selectedCategory = category?.let { selected ->
        categories.firstOrNull { it.equals(selected, ignoreCase = true) }
    }
    val selectedWallet = walletId?.let { id -> ledger.wallets.firstOrNull { it.id == id } }
    val canSave = trimmedName.isNotEmpty() &&
        !nameTooLong &&
        selectedCategory != null &&
        minorAmount != null &&
        selectedWallet != null &&
        !invalidDates &&
        !saving

    val headerGlyph = if (selectedCategory != null) {
        transactionCategoryGlyph(
            selectedCategory,
            ledger.categoryIconKey(selectedCategory, TransactionType.Expense),
        )
    } else {
        HomeGlyph.Subscriptions
    }
    val headerColor = if (selectedCategory != null) {
        Color(
            resolveCategoryColorArgb(
                selectedCategory,
                ledger.categoryColorArgb(selectedCategory, TransactionType.Expense),
            ),
        )
    } else {
        DashboardInk
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .padding(horizontal = 20.dp)
            .widthIn(max = 440.dp),
        shape = RoundedCornerShape(26.dp),
        color = DashboardCanvas,
        border = BorderStroke(1.dp, DashboardBorder),
        shadowElevation = 16.dp,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier
                        .size(46.dp)
                        .background(DashboardInk.copy(alpha = 0.055f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    HomeIcon(headerGlyph, headerColor, Modifier.size(21.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        if (isEditing) "Edit subscription" else "New subscription",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(20, medium = true),
                    )
                    Text(
                        buildString {
                            append(selectedCategory ?: "Recurring expense")
                            append(" · ")
                            append(cycle.label)
                            if (isEditing && !active) append(" · Paused")
                        },
                        style = dashboardType(13, color = DashboardMuted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving,
                    singleLine = true,
                    isError = nameTooLong,
                    shape = DashboardCard,
                    label = {
                        Text(
                            "Subscription name",
                            style = dashboardType(13, color = Color.Unspecified),
                        )
                    },
                    placeholder = {
                        Text(
                            "e.g. Netflix, iCloud, Gym",
                            style = dashboardType(14, color = DashboardMuted),
                        )
                    },
                    textStyle = dashboardType(15),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DashboardInk,
                        unfocusedBorderColor = DashboardBorder,
                        errorBorderColor = DashboardDanger,
                        cursorColor = DashboardInk,
                        focusedLabelColor = DashboardInk,
                        unfocusedLabelColor = DashboardMuted,
                        errorLabelColor = DashboardDanger,
                    ),
                )
                if (nameTooLong) {
                    Text(
                        "Keep the name within 60 characters.",
                        style = dashboardType(12, color = DashboardDanger),
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    listOf(SubscriptionCycle.Weekly, SubscriptionCycle.Monthly),
                    listOf(SubscriptionCycle.Quarterly, SubscriptionCycle.Yearly),
                ).forEach { rowCycles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowCycles.forEach { option ->
                            val selected = cycle == option
                            val ink = if (selected) DashboardCanvas else DashboardInk
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 40.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) DashboardInk else DashboardCanvas)
                                    .border(1.dp, if (selected) DashboardInk else DashboardBorder, CircleShape)
                                    .selectable(selected = selected, enabled = !saving, role = Role.RadioButton) {
                                        focusManager.clearFocus()
                                        cycle = option
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(option.label, style = dashboardType(13, medium = true, color = ink))
                            }
                        }
                    }
                }
            }

            SubscriptionCategoryPicker(
                ledger = ledger,
                categories = categories,
                selected = selectedCategory,
                enabled = !saving,
            ) { chosen ->
                focusManager.clearFocus()
                category = chosen
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving,
                    singleLine = true,
                    isError = invalidAmount,
                    shape = DashboardCard,
                    label = {
                        Text(
                            "${cycle.label} amount",
                            style = dashboardType(13, color = Color.Unspecified),
                        )
                    },
                    prefix = { Text(ledger.unit.symbol, style = dashboardType(15)) },
                    textStyle = dashboardType(15),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (ledger.unit.digits > 0) KeyboardType.Decimal else KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DashboardInk,
                        unfocusedBorderColor = DashboardBorder,
                        errorBorderColor = DashboardDanger,
                        cursorColor = DashboardInk,
                        focusedLabelColor = DashboardInk,
                        unfocusedLabelColor = DashboardMuted,
                        errorLabelColor = DashboardDanger,
                    ),
                )
                if (invalidAmount) {
                    Text(
                        "Enter a valid amount greater than zero.",
                        style = dashboardType(12, color = DashboardDanger),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SubscriptionWalletPicker(
                    wallets = ledger.wallets,
                    selected = selectedWallet,
                    enabled = !saving,
                ) { chosen ->
                    focusManager.clearFocus()
                    walletId = chosen.id
                }
                if (ledger.wallets.isEmpty()) {
                    Text(
                        "Add a wallet in the Wallets tab before saving.",
                        style = dashboardType(12, color = DashboardDanger),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SubscriptionDateField(
                    label = "Starts on",
                    value = startDate.format(dateFormat),
                    enabled = !saving,
                    onClick = {
                        focusManager.clearFocus()
                        dateField = SubscriptionDateField.Start
                    },
                )
                if (showOptionalEnd || endDate != null) {
                    SubscriptionDateField(
                        label = "Ends on",
                        value = endDate?.format(dateFormat) ?: "Choose end date",
                        enabled = !saving,
                        onClick = {
                            focusManager.clearFocus()
                            dateField = SubscriptionDateField.End
                        },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (endDate == null && !showOptionalEnd) {
                            "Renews ${cycle.label.lowercase()} from start date."
                        } else {
                            "Renews ${cycle.label.lowercase()} until end date."
                        },
                        modifier = Modifier.weight(1f),
                        style = dashboardType(12, color = DashboardMuted),
                    )
                    TextButton(
                        onClick = {
                            if (showOptionalEnd || endDate != null) {
                                showOptionalEnd = false
                                endEpochDay = null
                            } else {
                                showOptionalEnd = true
                            }
                        },
                        enabled = !saving,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            if (showOptionalEnd || endDate != null) "Remove end date" else "Set end date",
                            style = dashboardType(12, medium = true),
                        )
                    }
                }
                if (invalidDates) {
                    Text(
                        "End date can’t be earlier than the start date.",
                        style = dashboardType(12, color = DashboardDanger),
                    )
                }
            }

            if (isEditing) {
                Row(
                    modifier = Modifier.fillMaxWidth().selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        true to "Active",
                        false to "Paused",
                    ).forEach { (isActiveOption, label) ->
                        val selected = active == isActiveOption
                        val ink = if (selected) DashboardCanvas else DashboardInk
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .background(if (selected) DashboardInk else DashboardCanvas)
                                .border(1.dp, if (selected) DashboardInk else DashboardBorder, CircleShape)
                                .selectable(selected = selected, enabled = !saving, role = Role.RadioButton) {
                                    focusManager.clearFocus()
                                    active = isActiveOption
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, style = dashboardType(13, medium = true, color = ink))
                        }
                    }
                }
            }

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
                        .clickable(enabled = !saving, role = Role.Button, onClick = requestDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", style = dashboardType(14, medium = true))
                }
                Button(
                    onClick = {
                        if (trimmedName.isNotEmpty() &&
                            !nameTooLong &&
                            selectedCategory != null &&
                            minorAmount != null &&
                            selectedWallet != null &&
                            !invalidDates
                        ) {
                            focusManager.clearFocus()
                            onSave(
                                Subscription(
                                    id = existing?.id ?: 0L,
                                    name = trimmedName,
                                    amount = minorAmount,
                                    category = selectedCategory,
                                    cycle = cycle,
                                    startDate = startDate,
                                    endDate = endDate,
                                    walletId = selectedWallet.id,
                                    active = active,
                                ),
                            )
                        }
                    },
                    enabled = canSave,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardInk,
                        contentColor = DashboardCanvas,
                        disabledContainerColor = DashboardInk.copy(alpha = 0.12f),
                        disabledContentColor = DashboardMuted,
                    ),
                ) {
                    Text(
                        if (saving) "Saving…" else if (isEditing) "Save" else "Create",
                        style = dashboardType(14, medium = true, color = Color.Unspecified),
                    )
                }
            }
        }
    }

    SpendSenseDialogHost(
        targetState = dateField,
        onDismissRequest = { dateField = null },
    ) { field ->
        LedgerDatePickerDialog(
            chosenDate = when (field) {
                SubscriptionDateField.Start -> startDate
                SubscriptionDateField.End -> endDate ?: startDate
            },
            onDismiss = { dateField = null },
            onSelect = { date ->
                when (field) {
                    SubscriptionDateField.Start -> startEpochDay = date.toEpochDay()
                    SubscriptionDateField.End -> endEpochDay = date.toEpochDay()
                }
                dateField = null
            },
            yearRange = 1..9999,
        )
    }
}

@Composable
internal fun DeleteSubscriptionDialog(
    subscription: Subscription,
    ledger: Ledger,
    saving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss,
    ) {
        DeleteSubscriptionDialogContent(
            subscription = subscription,
            ledger = ledger,
            saving = saving,
            onDismiss = onDismiss,
            onConfirm = onConfirm,
        )
    }
}

@Composable
internal fun DeleteSubscriptionDialogContent(
    subscription: Subscription,
    ledger: Ledger,
    saving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val dateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val color = Color(
        resolveCategoryColorArgb(
            subscription.category,
            ledger.categoryColorArgb(subscription.category, TransactionType.Expense),
        ),
    )
    val glyph = transactionCategoryGlyph(
        subscription.category,
        ledger.categoryIconKey(subscription.category, TransactionType.Expense),
    )
    val scheduleSummary = subscriptionScheduleSummary(subscription, dateFormat)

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
                        .size(46.dp)
                        .background(DashboardDanger.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    HomeIcon(HomeGlyph.Delete, DashboardDanger, Modifier.size(21.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "Delete ${subscription.name}?",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(20, medium = true),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${subscription.cycle.label} subscription will be removed.",
                        style = dashboardType(13, color = DashboardMuted),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(38.dp)
                        .background(DashboardCanvas, CircleShape)
                        .border(1.dp, DashboardBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    HomeIcon(glyph, color, Modifier.size(18.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(subscription.name, style = dashboardType(15, medium = true))
                    Text(
                        "${ledger.formatAmount(subscription.amount)} · $scheduleSummary",
                        style = dashboardType(12, color = DashboardMuted),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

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
                        .clickable(enabled = !saving, role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", style = dashboardType(14, medium = true))
                }
                Button(
                    onClick = onConfirm,
                    enabled = !saving,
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

@Composable
private fun SubscriptionCategoryPicker(
    ledger: Ledger,
    categories: List<String>,
    selected: String?,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(value = false) }
    val selectedColor = selected?.let {
        Color(resolveCategoryColorArgb(it, ledger.categoryColorArgb(it, TransactionType.Expense)))
    } ?: DashboardInk
    val selectedGlyph = selected?.let {
        transactionCategoryGlyph(it, ledger.categoryIconKey(it, TransactionType.Expense))
    } ?: HomeGlyph.Categories

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val pickerWidth = maxWidth
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .clip(DashboardCard)
                .background(DashboardCanvas)
                .border(1.dp, DashboardBorder, DashboardCard)
                .clickable(enabled = enabled && categories.isNotEmpty(), role = Role.Button) {
                    expanded = true
                }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .background(DashboardInk.copy(alpha = 0.055f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                HomeIcon(selectedGlyph, selectedColor, Modifier.size(17.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Expense category", style = dashboardType(12, color = DashboardMuted))
                Text(
                    selected ?: "Choose a category",
                    style = dashboardType(
                        14,
                        medium = selected != null,
                        color = if (selected != null) DashboardInk else DashboardMuted,
                    ),
                )
            }
            HomeIcon(HomeGlyph.ChevronDown, DashboardMuted, Modifier.size(16.dp))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(pickerWidth),
            containerColor = DashboardCanvas,
            shape = DashboardCard,
        ) {
            categories.forEach { name ->
                DropdownMenuItem(
                    text = { Text(name, style = dashboardType(14)) },
                    leadingIcon = { BudgetCategoryIcon(name, ledger) },
                    trailingIcon = if (name == selected) {
                        { HomeIcon(HomeGlyph.Check, DashboardInk, Modifier.size(18.dp)) }
                    } else null,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    onClick = {
                        onSelect(name)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun SubscriptionWalletPicker(
    wallets: List<Wallet>,
    selected: Wallet?,
    enabled: Boolean,
    onSelect: (Wallet) -> Unit,
) {
    var expanded by remember { mutableStateOf(value = false) }
    val hasWallets = wallets.isNotEmpty()
    val selectedGlyph = selected?.let(::walletGlyph) ?: HomeGlyph.Wallet

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val pickerWidth = maxWidth
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .clip(DashboardCard)
                .background(DashboardCanvas)
                .border(1.dp, DashboardBorder, DashboardCard)
                .clickable(enabled = enabled && hasWallets, role = Role.Button) {
                    expanded = true
                }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .background(DashboardInk.copy(alpha = 0.055f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                HomeIcon(
                    selectedGlyph,
                    if (selected != null) DashboardInk else DashboardMuted,
                    Modifier.size(17.dp),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Payment wallet", style = dashboardType(12, color = DashboardMuted))
                Text(
                    when {
                        selected != null -> selected.name
                        hasWallets -> "Choose a wallet"
                        else -> "No wallets available"
                    },
                    style = dashboardType(
                        14,
                        medium = selected != null,
                        color = if (selected != null) DashboardInk else DashboardMuted,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (hasWallets) {
                HomeIcon(HomeGlyph.ChevronDown, DashboardMuted, Modifier.size(16.dp))
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(pickerWidth),
            containerColor = DashboardCanvas,
            shape = DashboardCard,
        ) {
            wallets.forEach { wallet ->
                DropdownMenuItem(
                    text = { Text(wallet.name, style = dashboardType(14)) },
                    leadingIcon = {
                        Box(
                            Modifier.size(38.dp).background(DashboardInk.copy(alpha = 0.055f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            HomeIcon(walletGlyph(wallet), DashboardInk, Modifier.size(18.dp))
                        }
                    },
                    trailingIcon = if (wallet.id == selected?.id) {
                        { HomeIcon(HomeGlyph.Check, DashboardInk, Modifier.size(18.dp)) }
                    } else null,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    onClick = {
                        onSelect(wallet)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun SubscriptionDateField(
    label: String,
    value: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(DashboardCard)
            .background(DashboardCanvas)
            .border(1.dp, DashboardBorder, DashboardCard)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HomeIcon(HomeGlyph.Calendar, DashboardInk, Modifier.size(18.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = dashboardType(12, color = DashboardMuted))
            Text(value, style = dashboardType(14, medium = true))
        }
        HomeIcon(HomeGlyph.Chevron, DashboardMuted, Modifier.size(16.dp))
    }
}

@Preview(name = "Subscription editor dialog", showBackground = true, backgroundColor = 0xFFF8F7F5)
@Composable
private fun SubscriptionEditorDialogPreview() {
    val ledger = Ledger(
        currencyCode = "INR",
        wallets = listOf(
            Wallet(1L, "Everyday Card", WalletType.Card, 0L),
            Wallet(2L, "Main Bank", WalletType.Bank, 50_000L),
        ),
        transactions = emptyList(),
        currencySymbol = "₹",
    )
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        SubscriptionEditorDialogContent(
            ledger = ledger,
            existing = null,
            saving = false,
            onDismiss = {},
            onSave = {},
        )
    }
}

@Preview(name = "Delete subscription dialog dark", showBackground = true, backgroundColor = 0xFF1C1B1C)
@Composable
private fun DeleteSubscriptionDialogPreviewDark() {
    val ledger = Ledger("USD", emptyList(), emptyList(), currencySymbol = "$")
    val subscription = Subscription(
        id = 1L,
        name = "Netflix",
        amount = 1_599L,
        category = "Entertainment",
        cycle = SubscriptionCycle.Monthly,
        startDate = LocalDate.of(2026, 12, 10),
    )
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            DeleteSubscriptionDialogContent(
                subscription = subscription,
                ledger = ledger,
                saving = false,
                onDismiss = {},
                onConfirm = {},
            )
        }
    }
}
