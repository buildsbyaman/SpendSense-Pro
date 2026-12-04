package com.buildsbyaman.spendsense.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialog
import com.buildsbyaman.spendsense.ui.components.ordinalDay
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType

@Composable
internal fun MonthStartDialog(
    selectedDay: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss
    ) {
        MonthStartDialogContent(
            selectedDay = selectedDay,
            onDismiss = onDismiss,
            onSelect = onSelect
        )
    }
}

@Composable
private fun MonthStartDialogContent(
    selectedDay: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    val initialDay = selectedDay.coerceIn(1, 31)
    var draftDay by rememberSaveable(initialDay) { mutableIntStateOf(initialDay) }
    val weeks = remember { (1..31).chunked(7) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .widthIn(max = 400.dp),
        shape = RoundedCornerShape(26.dp),
        color = DashboardCanvas,
        border = BorderStroke(1.dp, DashboardBorder),
        shadowElevation = 16.dp
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .background(DashboardSurface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    HomeIcon(HomeGlyph.Calendar, DashboardInk, Modifier.size(21.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Start of month",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(22, medium = true)
                    )
                    Text(
                        "Choose day 1–31",
                        style = dashboardType(13, color = DashboardMuted)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "Starts on the ${ordinalDay(draftDay)}",
                    style = dashboardType(15, medium = true)
                )
                Text(
                    "Used by Home and Analytics. Shorter months use their last day.",
                    style = dashboardType(12, color = DashboardMuted)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                weeks.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        week.forEach { day ->
                            val isSelected = draftDay == day
                            val bg = if (isSelected) DashboardInk else DashboardInk.copy(alpha = 0.04f)
                            val fg = if (isSelected) DashboardCanvas else DashboardInk
                            val borderColor = if (isSelected) DashboardInk else DashboardBorder
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .background(bg)
                                    .border(1.dp, borderColor, CircleShape)
                                    .selectable(
                                        selected = isSelected,
                                        role = Role.RadioButton,
                                        onClick = { draftDay = day }
                                    )
                                    .semantics { contentDescription = "${ordinalDay(day)} of month" },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    day.toString(),
                                    style = dashboardType(14, medium = true, color = fg)
                                )
                            }
                        }
                        repeat(7 - week.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .clip(CircleShape)
                        .background(DashboardInk.copy(alpha = 0.06f))
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Cancel", style = dashboardType(14, medium = true))
                }
                val canSave = draftDay != initialDay
                Button(
                    onClick = { onSelect(draftDay) },
                    enabled = canSave,
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardInk,
                        contentColor = DashboardCanvas,
                        disabledContainerColor = DashboardInk.copy(alpha = 0.12f),
                        disabledContentColor = DashboardMuted
                    )
                ) {
                    Text("Save", style = dashboardType(14, medium = true, color = Color.Unspecified))
                }
            }
        }
    }
}

@Preview(name = "Month start dialog light", showBackground = true, backgroundColor = 0xFFF3F2F0)
@Composable
private fun MonthStartDialogPreviewLight() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Box(Modifier.padding(vertical = 24.dp)) {
            MonthStartDialogContent(
                selectedDay = 15,
                onDismiss = {},
                onSelect = {}
            )
        }
    }
}

@Preview(name = "Month start dialog dark", showBackground = true, backgroundColor = 0xFF1C1B1C)
@Composable
private fun MonthStartDialogPreviewDark() {
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Box(Modifier.padding(vertical = 24.dp)) {
                MonthStartDialogContent(
                    selectedDay = 31,
                    onDismiss = {},
                    onSelect = {}
                )
            }
        }
    }
}
