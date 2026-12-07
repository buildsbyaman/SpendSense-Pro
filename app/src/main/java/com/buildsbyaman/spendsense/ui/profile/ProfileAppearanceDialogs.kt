package com.buildsbyaman.spendsense.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.platform.DisplayRefreshCapability
import com.buildsbyaman.spendsense.platform.DisplayRefreshRateMode
import com.buildsbyaman.spendsense.platform.inspectDisplayRefreshCapability
import com.buildsbyaman.spendsense.preferences.ProfileAppearance
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialog
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType

@Composable
internal fun AppearanceDialog(
    selected: ProfileAppearance,
    onDismiss: () -> Unit,
    onSelect: (ProfileAppearance) -> Unit
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss
    ) {
        AppearanceDialogContent(
            selected = selected,
            onDismiss = onDismiss,
            onSelect = onSelect
        )
    }
}

@Composable
private fun AppearanceDialogContent(
    selected: ProfileAppearance,
    onDismiss: () -> Unit,
    onSelect: (ProfileAppearance) -> Unit
) {
    var draft by rememberSaveable(selected) { mutableStateOf(selected) }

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
                    HomeIcon(HomeGlyph.Appearance, DashboardInk, Modifier.size(21.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Appearance",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(22, medium = true)
                    )
                    Text(
                        "Choose how SpendSense Pro looks",
                        style = dashboardType(13, color = DashboardMuted)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AppearanceOptionRow(
                    appearance = ProfileAppearance.System,
                    subtitle = "Follows device theme",
                    selected = draft == ProfileAppearance.System,
                    onClick = { draft = ProfileAppearance.System }
                )
                AppearanceOptionRow(
                    appearance = ProfileAppearance.Light,
                    subtitle = "Warm paper canvas",
                    selected = draft == ProfileAppearance.Light,
                    onClick = { draft = ProfileAppearance.Light }
                )
                AppearanceOptionRow(
                    appearance = ProfileAppearance.Dark,
                    subtitle = "Deep charcoal surface",
                    selected = draft == ProfileAppearance.Dark,
                    onClick = { draft = ProfileAppearance.Dark }
                )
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
                val canSave = draft != selected
                Button(
                    onClick = { onSelect(draft) },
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

@Composable
private fun AppearanceOptionRow(
    appearance: ProfileAppearance,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (selected) DashboardInk else DashboardCanvas
    val fg = if (selected) DashboardCanvas else DashboardInk
    val sub = if (selected) DashboardCanvas.copy(alpha = 0.72f) else DashboardMuted
    val border = if (selected) DashboardInk else DashboardBorder

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(DashboardCard)
            .background(bg)
            .border(1.dp, border, DashboardCard)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AppearanceSwatch(appearance, selected)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(appearance.name, style = dashboardType(15, medium = true, color = fg))
            Text(subtitle, style = dashboardType(12, color = sub))
        }
        if (selected) {
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(DashboardCanvas.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("Selected", style = dashboardType(11, medium = true, color = DashboardCanvas))
            }
        }
    }
}

@Composable
private fun AppearanceSwatch(appearance: ProfileAppearance, selected: Boolean) {
    val lightCanvas = Color(0xFFF8F7F5)
    val darkCanvas = Color(0xFF1C1B1C)
    val ringColor = if (selected) DashboardCanvas.copy(alpha = 0.35f) else DashboardBorder
    Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .border(1.5.dp, ringColor, CircleShape)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            when (appearance) {
                ProfileAppearance.Light -> {
                    drawCircle(lightCanvas)
                    drawCircle(Color(0xFFDCD0F0), radius = size.minDimension * 0.22f)
                }
                ProfileAppearance.Dark -> {
                    drawCircle(darkCanvas)
                    drawCircle(Color(0xFF4D3E65), radius = size.minDimension * 0.22f)
                }
                ProfileAppearance.System -> {
                    drawArc(
                        color = lightCanvas,
                        startAngle = 90f,
                        sweepAngle = 180f,
                        useCenter = true
                    )
                    drawArc(
                        color = darkCanvas,
                        startAngle = -90f,
                        sweepAngle = 180f,
                        useCenter = true
                    )
                }
            }
        }
    }
}

@Preview(name = "Appearance dialog light", showBackground = true, backgroundColor = 0xFFF3F2F0)
@Composable
private fun AppearanceDialogPreviewLight() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Box(Modifier.padding(vertical = 24.dp)) {
            AppearanceDialogContent(
                selected = ProfileAppearance.System,
                onDismiss = {},
                onSelect = {}
            )
        }
    }
}

@Preview(name = "Appearance dialog dark", showBackground = true, backgroundColor = 0xFF1C1B1C)
@Composable
private fun AppearanceDialogPreviewDark() {
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Box(Modifier.padding(vertical = 24.dp)) {
                AppearanceDialogContent(
                    selected = ProfileAppearance.Dark,
                    onDismiss = {},
                    onSelect = {}
                )
            }
        }
    }
}

