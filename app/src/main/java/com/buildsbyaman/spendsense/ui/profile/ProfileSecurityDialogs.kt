package com.buildsbyaman.spendsense.ui.profile

import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.buildsbyaman.spendsense.demo.DemoDataToggleContentInset
import com.buildsbyaman.spendsense.demo.InlineDemoDataToggle
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.platform.isDeviceLockConfigured
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialog
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType

@Composable
internal fun AppLockDialog(
    enabled: Boolean,
    onDismiss: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onToggle: (Boolean, (Boolean, String?) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var deviceSecure by remember(context) { mutableStateOf(isDeviceLockConfigured(context)) }
    var verifying by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                deviceSecure = isDeviceLockConfigured(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SpendSenseDialog(
        onDismissRequest = { if (!verifying) onDismiss() }
    ) {
        AppLockDialogContent(
            enabled = enabled,
            deviceSecure = deviceSecure,
            verifying = verifying,
            errorMessage = errorMessage,
            onDismiss = { if (!verifying) onDismiss() },
            onOpenSecuritySettings = onOpenSecuritySettings,
            onConfirmToggle = {
                if (!verifying) {
                    verifying = true
                    errorMessage = null
                    onToggle(!enabled) { ok, err ->
                        verifying = false
                        if (!ok) {
                            errorMessage = err
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun AppLockDialogContent(
    enabled: Boolean,
    deviceSecure: Boolean,
    verifying: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onConfirmToggle: () -> Unit
) {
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
                    HomeIcon(HomeGlyph.Lock, DashboardInk, Modifier.size(20.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "App lock",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(22, medium = true)
                    )
                    Text(
                        "Protect SpendSense Pro when you leave",
                        style = dashboardType(13, color = DashboardMuted)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Current status", style = dashboardType(12, medium = true, color = DashboardMuted))
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(if (enabled) DashboardInk else DashboardSurface)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            if (enabled) "On" else "Off",
                            style = dashboardType(11, medium = true, color = if (enabled) DashboardCanvas else DashboardInk)
                        )
                    }
                }
                Text(
                    "Uses your Android fingerprint, face unlock, or device PIN when opening SpendSense Pro or returning from the background.",
                    style = dashboardType(13, color = DashboardInk)
                )
            }

            if (!deviceSecure) {
                Text(
                    "Set up a screen lock (PIN, pattern, password, or biometric) in Android Settings before turning on App lock.",
                    style = dashboardType(12, medium = true, color = DashboardDanger)
                )
            } else if (errorMessage != null) {
                Text(
                    errorMessage,
                    style = dashboardType(12, medium = true, color = DashboardDanger)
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
                        .clickable(enabled = !verifying, role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Cancel", style = dashboardType(14, medium = true))
                }
                Button(
                    onClick = if (deviceSecure) onConfirmToggle else onOpenSecuritySettings,
                    enabled = !verifying,
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardInk,
                        contentColor = DashboardCanvas,
                        disabledContainerColor = DashboardInk.copy(alpha = 0.12f),
                        disabledContentColor = DashboardMuted
                    )
                ) {
                    val label = when {
                        verifying -> "Verifying…"
                        !deviceSecure -> "Settings"
                        enabled -> "Turn off"
                        else -> "Turn on"
                    }
                    Text(label, style = dashboardType(14, medium = true, color = Color.Unspecified))
                }
            }
        }
    }
}

@Composable
internal fun HelpFeedbackDialog(
    developerUnlocked: Boolean = false,
    ledger: Ledger? = null,
    onLedgerUpdated: (Ledger) -> Unit = {},
    onStatusMessage: (String) -> Unit = {},
    onStartGuide: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onOpenFeedback: () -> Unit,
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss
    ) {
        HelpFeedbackDialogContent(
            developerUnlocked = developerUnlocked,
            ledger = ledger,
            onLedgerUpdated = onLedgerUpdated,
            onStatusMessage = onStatusMessage,
            onStartGuide = onStartGuide,
            onDismiss = onDismiss,
            onOpenFeedback = onOpenFeedback,
        )
    }
}

@Composable
private fun HelpFeedbackDialogContent(
    developerUnlocked: Boolean = false,
    ledger: Ledger? = null,
    onLedgerUpdated: (Ledger) -> Unit = {},
    onStatusMessage: (String) -> Unit = {},
    onStartGuide: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onOpenFeedback: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .widthIn(max = 420.dp),
        shape = RoundedCornerShape(26.dp),
        color = DashboardCanvas,
        border = BorderStroke(1.dp, DashboardBorder),
        shadowElevation = 16.dp
    ) {
        val contentInset = 24.dp
        Column(
            modifier = Modifier
                .padding(vertical = contentInset)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = contentInset),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .background(DashboardSurface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    HomeIcon(HomeGlyph.Help, DashboardInk, Modifier.size(20.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Help & feedback",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(22, medium = true)
                    )
                    Text(
                        "Basic guides & Play Store feedback",
                        style = dashboardType(13, color = DashboardMuted)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = contentInset),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Basic guides", style = dashboardType(13, medium = true, color = DashboardMuted))
                HelpGuideItem(
                    title = "1. Set up wallets",
                    description = "Open Wallets to add bank, cash, or card accounts with opening balances."
                )
                HelpGuideItem(
                    title = "2. Track activity",
                    description = "Tap + to record income, expenses, or transfers between wallets."
                )
                HelpGuideItem(
                    title = "3. Review & edit",
                    description = "Use History and Analytics to inspect totals or tap any entry to edit."
                )
                HelpGuideItem(
                    title = "4. Backup & restore",
                    description = "Save an encrypted full backup in Profile and keep its password for Restore."
                )
                if (onStartGuide != null) {
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(DashboardSurface)
                            .clickable(role = Role.Button, onClick = onStartGuide)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(DashboardCanvas, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            HomeIcon(HomeGlyph.Compass, DashboardInk, Modifier.size(18.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Take interactive UI tour", style = dashboardType(14, medium = true))
                            Text(
                                "Walk through Home, Wallets, History & Profile",
                                style = dashboardType(12, color = DashboardMuted),
                            )
                        }
                        HomeIcon(HomeGlyph.Chevron, DashboardMuted, Modifier.size(16.dp))
                    }
                }
            }

            if (developerUnlocked && ledger != null) {
                HorizontalDivider(Modifier.padding(horizontal = contentInset), color = DashboardBorder)
                InlineDemoDataToggle(
                    ledger = ledger,
                    onLedgerUpdated = onLedgerUpdated,
                    onStatusMessage = onStatusMessage,
                    ink = DashboardInk,
                    muted = DashboardMuted,
                    border = DashboardBorder,
                    modifier = Modifier.padding(horizontal = contentInset - DemoDataToggleContentInset),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = contentInset),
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
                    Text("Close", style = dashboardType(14, medium = true))
                }
                Button(
                    onClick = onOpenFeedback,
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardInk,
                        contentColor = DashboardCanvas
                    )
                ) {
                    Text("Play Store", style = dashboardType(14, medium = true, color = Color.Unspecified))
                }
            }
        }
    }
}

@Composable
private fun HelpGuideItem(
    title: String,
    description: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = dashboardType(14, medium = true))
        Text(description, style = dashboardType(12, color = DashboardMuted))
    }
}

