package com.buildsbyaman.spendsense.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMint
import com.buildsbyaman.spendsense.ui.theme.DashboardMintBorder
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

internal const val TopSuccessToastTag = "top-success-toast"
private const val ToastDurationMs = 2400L

@Immutable
internal data class TopToastMessage(
    val id: Long,
    val text: String,
)

@Composable
internal fun TopSuccessToastHost(
    toast: TopToastMessage?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var renderedToast by remember { mutableStateOf(toast) }
    if (toast != null) {
        renderedToast = toast
    }

    LaunchedEffect(toast?.id) {
        if (toast != null) {
            delay(ToastDurationMs.milliseconds)
            onDismiss()
        }
    }

    val reducedMotion = rememberReducedMotion()
    val enter = if (reducedMotion) {
        EnterTransition.None
    } else {
        slideInVertically(
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
            initialOffsetY = { fullHeight -> -fullHeight - 24 },
        ) + fadeIn(animationSpec = spring(dampingRatio = 1f, stiffness = 460f))
    }
    val exit = if (reducedMotion) {
        ExitTransition.None
    } else {
        slideOutVertically(
            animationSpec = spring(dampingRatio = 1f, stiffness = 500f),
            targetOffsetY = { fullHeight -> -fullHeight - 24 },
        ) + fadeOut(animationSpec = spring(dampingRatio = 1f, stiffness = 540f))
    }

    AnimatedVisibility(
        visible = toast != null,
        modifier = modifier.matchAppRefreshRate(),
        enter = enter,
        exit = exit,
    ) {
        renderedToast?.let { item ->
            TopSuccessToastPill(
                message = item.text,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
internal fun TopSuccessToastPill(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mint = DashboardMint
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        modifier = modifier
            .widthIn(max = 420.dp)
            .testTag(TopSuccessToastTag)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onDismiss,
            ),
        shape = CircleShape,
        color = mint,
        border = BorderStroke(1.dp, DashboardMintBorder),
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 16.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(DashboardInk, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                HomeIcon(HomeGlyph.Check, mint, Modifier.size(13.dp))
            }
            Text(
                text = message,
                style = dashboardType(14, medium = true, color = DashboardInk),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(name = "Top toast light", showBackground = true, backgroundColor = 0xFFF8F7F5)
@Composable
private fun TopSuccessToastPreviewLight() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Box(Modifier.padding(24.dp)) {
            TopSuccessToastPill(
                message = "Transaction saved",
                onDismiss = {},
            )
        }
    }
}

@Preview(name = "Top toast dark", showBackground = true, backgroundColor = 0xFF1C1B1C)
@Composable
private fun TopSuccessToastPreviewDark() {
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Box(Modifier.padding(24.dp)) {
                TopSuccessToastPill(
                    message = "CSV backup exported",
                    onDismiss = {},
                )
            }
        }
    }
}
