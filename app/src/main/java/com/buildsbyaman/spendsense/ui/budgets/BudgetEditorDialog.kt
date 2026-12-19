package com.buildsbyaman.spendsense.ui.budgets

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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.finance.Budget
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.rememberDraftDismiss
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.LedgerDatePickerDialog
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialog
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.components.resolveCategoryColorArgb
import com.buildsbyaman.spendsense.ui.components.transactionCategoryGlyph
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

private enum class BudgetDateField { Start, End }

@Composable
internal fun BudgetEditorDialog(
    ledger: Ledger,
    existing: Budget?,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Budget) -> Unit,
    defaultStartDate: LocalDate? = null,
    defaultEndDate: LocalDate? = null,
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss,
    ) {
        BudgetEditorDialogContent(
            ledger = ledger,
            existing = existing,
            saving = saving,
            onDismiss = onDismiss,
            onSave = onSave,
            defaultStartDate = defaultStartDate,
            defaultEndDate = defaultEndDate,
        )
    }
}

@Composable
internal fun BudgetEditorDialogContent(
    ledger: Ledger,
    existing: Budget?,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Budget) -> Unit,
    defaultStartDate: LocalDate? = null,
    defaultEndDate: LocalDate? = null,
) {
    val focusManager = LocalFocusManager.current
    val today = LocalDate.now()
    val (currentStart, currentEnd) = ledger.reportingMonthRange(ledger.reportingMonth(today))
    val periodStart = defaultStartDate ?: currentStart
    val periodEnd = defaultEndDate ?: currentEnd
    val categories = remember(ledger, existing) { availableBudgetCategories(ledger, existing) }
    val isEditing = existing != null

    var category by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.category ?: categories.singleOrNull())
    }
    var amount by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.let { ledger.amountForEditor(it.amount) }.orEmpty())
    }
    var repeatsMonthly by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.repeatsMonthly ?: true)
    }
    var startEpochDay by rememberSaveable(existing?.id, periodStart) {
        mutableLongStateOf((existing?.startDate ?: periodStart).toEpochDay())
    }
    var endEpochDay by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.endDate?.toEpochDay())
    }
    var showOptionalEnd by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.endDate != null)
    }
    var dateField by rememberSaveable { mutableStateOf<BudgetDateField?>(null) }

    val startDate = LocalDate.ofEpochDay(startEpochDay)
    val requestDismiss = rememberDraftDismiss(
        dirty = category != (existing?.category ?: categories.singleOrNull()) ||
            amount != existing?.let { ledger.amountForEditor(it.amount) }.orEmpty() ||
            repeatsMonthly != (existing?.repeatsMonthly ?: true) ||
            startEpochDay != (existing?.startDate ?: periodStart).toEpochDay() ||
            endEpochDay != existing?.endDate?.toEpochDay() || showOptionalEnd != (existing?.endDate != null),
        enabled = !saving,
        onDismiss = onDismiss,
    )
    val endDate = endEpochDay?.let(LocalDate::ofEpochDay)
    val dateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val decimalSeparator = remember { DecimalFormatSymbols.getInstance().decimalSeparator }
    val minorAmount = amount.trim().takeIf { entered ->
        entered.isNotEmpty() && entered.all { it.isDigit() || it == '.' || it == decimalSeparator }
    }?.let(ledger::parseAmount)?.takeIf { it > 0L }
    val invalidAmount = amount.isNotBlank() && minorAmount == null
    val missingCustomEndDate = !repeatsMonthly && endDate == null
    val invalidDates = endDate?.isBefore(startDate) == true
    val selectedCategory = category?.let { name ->
        categories.firstOrNull { it.equals(name, ignoreCase = true) }
    }
    val canSave = selectedCategory != null &&
        minorAmount != null &&
        !missingCustomEndDate &&
        !invalidDates &&
        !saving

    val headerGlyph = if (selectedCategory != null) {
        transactionCategoryGlyph(
            selectedCategory,
            ledger.categoryIconKey(selectedCategory, TransactionType.Expense),
        )
    } else {
        HomeGlyph.Budget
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
                        if (isEditing) "Edit budget" else "New budget",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(20, medium = true),
                    )
                    Text(
                        buildString {
                            append(selectedCategory ?: "Expense budget")
                            append(if (repeatsMonthly) " · Every month" else " · Custom dates")
                        },
                        style = dashboardType(13, color = DashboardMuted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    true to "Every month",
                    false to "Custom dates",
                ).forEach { (monthlyOption, label) ->
                    val active = repeatsMonthly == monthlyOption
                    val ink = if (active) DashboardCanvas else DashboardInk
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .clip(CircleShape)
                            .background(if (active) DashboardInk else DashboardCanvas)
                            .border(1.dp, if (active) DashboardInk else DashboardBorder, CircleShape)
                            .selectable(selected = active, enabled = !saving, role = Role.RadioButton) {
                                if (repeatsMonthly != monthlyOption) {
                                    focusManager.clearFocus()
                                    repeatsMonthly = monthlyOption
                                    if (monthlyOption) {
                                        showOptionalEnd = false
                                        endEpochDay = null
                                    } else if (endDate == null || endDate.isBefore(startDate)) {
                                        endEpochDay = maxOf(startDate, periodEnd).toEpochDay()
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, style = dashboardType(13, medium = true, color = ink))
                    }
                }
            }

            BudgetCategoryPicker(
                ledger = ledger,
                categories = categories,
                selected = selectedCategory,
                enabled = !saving,
                onSelect = {
                    focusManager.clearFocus()
                    category = it
                },
            )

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
                            if (repeatsMonthly) "Monthly limit" else "Budget limit",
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

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BudgetField(
                    label = if (repeatsMonthly) "Starts from" else "Start date",
                    value = startDate.format(dateFormat),
                    enabled = !saving,
                    onClick = {
                        focusManager.clearFocus()
                        dateField = BudgetDateField.Start
                    },
                )
                if (!repeatsMonthly || showOptionalEnd || endDate != null) {
                    BudgetField(
                        label = if (repeatsMonthly) "Ends on" else "End date",
                        value = endDate?.format(dateFormat) ?: "Choose end date",
                        enabled = !saving,
                        onClick = {
                            focusManager.clearFocus()
                            dateField = BudgetDateField.End
                        },
                    )
                }
                if (repeatsMonthly) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (endDate == null && !showOptionalEnd) {
                                "Repeats every budget month."
                            } else {
                                "Repeats monthly until end date."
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
                }
                if (invalidDates) {
                    Text(
                        "End date can’t be earlier than the start date.",
                        style = dashboardType(12, color = DashboardDanger),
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
                        .clickable(enabled = !saving, role = Role.Button, onClick = requestDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", style = dashboardType(14, medium = true))
                }
                Button(
                    onClick = {
                        if (selectedCategory != null && minorAmount != null && !missingCustomEndDate && !invalidDates) {
                            focusManager.clearFocus()
                            onSave(
                                Budget(
                                    id = existing?.id ?: 0L,
                                    category = selectedCategory,
                                    amount = minorAmount,
                                    startDate = startDate,
                                    endDate = endDate,
                                    repeatsMonthly = repeatsMonthly,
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
                BudgetDateField.Start -> startDate
                BudgetDateField.End -> endDate ?: maxOf(startDate, periodEnd)
            },
            onDismiss = { dateField = null },
            onSelect = { date ->
                when (field) {
                    BudgetDateField.Start -> startEpochDay = date.toEpochDay()
                    BudgetDateField.End -> endEpochDay = date.toEpochDay()
                }
                dateField = null
            },
            yearRange = 1..9999,
        )
    }
}

@Composable
internal fun DeleteBudgetDialog(
    budget: Budget,
    ledger: Ledger,
    saving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss,
    ) {
        DeleteBudgetDialogContent(
            budget = budget,
            ledger = ledger,
            saving = saving,
            onDismiss = onDismiss,
            onConfirm = onConfirm,
        )
    }
}

@Composable
internal fun DeleteBudgetDialogContent(
    budget: Budget,
    ledger: Ledger,
    saving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val dateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val color = Color(
        resolveCategoryColorArgb(
            budget.category,
            ledger.categoryColorArgb(budget.category, TransactionType.Expense),
        ),
    )
    val glyph = transactionCategoryGlyph(
        budget.category,
        ledger.categoryIconKey(budget.category, TransactionType.Expense),
    )
    val scheduleSummary = budgetScheduleSummary(budget, dateFormat)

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
                        "Delete ${budget.category}?",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(20, medium = true),
                    )
                    Text(
                        if (budget.repeatsMonthly) {
                            "Monthly budget will be removed."
                        } else {
                            "Custom budget will be removed."
                        },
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
                    Text(budget.category, style = dashboardType(15, medium = true))
                    Text(
                        "${ledger.formatAmount(budget.amount)} · $scheduleSummary",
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
private fun BudgetCategoryPicker(
    ledger: Ledger,
    categories: List<String>,
    selected: String?,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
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
private fun BudgetField(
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

@Preview(name = "Budget editor dialog", showBackground = true, backgroundColor = 0xFFF8F7F5)
@Composable
private fun BudgetEditorDialogPreview() {
    val ledger = Ledger("INR", emptyList(), emptyList(), currencySymbol = "₹")
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        BudgetEditorDialogContent(
            ledger = ledger,
            existing = null,
            saving = false,
            onDismiss = {},
            onSave = {},
        )
    }
}

@Preview(name = "Delete budget dialog dark", showBackground = true, backgroundColor = 0xFF1C1B1C)
@Composable
private fun DeleteBudgetDialogPreviewDark() {
    val ledger = Ledger("USD", emptyList(), emptyList(), currencySymbol = "$")
    val budget = Budget(1L, "Food & drink", 45_000L, LocalDate.of(2026, 12, 1), repeatsMonthly = true)
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            DeleteBudgetDialogContent(
                budget = budget,
                ledger = ledger,
                saving = false,
                onDismiss = {},
                onConfirm = {},
            )
        }
    }
}
