package com.buildsbyaman.spendsense.ui.home

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.NavTransitionSpringDamping
import com.buildsbyaman.spendsense.ui.components.NavTransitionSpringStiffness
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.guide.guideAnchor
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardLavender
import com.buildsbyaman.spendsense.ui.theme.DashboardOrange
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import com.buildsbyaman.spendsense.ui.wallets.WalletsScreen
import kotlin.math.absoluteValue
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest

private const val LiquidRefractionAgsl = """
    uniform shader content;
    uniform float2 size;
    uniform float cornerRadius;

    half4 main(float2 fragCoord) {
        float2 halfSize = size * 0.5;
        float2 p = fragCoord - halfSize;
        float2 q = abs(p) - (halfSize - cornerRadius);
        float sdf = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - cornerRadius;
        float edgeBand = clamp(-sdf / 28.0, 0.0, 1.0);
        float rimFactor = pow(1.0 - edgeBand, 2.4);
        float2 dir = length(p) > 0.001 ? normalize(p) : float2(0.0);
        float2 refracted = clamp(fragCoord - dir * rimFactor * 7.5, float2(0.0), max(size - 1.0, float2(0.0)));
        return content.eval(refracted);
    }
"""

@Composable
internal fun FloatingNavOverlay(
    visible: Boolean,
    active: HomeDestination,
    destinations: List<HomeDestination>,
    backdropLayer: GraphicsLayer?,
    onSelect: (HomeDestination) -> Unit,
    modifier: Modifier = Modifier,
    trailingButton: (@Composable () -> Unit)? = null
) {
    val reducedMotion = rememberReducedMotion()
    AnimatedVisibility(
        visible = visible,
        modifier = modifier.matchAppRefreshRate(),
        enter = if (reducedMotion) {
            fadeIn(snap())
        } else {
            fadeIn(spring(dampingRatio = 1f, stiffness = 440f)) + slideInVertically(
                spring(dampingRatio = NavTransitionSpringDamping, stiffness = NavTransitionSpringStiffness)
            ) { it / 2 }
        },
        exit = if (reducedMotion) {
            fadeOut(snap())
        } else {
            fadeOut(tween(160)) + slideOutVertically(tween(190)) { it / 2 }
        }
    ) {
        Row(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.displayCutout))
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FloatingGlassNavBar(
                active = active,
                destinations = destinations,
                backdropLayer = backdropLayer,
                onSelect = onSelect,
                modifier = Modifier.weight(1f)
            )
            trailingButton?.invoke()
        }
    }
}

