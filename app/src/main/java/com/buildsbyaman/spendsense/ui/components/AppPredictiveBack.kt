package com.buildsbyaman.spendsense.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class BackPreview {
    var owner: Any? = null
    var event by mutableStateOf<NavigationEvent?>(null)
    var progress by mutableFloatStateOf(0f)

    fun reset(token: Any) {
        if (owner == token) {
            owner = null
            event = null
            progress = 0f
        }
    }
}

private val LocalBackPreview = staticCompositionLocalOf<BackPreview?> { null }

@Composable
internal fun AppPredictiveBackHost(content: @Composable () -> Unit) {
    val preview = remember { BackPreview() }
    val reducedMotion = rememberReducedMotion()
    CompositionLocalProvider(LocalBackPreview provides preview) {
        Box(Modifier.fillMaxSize().graphicsLayer {
            val event = preview.event.takeUnless { reducedMotion }
            val progress = if (event == null) 0f else preview.progress
            val scale = 1f - progress * 0.055f
            scaleX = scale
            scaleY = scale
            translationX = progress * 24.dp.toPx() * if (event?.swipeEdge == NavigationEvent.EDGE_RIGHT) -1 else 1
        }) {
            content()
        }
    }
}

@Composable
internal fun AppBackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    PreviewingBackHandler(preview = LocalBackPreview.current, enabled = enabled, onBack = onBack)
}

@Composable
internal fun PreviewingBackHandler(preview: BackPreview?, enabled: Boolean, onBack: () -> Unit) {
    val state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    val token = remember { Any() }
    val scope = rememberCoroutineScope()
    val motionReduced = rememberReducedMotion()
    val rollback = remember { arrayOfNulls<Job>(1) }
    val event = (state.transitionState as? NavigationEventTransitionState.InProgress)?.latestEvent
    SideEffect {
        if (event != null && enabled && preview != null) {
            rollback[0]?.cancel()
            preview.owner = token
            preview.event = event
            preview.progress = event.progress
        } else if (!enabled) {
            rollback[0]?.cancel()
            preview?.reset(token)
        }
    }
    DisposableEffect(preview, token) {
        onDispose {
            rollback[0]?.cancel()
            preview?.reset(token)
        }
    }
    NavigationBackHandler(
        state = state,
        isBackEnabled = enabled,
        onBackCancelled = {
            if (motionReduced || preview?.owner != token) {
                preview?.reset(token)
            } else {
                rollback[0]?.cancel()
                rollback[0] = scope.launch {
                    animate(preview.progress, 0f, animationSpec = tween(150)) { value, _ ->
                        if (preview.owner == token) preview.progress = value
                    }
                    preview.reset(token)
                }
            }
        },
        onBackCompleted = {
            if (motionReduced || preview?.owner != token || preview.progress <= 0f) {
                rollback[0]?.cancel()
                preview?.reset(token)
            } else {
                rollback[0]?.cancel()
                rollback[0] = scope.launch {
                    animate(preview.progress, 0f, animationSpec = tween(150)) { value, _ ->
                        if (preview.owner == token) preview.progress = value
                    }
                    preview.reset(token)
                }
            }
            onBack()
        },
    )
}
