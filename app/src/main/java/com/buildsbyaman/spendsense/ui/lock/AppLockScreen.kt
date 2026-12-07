package com.buildsbyaman.spendsense.ui.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType

@Composable
internal fun AppLockScreen(
    busy: Boolean,
    errorMessage: String?,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DashboardCanvas)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .background(DashboardSurface, CircleShape)
                    .border(1.dp, DashboardBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                HomeIcon(HomeGlyph.Lock, DashboardInk, Modifier.size(30.dp))
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "SpendSense Pro is locked",
                    modifier = Modifier.semantics { heading() },
                    style = dashboardType(24, medium = true),
                    textAlign = TextAlign.Center,
                )
                Text(
                    "Verify with your fingerprint, face, or device lock to continue.",
                    style = dashboardType(14, color = DashboardMuted),
                    textAlign = TextAlign.Center,
                )
            }

            if (errorMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(DashboardCard)
                        .background(DashboardDanger.copy(alpha = 0.12f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        errorMessage,
                        style = dashboardType(13, medium = true, color = DashboardDanger),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = onUnlock,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DashboardInk,
                    contentColor = DashboardCanvas,
                    disabledContainerColor = DashboardInk.copy(alpha = 0.12f),
                    disabledContentColor = DashboardMuted,
                ),
            ) {
                Text(
                    if (busy) "Verifying…" else "Unlock",
                    style = dashboardType(15, medium = true, color = Color.Unspecified),
                )
            }
        }
    }
}

@Preview(name = "App lock screen light", showBackground = true, widthDp = 393, heightDp = 820)
@Composable
private fun AppLockScreenPreviewLight() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(containerColor = DashboardCanvas, contentColor = DashboardInk) { insets ->
            AppLockScreen(
                busy = false,
                errorMessage = null,
                onUnlock = {},
                modifier = Modifier.padding(insets),
            )
        }
    }
}

@Preview(name = "App lock screen dark", showBackground = true, widthDp = 393, heightDp = 820)
@Composable
private fun AppLockScreenPreviewDark() {
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Scaffold(containerColor = DashboardCanvas, contentColor = DashboardInk) { insets ->
                AppLockScreen(
                    busy = false,
                    errorMessage = "Authentication cancelled. Tap Unlock to try again.",
                    onUnlock = {},
                    modifier = Modifier.padding(insets),
                )
            }
        }
    }
}
