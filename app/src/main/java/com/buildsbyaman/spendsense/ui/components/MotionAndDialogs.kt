package com.buildsbyaman.spendsense.ui.components

import android.animation.ValueAnimator
import androidx.core.graphics.drawable.toDrawable
import android.view.View
import android.view.WindowManager
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

internal const val NavTransitionSpringDamping = 0.90f
internal const val NavTransitionSpringStiffness = 380f

@Composable
internal fun rememberReducedMotion(): Boolean =
    LocalInspectionMode.current || !ValueAnimator.areAnimatorsEnabled()

internal fun AnimatedContentTransitionScope<*>.applePushContentTransform(
    isPush: Boolean,
    layoutDirection: LayoutDirection,
    reducedMotion: Boolean,
    incomingRatio: Float = if (isPush) 0.26f else 0.10f,
    outgoingRatio: Float = if (isPush) 0.10f else 0.26f,
    clip: Boolean = true,
): ContentTransform {
    if (reducedMotion) {
        return (EnterTransition.None togetherWith ExitTransition.None)
            .using(SizeTransform(clip = clip))
    }
    val slideSpec = spring<IntOffset>(
        dampingRatio = NavTransitionSpringDamping,
        stiffness = NavTransitionSpringStiffness,
        visibilityThreshold = IntOffset.VisibilityThreshold,
    )
    val enterFadeSpec = spring<Float>(dampingRatio = 1f, stiffness = 460f)
    val exitFadeSpec = spring<Float>(dampingRatio = 1f, stiffness = 560f)
    val layoutSign = if (layoutDirection == LayoutDirection.Rtl) -1 else 1
    val dirSign = (if (isPush) 1 else -1) * layoutSign
    val enter = slideInHorizontally(slideSpec) { fullWidth ->
        (dirSign * fullWidth * incomingRatio).roundToInt()
    } + fadeIn(enterFadeSpec)
    val exit = slideOutHorizontally(slideSpec) { fullWidth ->
        (-dirSign * fullWidth * outgoingRatio).roundToInt()
    } + fadeOut(exitFadeSpec)
    return (enter togetherWith exit).apply {
        targetContentZIndex = if (isPush) 1f else 0f
    }.using(SizeTransform(clip = clip))
}

@Composable
internal fun rememberPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f,
): Float {
    val reducedMotion = rememberReducedMotion()
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) pressedScale else 1f,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.85f, stiffness = 520f),
        label = "PressScale",
    )
    return scale
}

internal class DialogDismissGuard { var request: (() -> Unit)? = null }
internal val LocalDialogDismissGuard = staticCompositionLocalOf<DialogDismissGuard?> { null }

private val LocalInSpendSenseDialogHost = staticCompositionLocalOf { false }
private val DialogExitEasing = CubicBezierEasing(0.32f, 0f, 0.67f, 0f)

private tailrec fun findDialogWindow(view: View?): android.view.Window? {
    if (view == null) return null
    if (view is DialogWindowProvider) return view.window
    return findDialogWindow(view.parent as? View)
}

@Composable
internal fun <T : Any> SpendSenseDialogHost(
    targetState: T?,
    properties: DialogProperties = DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
    ),
    onDismissRequest: () -> Unit,
    content: @Composable (T) -> Unit,
) {
    var retainedState by remember { mutableStateOf(targetState) }
    if (targetState != null) {
        retainedState = targetState
    }

    val activeState = targetState ?: retainedState
    if (activeState != null) {
        val isVisible = targetState != null
        val reducedMotion = rememberReducedMotion()
        val progress = remember { Animatable(if (reducedMotion) 1f else 0f) }

        LaunchedEffect(isVisible, reducedMotion) {
            if (isVisible) {
                if (reducedMotion) {
                    progress.snapTo(1f)
                } else {
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = NavTransitionSpringDamping,
                            stiffness = 460f,
                            visibilityThreshold = 0.001f,
                        ),
                    )
                }
            } else {
                if (reducedMotion) {
                    progress.snapTo(0f)
                } else {
                    progress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = 165,
                            easing = DialogExitEasing,
                        ),
                    )
                }
                retainedState = null
            }
        }

        SpendSenseDialogWindow(
            progressProvider = { progress.value },
            isVisible = isVisible,
            properties = properties,
            onDismissRequest = onDismissRequest,
        ) {
            CompositionLocalProvider(LocalInSpendSenseDialogHost provides true) {
                content(activeState)
            }
        }
    }
}

