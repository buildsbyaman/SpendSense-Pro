package com.buildsbyaman.spendsense.demo

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.ui.components.NavTransitionSpringDamping
import com.buildsbyaman.spendsense.ui.components.NavTransitionSpringStiffness
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal val DemoDataToggleContentInset = 8.dp

@Composable
internal fun InlineDemoDataToggle(
    ledger: Ledger,
    onLedgerUpdated: (Ledger) -> Unit,
    onStatusMessage: (String) -> Unit,
    ink: Color,
    muted: Color,
    border: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    var enabled by remember {
        mutableStateOf(if (isPreview) false else DemoDataSupport.isDemoDataEnabled(context))
    }
    var busy by remember { mutableStateOf(false) }

    fun toggleDemoData() {
        if (busy || isPreview) return
        val previous = enabled
        val target = !previous
        enabled = target
        busy = true
        scope.launch {
            try {
                val updated = DemoDataSupport.setDemoData(
                    context = context,
                    currentLedger = ledger,
                    enable = target,
                )
                onLedgerUpdated(updated)
            } catch (cancelled: CancellationException) {
                enabled = previous
                throw cancelled
            } catch (_: Exception) {
                enabled = previous
                onStatusMessage("Couldn’t update demo data. Please try again.")
            } finally {
                busy = false
            }
        }
    }

    DemoDataToggleRow(
        enabled = enabled,
        busy = busy,
        ink = ink,
        muted = muted,
        border = border,
        onToggle = ::toggleDemoData,
        modifier = modifier,
    )
}

@Composable
private fun DemoDataToggleRow(
    enabled: Boolean,
    busy: Boolean,
    ink: Color,
    muted: Color,
    border: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(DashboardCard)
            .clickable(
                interactionSource = null,
                indication = ripple(color = ink),
                enabled = !busy,
                role = Role.Switch,
                onClick = onToggle,
            )
            .semantics {
                contentDescription = "Add demo data"
                stateDescription = if (enabled) "On" else "Off"
            }
            .padding(horizontal = DemoDataToggleContentInset, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "Add demo data",
                style = dashboardType(18, color = ink),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                when {
                    busy && enabled -> "Loading sample data…"
                    busy && !enabled -> "Restoring your data…"
                    enabled -> "Sample data active"
                    else -> "Load sample data"
                },
                style = dashboardType(12, color = muted),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        DemoSwitchPill(
            checked = enabled,
            ink = ink,
            border = border,
        )
    }
}

@Composable
private fun DemoSwitchPill(
    checked: Boolean,
    ink: Color,
    border: Color,
) {
    val reducedMotion = rememberReducedMotion()
    val spec = if (reducedMotion) {
        snap<Dp>()
    } else {
        spring(dampingRatio = NavTransitionSpringDamping, stiffness = NavTransitionSpringStiffness)
    }
    val colorSpec = if (reducedMotion) {
        snap<Color>()
    } else {
        spring(dampingRatio = 1f, stiffness = NavTransitionSpringStiffness)
    }
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        animationSpec = spec,
        label = "demoSwitchOffset",
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) ink else ink.copy(alpha = 0.08f),
        animationSpec = colorSpec,
        label = "demoSwitchTrack",
    )
    val trackBorder by animateColorAsState(
        targetValue = if (checked) ink else border,
        animationSpec = colorSpec,
        label = "demoSwitchBorder",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) DashboardCanvas else ink.copy(alpha = 0.72f),
        animationSpec = colorSpec,
        label = "demoSwitchThumb",
    )
    Box(
        modifier = Modifier
            .width(50.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, trackBorder, CircleShape)
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .size(20.dp)
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}

@Preview(name = "Demo toggle light", showBackground = true, backgroundColor = 0xFFF3F2F0)
@Composable
private fun DemoDataTogglePreviewLight() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            DemoDataToggleRow(
                enabled = true,
                busy = false,
                ink = DashboardInk,
                muted = DashboardMuted,
                border = DashboardBorder,
                onToggle = {},
            )
        }
    }
}

@Preview(name = "Demo toggle dark", showBackground = true, backgroundColor = 0xFF1C1B1C)
@Composable
private fun DemoDataTogglePreviewDark() {
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                DemoDataToggleRow(
                    enabled = false,
                    busy = false,
                    ink = DashboardInk,
                    muted = DashboardMuted,
                    border = DashboardBorder,
                    onToggle = {},
                )
            }
        }
    }
}
