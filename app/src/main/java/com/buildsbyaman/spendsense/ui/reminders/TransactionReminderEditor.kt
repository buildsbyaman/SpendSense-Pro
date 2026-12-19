package com.buildsbyaman.spendsense.ui.reminders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.finance.TransactionReminder
import com.buildsbyaman.spendsense.finance.TransactionReminderCadence
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.ui.components.DialogActionRow
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.LedgerDatePickerDialog
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.components.SpendSenseSwitch
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

@Composable
internal fun TransactionReminderEditor(
    existing: TransactionReminder?,
    onDismiss: () -> Unit,
    onSave: (TransactionReminder) -> Unit,
    onRemove: () -> Unit,
) {
    var label by rememberSaveable(existing?.id) { mutableStateOf(existing?.label.orEmpty()) }
    var type by rememberSaveable(existing?.id) { mutableStateOf(existing?.type ?: TransactionType.Expense) }
    var cadence by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.cadence ?: TransactionReminderCadence.Monthly)
    }
    var start by rememberSaveable(existing?.id) {
        mutableLongStateOf((existing?.firstDate ?: LocalDate.now()).toEpochDay())
    }
    var enabled by rememberSaveable(existing?.id) { mutableStateOf(existing?.enabled ?: true) }
    var dateOpen by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.ofEpochDay(start)
    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    Surface(
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .widthIn(max = 400.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = DashboardCanvas,
        border = BorderStroke(1.dp, DashboardBorder),
        shadowElevation = 16.dp,
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier.size(44.dp).background(DashboardSurface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    HomeIcon(HomeGlyph.Bell, DashboardInk, Modifier.size(20.dp))
                }
                Text(
                    if (existing == null) "Add transaction reminder" else "Edit transaction reminder",
                    modifier = Modifier.semantics { heading() },
                    style = dashboardType(22, medium = true),
                )
            }
            OutlinedTextField(
                value = label,
                onValueChange = { if (it.length <= 60) label = it },
                label = { Text("Reminder name", style = dashboardType(13)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = DashboardCard,
                textStyle = dashboardType(15, medium = true),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DashboardInk,
                    unfocusedBorderColor = DashboardBorder,
                    cursorColor = DashboardInk,
                    focusedLabelColor = DashboardInk,
                    unfocusedLabelColor = DashboardMuted,
                ),
            )
            ReminderChoices(
                title = "Transaction type",
                options = TransactionType.entries,
                selected = type,
                optionLabel = { it.name },
                onSelect = { type = it },
            )
            ReminderChoices(
                title = "Repeat",
                options = TransactionReminderCadence.entries,
                selected = cadence,
                optionLabel = { it.label },
                onSelect = { cadence = it },
            )
            Column {
                HorizontalDivider(color = DashboardBorder)
                NotificationValueRow(
                    label = "First date",
                    value = date.format(formatter),
                    onClick = { dateOpen = true },
                )
                HorizontalDivider(color = DashboardBorder)
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .toggleable(value = enabled, role = Role.Switch, onValueChange = { enabled = it }),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Enabled", Modifier.weight(1f), style = dashboardType(15))
                    SpendSenseSwitch(checked = enabled, labelPrefix = "RecurringReminder")
                }
            }
            DialogActionRow(
                onCancel = onDismiss,
                confirmLabel = "Save reminder",
                confirmEnabled = label.isNotBlank() && date.year in 1970..2100,
                onConfirm = {
                    onSave(
                        TransactionReminder(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            label = label.trim(),
                            type = type,
                            firstDate = date,
                            cadence = cadence,
                            enabled = enabled,
                        ),
                    )
                },
            )
            if (existing != null) {
                TextButton(onClick = onRemove, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Remove", style = dashboardType(14, medium = true, color = DashboardDanger))
                }
            }
        }
    }
    SpendSenseDialogHost(visible = dateOpen, onDismissRequest = { dateOpen = false }) {
        LedgerDatePickerDialog(
            chosenDate = date,
            onDismiss = { dateOpen = false },
            onSelect = { chosen -> start = chosen.toEpochDay(); dateOpen = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ReminderChoices(
    title: String,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = dashboardType(13, medium = true, color = DashboardMuted))
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) DashboardInk else DashboardSurface)
                        .border(1.dp, if (isSelected) DashboardInk else DashboardBorder, CircleShape)
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { onSelect(option) },
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        optionLabel(option),
                        style = dashboardType(
                            13,
                            medium = isSelected,
                            color = if (isSelected) DashboardCanvas else DashboardInk,
                        ),
                    )
                }
            }
        }
    }
}