@Composable
internal fun SpendSenseDialogHost(
    visible: Boolean,
    properties: DialogProperties = DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
    ),
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    SpendSenseDialogHost(
        targetState = if (visible) Unit else null,
        properties = properties,
        onDismissRequest = onDismissRequest,
    ) {
        content()
    }
}

@Composable
internal fun SpendSenseDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
    ),
    content: @Composable () -> Unit,
) {
    if (LocalInSpendSenseDialogHost.current) {
        CompositionLocalProvider(LocalInSpendSenseDialogHost provides false) {
            content()
        }
        return
    }

    val reducedMotion = rememberReducedMotion()
    val progress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    var closing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val latestOnDismissRequest by rememberUpdatedState(onDismissRequest)

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else if (!closing) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = NavTransitionSpringDamping,
                    stiffness = 460f,
                    visibilityThreshold = 0.001f,
                ),
            )
        }
    }

    SpendSenseDialogWindow(
        progressProvider = { progress.value },
        isVisible = !closing,
        properties = properties,
        onDismissRequest = {
            if (closing) return@SpendSenseDialogWindow
            closing = true
            if (reducedMotion) {
                latestOnDismissRequest()
            } else {
                scope.launch {
                    progress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = 165,
                            easing = DialogExitEasing,
                        ),
                    )
                    latestOnDismissRequest()
                }
            }
        },
        content = content,
    )
}

@Composable
private fun SpendSenseDialogWindow(
    progressProvider: () -> Float,
    isVisible: Boolean,
    properties: DialogProperties,
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    val dismissGuard = remember { DialogDismissGuard() }
    val latestOnDismissRequest by rememberUpdatedState({
        val guarded = dismissGuard.request
        if (guarded == null) onDismissRequest() else guarded()
    })
    val reducedMotion = rememberReducedMotion()
    Dialog(
        onDismissRequest = {
            if (isVisible && properties.dismissOnBackPress) {
                latestOnDismissRequest()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            securePolicy = properties.securePolicy,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val backPreview = remember { BackPreview() }
        PreviewingBackHandler(
            preview = backPreview,
            enabled = isVisible && properties.dismissOnBackPress,
            onBack = { latestOnDismissRequest() },
        )
        val dialogView = LocalView.current
        SideEffect {
            findDialogWindow(dialogView)?.let { window ->
                window.setWindowAnimations(0)
                window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                window.setDimAmount(0f)
                window.setBackgroundDrawable(android.graphics.Color.TRANSPARENT.toDrawable())
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!isVisible) {
                        Modifier.pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial)
                                        .changes
                                        .forEach { it.consume() }
                                }
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val retreat = if (reducedMotion) 0f else backPreview.progress
                        alpha = (progressProvider() * (1f - 0.5f * retreat)).coerceIn(0f, 1f)
                    }
                    .background(Color.Black.copy(alpha = 0.42f))
                    .then(
                        if (isVisible && properties.dismissOnClickOutside) {
                            Modifier.pointerInput(Unit) {
                                detectTapGestures {
                                    latestOnDismissRequest()
                                }
                            }
                        } else {
                            Modifier
                        },
                    ),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(vertical = 16.dp)
                    .matchAppRefreshRate()
                    .graphicsLayer {
                        val retreat = if (reducedMotion) 0f else backPreview.progress
                        val t = progressProvider() * (1f - retreat * 0.65f)
                        alpha = (if (isVisible) t * 1.15f else t).coerceIn(0f, 1f)
                        val startScale = if (isVisible) 0.92f else 0.93f
                        val scale = startScale + (1f - startScale) * t
                        scaleX = scale
                        scaleY = scale
                        val shiftDp = if (isVisible) 14.dp else 10.dp
                        translationY = (1f - t) * shiftDp.toPx()
                    },
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(LocalDialogDismissGuard provides dismissGuard) {
                    content()
                }
            }
        }
    }
}
