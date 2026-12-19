package com.buildsbyaman.spendsense.support

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.R
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialog
import com.buildsbyaman.spendsense.ui.theme.*

@Composable
internal fun SupportDialog(onDismiss: () -> Unit) {
    val activity = LocalActivity.current ?: return
    val repository = PlaySupportRepository.get(activity)
    val state by repository.state.collectAsState()
    LaunchedEffect(repository) { repository.load() }
    SpendSenseDialog(onDismissRequest = onDismiss) {
        SupportScreen(state, { repository.buy(activity, it) }, repository::load, onDismiss)
    }
}

@Composable
internal fun SupportScreen(
    state: SupportState,
    onBuy: (String) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ink = DashboardInk
    Surface(
        modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 420.dp).fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = DashboardCanvas,
        border = BorderStroke(1.dp, DashboardBorder),
        shadowElevation = 16.dp,
    ) {
        if (state.notice == Notice.Thanks) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(Color(0xFF34A853).copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color(0xFF34A853), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(HomeGlyph.Check, Color.White, Modifier.size(24.dp))
                    }
                }
                Text(
                    stringResource(R.string.support_title),
                    Modifier.semantics { heading() },
                    style = dashboardType(23, true, ink),
                    textAlign = TextAlign.Center,
                )
                Text(
                    stringResource(R.string.support_thanks),
                    style = dashboardType(16, true, ink),
                    textAlign = TextAlign.Center,
                )
                Text(
                    "Your optional contribution helps keep SpendSense independent, ad-free, and constantly improving.",
                    style = dashboardType(14, color = ink.copy(alpha = 0.68f)),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ink,
                        contentColor = DashboardCanvas
                    )
                ) {
                    Text(stringResource(R.string.support_close), style = dashboardType(16, true, DashboardCanvas))
                }
            }
        } else {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.support_title), Modifier.semantics { heading() },
                    style = dashboardType(23, true, ink))
                Text(stringResource(R.string.support_intro), style = dashboardType(16, color = ink))
                val status = when (state.notice) {
                    Notice.Pending -> R.string.support_pending
                    Notice.Cancelled -> R.string.support_cancelled
                    Notice.Owned -> R.string.support_owned
                    Notice.Retrying -> R.string.support_retrying
                    Notice.Unavailable -> R.string.support_unavailable
                    Notice.Configuration -> R.string.support_configuration
                    Notice.Failed -> R.string.support_failed
                    null -> when {
                        state.busy -> R.string.support_processing
                        state.loading -> R.string.support_loading
                        else -> null
                    }
                }
                if (status != null) {
                    Text(stringResource(status), Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = dashboardType(16, true, ink))
                }
                val error = state.notice in listOf(Notice.Unavailable, Notice.Configuration, Notice.Failed)
                val missing = !state.loading && state.prices.size < supportIds.size
                if (missing && !error && state.notice != Notice.Retrying) {
                    Text(stringResource(R.string.support_missing), style = dashboardType(16, color = ink))
                }
                val pricesList = state.prices.toList()
                for (chunk in pricesList.chunked(2)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (item in chunk) {
                            Button(
                                onClick = { onBuy(item.first) },
                                enabled = !state.busy && !state.pendingPurchase && !error && state.notice !in listOf(Notice.Retrying, Notice.Owned, Notice.Pending),
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                                shape = DashboardCard,
                                colors = ButtonDefaults.buttonColors(containerColor = DashboardSurface, contentColor = ink),
                            ) {
                                Text(item.second, style = dashboardType(18, true, LocalContentColor.current))
                            }
                        }
                        if (chunk.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DashboardSurface,
                            contentColor = ink
                        )
                    ) {
                        Text(stringResource(R.string.support_close), style = dashboardType(16, true, ink))
                    }

                    if ((missing || error || state.notice == Notice.Pending) && !state.busy) {
                        Button(
                            onClick = onRetry,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ink,
                                contentColor = DashboardCanvas
                            )
                        ) {
                            Text(stringResource(R.string.support_retry), style = dashboardType(16, true, DashboardCanvas))
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
private fun SupportScreenSuccessPreview() {
    SpendsenseTheme {
        Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            SupportScreen(
                state = SupportState(
                    prices = mapOf(
                        "support_small" to "$0.99",
                        "support_medium" to "$2.99",
                        "support_large" to "$4.99",
                        "support_xlarge" to "$9.99"
                    ),
                    notice = Notice.Thanks
                ),
                onBuy = {},
                onRetry = {},
                onDismiss = {}
            )
        }
    }
}