@Preview(name = "Help & feedback dialog light", showBackground = true, backgroundColor = 0xFFF3F2F0)
@Composable
private fun HelpFeedbackDialogPreviewLight() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Box(Modifier.padding(vertical = 24.dp)) {
            HelpFeedbackDialogContent(
                onDismiss = {},
                onOpenFeedback = {}
            )
        }
    }
}

@Preview(name = "Help & feedback dialog dark", showBackground = true, backgroundColor = 0xFF1C1B1C)
@Composable
private fun HelpFeedbackDialogPreviewDark() {
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Box(Modifier.padding(vertical = 24.dp)) {
                HelpFeedbackDialogContent(
                    onDismiss = {},
                    onOpenFeedback = {}
                )
            }
        }
    }
}

@Preview(name = "App lock dialog light", showBackground = true, backgroundColor = 0xFFF3F2F0)
@Composable
private fun AppLockDialogPreviewLight() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Box(Modifier.padding(vertical = 24.dp)) {
            AppLockDialogContent(
                enabled = false,
                deviceSecure = true,
                verifying = false,
                errorMessage = null,
                onDismiss = {},
                onOpenSecuritySettings = {},
                onConfirmToggle = {}
            )
        }
    }
}

@Preview(name = "App lock dialog dark", showBackground = true, backgroundColor = 0xFF1C1B1C)
@Composable
private fun AppLockDialogPreviewDark() {
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Box(Modifier.padding(vertical = 24.dp)) {
                AppLockDialogContent(
                    enabled = true,
                    deviceSecure = true,
                    verifying = false,
                    errorMessage = null,
                    onDismiss = {},
                    onOpenSecuritySettings = {},
                    onConfirmToggle = {}
                )
            }
        }
    }
}
