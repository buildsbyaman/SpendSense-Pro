package com.buildsbyaman.spendsense.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.ui.theme.AppFont
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LedgerDatePickerDialog(
    chosenDate: LocalDate,
    onDismiss: () -> Unit,
    onSelect: (LocalDate) -> Unit,
    yearRange: IntRange = 1970..2100,
) {
    val isDark = LocalDashboardDark.current
    val state = rememberDatePickerState(
        initialSelectedDateMillis = chosenDate.takeIf { it.year in yearRange }
            ?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        yearRange = yearRange,
    )
    val pickerTypography = MaterialTheme.typography.let { current ->
        current.copy(
            headlineLarge = current.headlineLarge.copy(fontFamily = AppFont),
            titleSmall = current.titleSmall.copy(fontFamily = AppFont),
            bodyLarge = current.bodyLarge.copy(fontFamily = AppFont),
            bodyMedium = current.bodyMedium.copy(fontFamily = AppFont),
            labelLarge = current.labelLarge.copy(fontFamily = AppFont),
            labelMedium = current.labelMedium.copy(fontFamily = AppFont),
            labelSmall = current.labelSmall.copy(fontFamily = AppFont),
        )
    }
    val scheme = if (isDark) {
        darkColorScheme(
            primary = DashboardInk,
            onPrimary = DashboardCanvas,
            surface = DashboardCanvas,
            onSurface = DashboardInk,
            onSurfaceVariant = DashboardMuted,
            outline = DashboardMuted,
        )
    } else {
        lightColorScheme(
            primary = DashboardInk,
            onPrimary = DashboardCanvas,
            surface = DashboardCanvas,
            onSurface = DashboardInk,
            onSurfaceVariant = DashboardMuted,
            outline = DashboardMuted,
        )
    }
    MaterialTheme(colorScheme = scheme, typography = pickerTypography) {
        val colors = DatePickerDefaults.colors(containerColor = DashboardCanvas)
        SpendSenseDialog(onDismissRequest = onDismiss) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .widthIn(max = 384.dp),
                shape = RoundedCornerShape(26.dp),
                color = DashboardCanvas,
                border = BorderStroke(1.dp, DashboardBorder),
                shadowElevation = 16.dp,
            ) {
                Column(modifier = Modifier.padding(bottom = 14.dp)) {
                    DatePicker(state = state, colors = colors)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp)
                                .clip(CircleShape)
                                .background(DashboardInk.copy(alpha = 0.06f))
                                .clickable(role = Role.Button, onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Cancel", style = dashboardType(14, medium = true))
                        }
                        Button(
                            enabled = state.selectedDateMillis != null,
                            onClick = {
                                state.selectedDateMillis?.let {
                                    onSelect(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DashboardInk,
                                contentColor = DashboardCanvas,
                                disabledContainerColor = DashboardInk.copy(alpha = 0.12f),
                                disabledContentColor = DashboardMuted,
                            ),
                        ) {
                            Text("Select", style = dashboardType(14, medium = true, color = Color.Unspecified))
                        }
                    }
                }
            }
        }
    }
}