@Composable
internal fun FloatingGlassNavBar(
    active: HomeDestination,
    destinations: List<HomeDestination>,
    backdropLayer: GraphicsLayer?,
    onSelect: (HomeDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val blurredBackdrop = rememberGraphicsLayer()
    val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val blurPx = with(density) { 22.dp.toPx() }
    val refractionShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) RuntimeShader(LiquidRefractionAgsl) else null
    }

    var pillPosition by remember { mutableStateOf(Offset.Zero) }
    var pillSize by remember { mutableStateOf(IntSize.Zero) }
    val liquidGlassEffect = remember(supportsBlur, blurPx, pillSize, refractionShader) {
        if (supportsBlur && pillSize.width > 0 && pillSize.height > 0) {
            buildLiquidGlassEffect(
                blurPx = blurPx,
                size = pillSize,
                shader = refractionShader,
            )
        } else {
            null
        }
    }

    val activeIndex = destinations.indexOf(active).coerceAtLeast(0)
    var isDragging by remember { mutableStateOf(false) }
    val dragIndexState = remember { mutableStateOf<Float?>(null) }
    var lastHapticIndex by remember { mutableIntStateOf(activeIndex) }
    val currentOnSelect by rememberUpdatedState(onSelect)

    val indicatorAnim = remember { Animatable(activeIndex.toFloat()) }
    LaunchedEffect(activeIndex, reducedMotion) {
        snapshotFlow { dragIndexState.value to (dragIndexState.value != null) }
            .collectLatest { (dragVal, dragging) ->
                val target = dragVal ?: activeIndex.toFloat()
                when {
                    reducedMotion -> indicatorAnim.snapTo(target)
                    dragging -> indicatorAnim.animateTo(
                        targetValue = target,
                        animationSpec = spring(
                            dampingRatio = 0.94f,
                            stiffness = 1400f,
                            visibilityThreshold = 0.001f,
                        ),
                    )
                    else -> indicatorAnim.animateTo(
                        targetValue = target,
                        animationSpec = spring(
                            dampingRatio = NavTransitionSpringDamping,
                            stiffness = NavTransitionSpringStiffness,
                            visibilityThreshold = 0.001f,
                        ),
                    )
                }
            }
    }
    val dragScaleState = animateFloatAsState(
        targetValue = if (isDragging) 1.035f else 1f,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.88f, stiffness = 460f),
        label = "LiquidLensScale",
    )
    val morphFactorProvider = remember(indicatorAnim, reducedMotion) {
        {
            if (reducedMotion) {
                0f
            } else {
                val speedNorm = (indicatorAnim.velocity.absoluteValue / 9.5f).coerceIn(0f, 1.35f)
                (speedNorm / (1f + 0.35f * speedNorm)).coerceIn(0f, 1f)
            }
        }
    }

    val outerShape = CircleShape
    val surfaceWash = DashboardCanvas.copy(alpha = if (supportsBlur && backdropLayer != null) 0.66f else 0.90f)
    val lavender = DashboardLavender
    val ink = DashboardInk
    val highlight = if (LocalDashboardDark.current) DashboardCanvas else Color.White
    val glassSheen = remember(highlight, lavender) {
        Brush.verticalGradient(
            0f to highlight.copy(alpha = 0.60f),
            0.48f to highlight.copy(alpha = 0.10f),
            1f to lavender.copy(alpha = 0.18f),
        )
    }
    val glassRim = remember(ink) {
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.92f),
            0.55f to ink.copy(alpha = 0.08f),
            1f to Color.White.copy(alpha = 0.42f),
        )
    }

    Box(
        modifier = modifier
            .height(66.dp)
            .matchAppRefreshRate()
            .shadow(
                elevation = 18.dp,
                shape = outerShape,
                ambientColor = DashboardInk.copy(alpha = 0.16f),
                spotColor = DashboardInk.copy(alpha = 0.18f),
            )
            .clip(outerShape)
            .onGloballyPositioned { coordinates ->
                pillPosition = coordinates.positionInRoot()
                pillSize = coordinates.size
            }
            .drawBehind {
                if (backdropLayer != null && liquidGlassEffect != null) {
                    blurredBackdrop.renderEffect = liquidGlassEffect
                    blurredBackdrop.record(size = pillSize) {
                        translate(-pillPosition.x, -pillPosition.y) {
                            drawLayer(backdropLayer)
                        }
                    }
                    drawLayer(blurredBackdrop)
                }
                drawRect(surfaceWash)
                drawRect(glassSheen)
            }
            .border(1.dp, glassRim, outerShape)
            .padding(5.dp),
    ) {
        val count = destinations.size.coerceAtLeast(1)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(destinations, activeIndex) {
                    if (destinations.isEmpty() || size.width <= 0) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val slot = size.width.toFloat() / count
                            val initial = ((offset.x / slot) - 0.5f).coerceIn(0f, (count - 1).toFloat())
                            isDragging = true
                            dragIndexState.value = initial
                            lastHapticIndex = initial.roundToInt().coerceIn(0, count - 1)
                        },
                        onDragEnd = {
                            val finalIdx = (dragIndexState.value ?: activeIndex.toFloat())
                                .roundToInt()
                                .coerceIn(0, count - 1)
                            isDragging = false
                            dragIndexState.value = null
                            if (finalIdx != activeIndex) {
                                currentOnSelect(destinations[finalIdx])
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            dragIndexState.value = null
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val slot = size.width.toFloat() / count
                            val next = ((change.position.x / slot) - 0.5f).coerceIn(0f, (count - 1).toFloat())
                            dragIndexState.value = next
                            val hovered = next.roundToInt().coerceIn(0, count - 1)
                            if (hovered != lastHapticIndex) {
                                lastHapticIndex = hovered
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                    )
                },
        ) {
            LiquidIndicatorPill(
                modifier = Modifier
                    .layout { measurable, constraints ->
                        val innerWidthPx = constraints.maxWidth.toFloat()
                        val innerHeightPx = constraints.maxHeight.toFloat()
                        val slotWidthPx = innerWidthPx / count
                        val animatedIndex = indicatorAnim.value
                        val morphFactor = morphFactorProvider()
                        val dragging = dragIndexState.value != null
                        val stretchFactor = if (dragging) {
                            0.12f + 0.12f * morphFactor
                        } else {
                            0.22f * morphFactor
                        }
                        val indicatorWidthPx = (slotWidthPx * (1f + stretchFactor)).coerceAtMost(innerWidthPx)
                        val indicatorHeightPx = innerHeightPx * (1f - 0.065f * morphFactor)
                        val centerX = slotWidthPx * (animatedIndex + 0.5f)
                        val indicatorLeftPx = (centerX - indicatorWidthPx / 2f)
                            .coerceIn(0f, (innerWidthPx - indicatorWidthPx).coerceAtLeast(0f))
                        val indicatorTopPx = (innerHeightPx - indicatorHeightPx) / 2f
                        val measuredWidth = indicatorWidthPx.roundToInt().coerceAtLeast(0)
                        val measuredHeight = indicatorHeightPx.roundToInt().coerceAtLeast(0)
                        val placeable = measurable.measure(Constraints.fixed(measuredWidth, measuredHeight))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.placeRelative(
                                x = indicatorLeftPx.roundToInt(),
                                y = indicatorTopPx.roundToInt(),
                            )
                        }
                    }
                    .graphicsLayer {
                        val morphFactor = morphFactorProvider()
                        val lensScale = dragScaleState.value +
                            if (dragIndexState.value != null || reducedMotion) 0f else 0.018f * morphFactor
                        scaleX = lensScale
                        scaleY = lensScale
                    },
                morphFactorProvider = morphFactorProvider,
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEachIndexed { index, destination ->
                    val emphasisProvider = remember(indicatorAnim, index) {
                        { (1f - (indicatorAnim.value - index).absoluteValue).coerceIn(0f, 1f) }
                    }
                    val isSelected = destination == active && !isDragging
                    val tabAnchor = destination.guideAnchor
                    FloatingNavTab(
                        destination = destination,
                        selected = isSelected,
                        emphasisProvider = emphasisProvider,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(
                                if (tabAnchor != null) {
                                    Modifier.guideAnchor(tabAnchor, cornerRadiusDp = 28f, paddingDp = 2f)
                                } else {
                                    Modifier
                                },
                            ),
                        onClick = { onSelect(destination) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidIndicatorPill(
    morphFactorProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val lavender = DashboardLavender
    val ink = DashboardInk
    val highlight = if (LocalDashboardDark.current) DashboardCanvas else Color.White
    val baseFill = remember(highlight, lavender) {
        Brush.verticalGradient(
            0f to highlight.copy(alpha = 0.88f),
            0.55f to lavender.copy(alpha = 0.52f),
            1f to lavender.copy(alpha = 0.68f),
        )
    }
    val border = remember(ink, highlight) {
        Brush.verticalGradient(
            0f to highlight.copy(alpha = 0.95f),
            1f to ink.copy(alpha = 0.09f),
        )
    }
    Box(
        modifier = modifier
            .shadow(
                elevation = 4.dp,
                shape = CircleShape,
                ambientColor = DashboardInk.copy(alpha = 0.10f),
                spotColor = DashboardInk.copy(alpha = 0.12f),
            )
            .clip(CircleShape)
            .drawBehind {
                drawRect(baseFill)
                val morph = morphFactorProvider()
                if (morph > 0.001f) {
                    drawRect(highlight.copy(alpha = 0.07f * morph))
                }
            }
            .border(1.dp, border, CircleShape),
    )
}

@Composable
private fun FloatingNavTab(
    destination: HomeDestination,
    selected: Boolean,
    emphasisProvider: () -> Float,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val ink = DashboardInk
    val mutedInk = ink.copy(alpha = 0.68f)
    val accent = DashboardOrange
    val textStyle = dashboardType(11, medium = selected, color = ink)
        .copy(fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal)

    Column(
        modifier = modifier
            .clip(CircleShape)
            .semantics { this.selected = selected }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        HomeIcon(
            glyph = destination.glyph,
            colorProvider = { lerp(mutedInk, accent, emphasisProvider()) },
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    val emphasis = emphasisProvider()
                    val iconScale = 1f + 0.08f * emphasis
                    scaleX = iconScale
                    scaleY = iconScale
                    translationY = -emphasis * 1.5f
                },
        )
        Spacer(Modifier.height(2.dp))
        BasicText(
            text = destination.label,
            style = textStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = { lerp(mutedInk, ink, emphasisProvider()) },
        )
    }
}

private fun buildLiquidGlassEffect(
    blurPx: Float,
    size: IntSize,
    shader: RuntimeShader?
): RenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null) {
        return LiquidGlassApi33.createEffect(blurPx, size, shader)
    }
    return androidx.compose.ui.graphics.BlurEffect(null, blurPx, blurPx, TileMode.Clamp)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object LiquidGlassApi33 {
    fun createEffect(blurPx: Float, size: IntSize, shader: RuntimeShader): RenderEffect {
        val blur = android.graphics.RenderEffect.createBlurEffect(
            blurPx,
            blurPx,
            android.graphics.Shader.TileMode.CLAMP
        )
        shader.setFloatUniform("size", size.width.toFloat(), size.height.toFloat())
        shader.setFloatUniform("cornerRadius", size.height * 0.5f)
        val refraction = android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content")
        return android.graphics.RenderEffect.createChainEffect(refraction, blur).asComposeRenderEffect()
    }
}

@Preview(name = "Floating liquid glass bar", widthDp = 393, heightDp = 240, showBackground = true)
@Composable
private fun FloatingGlassNavBarPreview() {
    val wallets = listOf(
        Wallet(1, "Cash", WalletType.Cash, 500_000),
        Wallet(2, "Bank", WalletType.Bank, 1_500_000)
    )
    val backdrop = rememberGraphicsLayer()
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(containerColor = DashboardCanvas) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                WalletsScreen(
                    ledger = Ledger("USD", wallets, emptyList()),
                    onAddWallet = {},
                    onEditWallet = {},
                    onDeleteWallet = {}
                )
                FloatingNavOverlay(
                    visible = true,
                    active = HomeDestination.Wallets,
                    destinations = listOf(
                        HomeDestination.Home,
                        HomeDestination.History,
                        HomeDestination.Wallets
                    ),
                    backdropLayer = backdrop,
                    onSelect = {},
                    modifier = Modifier.align(Alignment.BottomCenter),
                    trailingButton = { AddTransactionButton(enabled = true, onClick = {}) }
                )
            }
        }
    }
}
