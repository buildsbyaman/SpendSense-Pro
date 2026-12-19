package com.buildsbyaman.spendsense.support

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.R
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.theme.*

@Composable
internal fun ReminderPrompt(
    visible: Boolean,
    onSupport: () -> Unit,
    onDismiss: () -> Unit,
    checkout: Boolean = false,
    onOptOut: (() -> Unit)? = null,
) {
    SpendSenseDialogHost(
        targetState = checkout.takeIf { visible },
        onDismissRequest = onDismiss,
    ) { showingCheckout ->
        if (showingCheckout) {
            SupportDialog(onDismiss = onDismiss)
        } else {
            ReminderCard(onSupport, onDismiss, onOptOut)
        }
    }
}

@Composable
private fun ReminderCard(onSupport: () -> Unit, onDismiss: () -> Unit, onOptOut: (() -> Unit)?) {
    val ink = DashboardInk
    val canvas = DashboardCanvas
    Surface(
        modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 400.dp).fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = canvas,
        border = BorderStroke(1.dp, DashboardBorder),
        shadowElevation = 16.dp,
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 30.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.support_reminder_heading),
                Modifier.semantics { heading() },
                textAlign = TextAlign.Center,
                style = dashboardType(24, true, ink),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.support_reminder_body),
                textAlign = TextAlign.Center,
                style = dashboardType(16, color = ink.copy(alpha = 0.8f)),
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onSupport,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ink, contentColor = canvas),
                shape = RoundedCornerShape(18.dp),
            ) {
                Text(
                    stringResource(R.string.support_title),
                    textAlign = TextAlign.Center,
                    style = dashboardType(18, true, canvas),
                )
            }
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.support_reminder_later), style = dashboardType(16, color = ink))
            }
            if (onOptOut != null) {
                TextButton(onClick = onOptOut, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.support_reminder_opt_out), textAlign = TextAlign.Center)
                }
            }
        }
    }
}