@Composable
internal fun RefreshRateDialog(
    selected: DisplayRefreshRateMode,
    onDismiss: () -> Unit,
    onSelect: (DisplayRefreshRateMode) -> Unit,
) {
    val context = LocalContext.current
    val capability = remember(context) { inspectDisplayRefreshCapability(context) }
    SpendSenseDialog(
        onDismissRequest = onDismiss,
    ) {
        RefreshRateDialogContent(
            selected = selected,
            capability = capability,
            onDismiss = onDismiss,
            onSelect = onSelect,
        )
    }
}

@Composable
private fun RefreshRateDialogContent(
    selected: DisplayRefreshRateMode,
    capability: DisplayRefreshCapability,
    onDismiss: () -> Unit,
    onSelect: (DisplayRefreshRateMode) -> Unit,
) {
    var draft by rememberSaveable(selected) { mutableStateOf(selected) }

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
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .background(DashboardSurface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    HomeIcon(HomeGlyph.RefreshRate, DashboardInk, Modifier.size(21.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Refresh rate",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(22, medium = true),
                    )
                    Text(
                        "Control scrolling & animation smoothness",
                        style = dashboardType(13, color = DashboardMuted),
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    capability.summaryText(),
                    style = dashboardType(14, medium = true),
                )
                val note = when {
                    draft == DisplayRefreshRateMode.System ->
                        "Uses Android’s adaptive refresh rate for motion and idle screens."
                    !capability.supports90Hz ->
                        "This display currently reports ${capability.maxSupportedHz} Hz. High refresh targets activate on 90/120 Hz panels."
                    draft == DisplayRefreshRateMode.Hz90 && !capability.supportedRatesHz.contains(90) && capability.supports120Hz ->
                        "Panel switches between 60 & 120 Hz; SpendSense Pro prioritizes smooth high-refresh animations."
                    else ->
                        "Targets ${draft.shortBadge} for transitions, lists, charts, and navigation gestures."
                }
                Text(
                    note,
                    style = dashboardType(12, color = DashboardMuted),
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DisplayRefreshRateMode.entries.forEach { mode ->
                    RefreshRateOptionRow(
                        mode = mode,
                        selected = draft == mode,
                        onClick = { draft = mode },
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
                        .heightIn(min = 50.dp)
                        .clip(CircleShape)
                        .background(DashboardInk.copy(alpha = 0.06f))
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", style = dashboardType(14, medium = true))
                }
                val canSave = draft != selected
                Button(
                    onClick = { onSelect(draft) },
                    enabled = canSave,
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardInk,
                        contentColor = DashboardCanvas,
                        disabledContainerColor = DashboardInk.copy(alpha = 0.12f),
                        disabledContentColor = DashboardMuted,
                    ),
                ) {
                    Text("Save", style = dashboardType(14, medium = true, color = Color.Unspecified))
                }
            }
        }
    }
}

@Composable
private fun RefreshRateOptionRow(
    mode: DisplayRefreshRateMode,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) DashboardInk else DashboardCanvas
    val fg = if (selected) DashboardCanvas else DashboardInk
    val sub = if (selected) DashboardCanvas.copy(alpha = 0.72f) else DashboardMuted
    val border = if (selected) DashboardInk else DashboardBorder
    val badgeBg = if (selected) DashboardCanvas.copy(alpha = 0.16f) else DashboardSurface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(DashboardCard)
            .background(bg)
            .border(1.dp, border, DashboardCard)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(badgeBg)
                .border(
                    1.dp,
                    if (selected) DashboardCanvas.copy(alpha = 0.25f) else DashboardBorder,
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            val glyphText = when (mode) {
                DisplayRefreshRateMode.Hz90 -> "90"
                DisplayRefreshRateMode.Hz120 -> "120"
                DisplayRefreshRateMode.System -> "Auto"
            }
            Text(glyphText, style = dashboardType(11, medium = true, color = fg))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(mode.label, style = dashboardType(15, medium = true, color = fg))
            Text(mode.subtitle, style = dashboardType(12, color = sub))
        }
        if (selected) {
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(DashboardCanvas.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text("Selected", style = dashboardType(11, medium = true, color = DashboardCanvas))
            }
        }
    }
}

@Preview(name = "Refresh rate dialog light", showBackground = true, backgroundColor = 0xFFF3F2F0)
@Composable
private fun RefreshRateDialogPreviewLight() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Box(Modifier.padding(vertical = 24.dp)) {
            RefreshRateDialogContent(
                selected = DisplayRefreshRateMode.Hz90,
                capability = DisplayRefreshCapability(
                    supportedRatesHz = listOf(60, 90, 120),
                    activeRateHz = 90,
                    maxSupportedHz = 120,
                    supportsArr = true,
                ),
                onDismiss = {},
                onSelect = {},
            )
        }
    }
}

@Preview(name = "Refresh rate dialog dark", showBackground = true, backgroundColor = 0xFF1C1B1C)
@Composable
private fun RefreshRateDialogPreviewDark() {
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Box(Modifier.padding(vertical = 24.dp)) {
                RefreshRateDialogContent(
                    selected = DisplayRefreshRateMode.Hz120,
                    capability = DisplayRefreshCapability(
                        supportedRatesHz = listOf(60, 90, 120),
                        activeRateHz = 120,
                        maxSupportedHz = 120,
                        supportsArr = true,
                    ),
                    onDismiss = {},
                    onSelect = {},
                )
            }
        }
    }
}
