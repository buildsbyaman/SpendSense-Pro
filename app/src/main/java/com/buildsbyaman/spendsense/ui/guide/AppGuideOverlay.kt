package com.buildsbyaman.spendsense.ui.guide

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.ui.components.AppBackHandler
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.home.HomeDestination
import com.buildsbyaman.spendsense.ui.home.HomeSectionTab
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardLavender
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardOnAccent
import com.buildsbyaman.spendsense.ui.theme.DashboardOrange
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import kotlin.math.abs

internal enum class GuideAnchor {
    HomeHero,
    AddTransactionButton,
    NavHistory,
    NavWallets,
    ProfileButton,
    TabAnalytics,
    TabBudgets,
    TabSubscriptions,
    TabCategories,
    WalletsHeaderActions,
    HistoryFilterAction,
    ProfileHeader,
}

internal data class GuideAnchorBounds(
    val rectInRoot: Rect,
    val cornerRadiusDp: Float = 20f,
    val isCircle: Boolean = false,
)

@Stable
internal class GuideAnchorRegistry {
    val bounds = mutableStateMapOf<GuideAnchor, GuideAnchorBounds>()

    fun update(anchor: GuideAnchor, value: GuideAnchorBounds) {
        val existing = bounds[anchor]
        if (
            existing != null &&
            existing.isCircle == value.isCircle &&
            abs(existing.cornerRadiusDp - value.cornerRadiusDp) < 0.25f &&
            abs(existing.rectInRoot.left - value.rectInRoot.left) < 0.5f &&
            abs(existing.rectInRoot.top - value.rectInRoot.top) < 0.5f &&
            abs(existing.rectInRoot.right - value.rectInRoot.right) < 0.5f &&
            abs(existing.rectInRoot.bottom - value.rectInRoot.bottom) < 0.5f
        ) {
            return
        }
        bounds[anchor] = value
    }

    fun remove(anchor: GuideAnchor) {
        bounds.remove(anchor)
    }
}

internal val LocalGuideAnchorRegistry = compositionLocalOf<GuideAnchorRegistry?> { null }

internal fun Modifier.guideAnchor(
    anchor: GuideAnchor,
    cornerRadiusDp: Float = 20f,
    isCircle: Boolean = false,
    paddingDp: Float = 6f,
): Modifier = composed {
    val registry = LocalGuideAnchorRegistry.current ?: return@composed this
    val paddingPx = with(LocalDensity.current) { paddingDp.dp.toPx() }
    DisposableEffect(registry, anchor) {
        onDispose { registry.remove(anchor) }
    }
    this.onGloballyPositioned { coordinates ->
        if (!coordinates.isAttached) return@onGloballyPositioned
        val raw = coordinates.boundsInRoot()
        if (raw.width <= 0f || raw.height <= 0f) return@onGloballyPositioned
        val expanded = Rect(
            left = raw.left - paddingPx,
            top = raw.top - paddingPx,
            right = raw.right + paddingPx,
            bottom = raw.bottom + paddingPx,
        )
        registry.update(
            anchor = anchor,
            value = GuideAnchorBounds(
                rectInRoot = expanded,
                cornerRadiusDp = cornerRadiusDp,
                isCircle = isCircle,
            ),
        )
    }
}

internal enum class AppGuideStep(
    val sectionLabel: String,
    val title: String,
    val description: String,
    val howToUse: String,
    val glyph: HomeGlyph,
    val destination: HomeDestination,
    val homeTab: HomeSectionTab?,
    val anchor: GuideAnchor,
    val secondaryAnchor: GuideAnchor? = null,
) {
    HomeHero(
        sectionLabel = "Home",
        title = "Your live financial overview",
        description = "Live balance across all your wallets.",
        howToUse = "Swipe up to collapse. Tap Home below anytime.",
        glyph = HomeGlyph.Home,
        destination = HomeDestination.Home,
        homeTab = HomeSectionTab.Analytics,
        anchor = GuideAnchor.HomeHero,
    ),
    QuickAdd(
        sectionLabel = "Quick add",
        title = "Log activity in seconds",
        description = "Add expenses, income, or wallet transfers anywhere.",
        howToUse = "Tap + anytime to log or create a wallet.",
        glyph = HomeGlyph.Add,
        destination = HomeDestination.Home,
        homeTab = HomeSectionTab.Analytics,
        anchor = GuideAnchor.AddTransactionButton,
    ),
    Analytics(
        sectionLabel = "Analytics",
        title = "Understand where money goes",
        description = "View income, spending, and category trends.",
        howToUse = "Tap Analytics above. Tap a slice for History.",
        glyph = HomeGlyph.Analytics,
        destination = HomeDestination.Home,
        homeTab = HomeSectionTab.Analytics,
        anchor = GuideAnchor.TabAnalytics,
    ),
    Budgets(
        sectionLabel = "Budgets",
        title = "Track category spending limits",
        description = "Set category limits and track progress.",
        howToUse = "Tap Budgets above, then + Add budget.",
        glyph = HomeGlyph.Budget,
        destination = HomeDestination.Home,
        homeTab = HomeSectionTab.Budgets,
        anchor = GuideAnchor.TabBudgets,
    ),
    Subscriptions(
        sectionLabel = "Subscriptions",
        title = "Plan recurring bills",
        description = "Track recurring bills and upcoming due dates.",
        howToUse = "Tap Subscriptions above. Log payments via +.",
        glyph = HomeGlyph.Subscriptions,
        destination = HomeDestination.Home,
        homeTab = HomeSectionTab.Subscriptions,
        anchor = GuideAnchor.TabSubscriptions,
    ),
    Categories(
        sectionLabel = "Categories",
        title = "Tailor categories & priority",
        description = "Customize category icons, colors, and order.",
        howToUse = "Tap Categories above to edit or reorder.",
        glyph = HomeGlyph.Categories,
        destination = HomeDestination.Home,
        homeTab = HomeSectionTab.Categories,
        anchor = GuideAnchor.TabCategories,
    ),
    Wallets(
        sectionLabel = "Wallets",
        title = "Manage accounts & cards",
        description = "Track Bank, Card, Digital, and Cash balances.",
        howToUse = "Open via Wallets below. Tap + to add one.",
        glyph = HomeGlyph.Wallet,
        destination = HomeDestination.Wallets,
        homeTab = null,
        anchor = GuideAnchor.NavWallets,
        secondaryAnchor = GuideAnchor.WalletsHeaderActions,
    ),
    History(
        sectionLabel = "History",
        title = "Search, filter & edit activity",
        description = "Browse daily entries by type, wallet, or dates.",
        howToUse = "Open via History below. Tap filter or any row.",
        glyph = HomeGlyph.History,
        destination = HomeDestination.History,
        homeTab = null,
        anchor = GuideAnchor.NavHistory,
        secondaryAnchor = GuideAnchor.HistoryFilterAction,
    ),
    ProfileAccess(
        sectionLabel = "Open Profile",
        title = "Open Profile & settings",
        description = "Tap your top-right avatar on Home anytime.",
        howToUse = "Tap Next to preview Profile.",
        glyph = HomeGlyph.Profile,
        destination = HomeDestination.Home,
        homeTab = HomeSectionTab.Analytics,
        anchor = GuideAnchor.ProfileButton,
    ),
    Profile(
        sectionLabel = "Profile",
        title = "Themes, reminders & backups",
        description = "Customize theme, currency, reminders, and app lock.",
        howToUse = "100% offline. Export or restore backups here.",
        glyph = HomeGlyph.Compass,
        destination = HomeDestination.Profile,
        homeTab = null,
        anchor = GuideAnchor.ProfileHeader,
    ),
}

@Composable
internal fun AppGuideOverlay(
    stepIndex: Int,
    anchorRegistry: GuideAnchorRegistry,
    onStepChange: (Int) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val steps = AppGuideStep.entries
    val safeIndex = stepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[safeIndex]
    val reducedMotion = rememberReducedMotion()
    val dark = LocalDashboardDark.current
    val density = LocalDensity.current

    AppBackHandler(enabled = true) {
        if (safeIndex > 0) {
            onStepChange(safeIndex - 1)
        } else {
            onFinish()
        }
    }

    var overlayOrigin by remember { mutableStateOf(Offset.Zero) }
    val rawAnchor = anchorRegistry.bounds[step.anchor]
    val rawSecondaryAnchor = step.secondaryAnchor?.let { anchorRegistry.bounds[it] }
    val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    overlayOrigin = coords.positionInRoot()
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .matchAppRefreshRate(),
    ) {
        val viewportWidthPx = with(density) { maxWidth.toPx() }
        val viewportHeightPx = with(density) { maxHeight.toPx() }
        val safeTopPx = with(density) { safeInsets.calculateTopPadding().toPx() }
        val safeBottomPx = viewportHeightPx - with(density) { safeInsets.calculateBottomPadding().toPx() }
        val cardGapPx = with(density) { 16.dp.toPx() }
        val edgePadPx = with(density) { 12.dp.toPx() }
        val ringEdgeInsetPx = with(density) { 4.dp.toPx() }

        fun resolveTargetRect(anchorBounds: GuideAnchorBounds?): Rect? =
            anchorBounds?.rectInRoot?.let { rect ->
                val shifted = rect.translate(-overlayOrigin)
                val maxRight = (viewportWidthPx - ringEdgeInsetPx).coerceAtLeast(ringEdgeInsetPx)
                val maxBottom = (viewportHeightPx - ringEdgeInsetPx).coerceAtLeast(ringEdgeInsetPx)
                Rect(
                    left = shifted.left.coerceIn(ringEdgeInsetPx, maxRight),
                    top = shifted.top.coerceIn(ringEdgeInsetPx, maxBottom),
                    right = shifted.right.coerceIn(ringEdgeInsetPx, maxRight),
                    bottom = shifted.bottom.coerceIn(ringEdgeInsetPx, maxBottom),
                ).takeIf { it.width > 4f && it.height > 4f }
            }

        val targetRect = remember(rawAnchor, overlayOrigin, viewportWidthPx, viewportHeightPx) {
            resolveTargetRect(rawAnchor)
        }
        val secondaryTargetRect = remember(rawSecondaryAnchor, overlayOrigin, viewportWidthPx, viewportHeightPx) {
            resolveTargetRect(rawSecondaryAnchor)
        }

        val fallbackRect = remember(viewportWidthPx, viewportHeightPx) {
            Rect(
                left = viewportWidthPx * 0.5f,
                top = viewportHeightPx * 0.5f,
                right = viewportWidthPx * 0.5f,
                bottom = viewportHeightPx * 0.5f,
            )
        }
        val activeRect = targetRect ?: fallbackRect
        val hasTarget = targetRect != null
        val activeSecondaryRect = secondaryTargetRect ?: fallbackRect
        val hasSecondaryTarget = secondaryTargetRect != null

        val animSpec = if (reducedMotion) {
            snap<Float>()
        } else {
            spring(dampingRatio = 0.88f, stiffness = 340f)
        }
        val animLeft by animateFloatAsState(activeRect.left, animSpec, label = "guideLeft")
        val animTop by animateFloatAsState(activeRect.top, animSpec, label = "guideTop")
        val animRight by animateFloatAsState(activeRect.right, animSpec, label = "guideRight")
        val animBottom by animateFloatAsState(activeRect.bottom, animSpec, label = "guideBottom")
        val animSpotlightAlpha by animateFloatAsState(
            targetValue = if (hasTarget) 1f else 0f,
            animationSpec = animSpec,
            label = "guideSpotlightAlpha",
        )
        val targetCornerPx = with(density) {
            if (rawAnchor?.isCircle == true) {
                maxOf(activeRect.width, activeRect.height) / 2f
            } else {
                (rawAnchor?.cornerRadiusDp ?: 20f).dp.toPx()
            }
        }
        val animCorner by animateFloatAsState(targetCornerPx, animSpec, label = "guideCorner")

        val animSecLeft by animateFloatAsState(activeSecondaryRect.left, animSpec, label = "guideSecLeft")
        val animSecTop by animateFloatAsState(activeSecondaryRect.top, animSpec, label = "guideSecTop")
        val animSecRight by animateFloatAsState(activeSecondaryRect.right, animSpec, label = "guideSecRight")
        val animSecBottom by animateFloatAsState(activeSecondaryRect.bottom, animSpec, label = "guideSecBottom")
        val animSecAlpha by animateFloatAsState(
            targetValue = if (hasSecondaryTarget) 1f else 0f,
            animationSpec = animSpec,
            label = "guideSecAlpha",
        )
        val secondaryCornerPx = with(density) {
            if (rawSecondaryAnchor?.isCircle == true) {
                maxOf(activeSecondaryRect.width, activeSecondaryRect.height) / 2f
            } else {
                (rawSecondaryAnchor?.cornerRadiusDp ?: 20f).dp.toPx()
            }
        }
        val animSecCorner by animateFloatAsState(secondaryCornerPx, animSpec, label = "guideSecCorner")

        val scrimColor = Color.Black.copy(alpha = if (dark) 0.76f else 0.64f)
        val accentRing = DashboardOrange
        val secondaryHalo = DashboardLavender

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
        ) {
            drawRect(color = scrimColor)
            if (animSecAlpha > 0.01f && animSecRight > animSecLeft + 2f && animSecBottom > animSecTop + 2f) {
                val topLeft = Offset(animSecLeft, animSecTop)
                val rectSize = Size(animSecRight - animSecLeft, animSecBottom - animSecTop)
                val radius = CornerRadius(animSecCorner, animSecCorner)
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = radius,
                    blendMode = BlendMode.Clear,
                )
                drawRoundRect(
                    color = secondaryHalo.copy(alpha = 0.42f * animSecAlpha),
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = radius,
                    style = Stroke(width = 4.dp.toPx()),
                )
                drawRoundRect(
                    color = accentRing.copy(alpha = 0.78f * animSecAlpha),
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = radius,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
            if (animSpotlightAlpha > 0.01f && animRight > animLeft + 2f && animBottom > animTop + 2f) {
                val topLeft = Offset(animLeft, animTop)
                val rectSize = Size(animRight - animLeft, animBottom - animTop)
                val radius = CornerRadius(animCorner, animCorner)
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = radius,
                    blendMode = BlendMode.Clear,
                )
                drawRoundRect(
                    color = secondaryHalo.copy(alpha = 0.50f * animSpotlightAlpha),
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = radius,
                    style = Stroke(width = 5.dp.toPx()),
                )
                drawRoundRect(
                    color = accentRing.copy(alpha = animSpotlightAlpha),
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = radius,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }

        val spaceAbove = ((targetRect?.top ?: safeTopPx) - safeTopPx - cardGapPx).coerceAtLeast(0f)
        val spaceBelow = (safeBottomPx - (targetRect?.bottom ?: safeBottomPx) - cardGapPx).coerceAtLeast(0f)
        val minReasonableCardSpacePx = with(density) { 230.dp.toPx() }
        val placeBelowTarget = if (
            targetRect != null &&
            spaceBelow >= spaceAbove &&
            spaceBelow >= minReasonableCardSpacePx
        ) {
            targetRect
        } else {
            null
        }
        val placeAboveTarget = if (
            targetRect != null &&
            placeBelowTarget == null &&
            spaceAbove >= minReasonableCardSpacePx
        ) {
            targetRect
        } else {
            null
        }

        val secondaryTopClearancePx = if (
            placeAboveTarget != null &&
            secondaryTargetRect != null &&
            secondaryTargetRect.bottom + cardGapPx < placeAboveTarget.top - with(density) { 180.dp.toPx() }
        ) {
            secondaryTargetRect.bottom + cardGapPx
        } else {
            safeTopPx + edgePadPx
        }

        val cardAlignment = when {
            placeBelowTarget != null -> Alignment.TopCenter
            placeAboveTarget != null -> Alignment.BottomCenter
            else -> Alignment.Center
        }
        val topPaddingDp = with(density) {
            when {
                placeBelowTarget != null -> (placeBelowTarget.bottom + cardGapPx).coerceAtLeast(safeTopPx + edgePadPx).toDp()
                placeAboveTarget != null -> secondaryTopClearancePx.coerceAtLeast(safeTopPx + edgePadPx).toDp()
                else -> (safeTopPx + edgePadPx).toDp()
            }
        }
        val bottomPaddingDp = with(density) {
            when {
                placeAboveTarget != null -> ((viewportHeightPx - placeAboveTarget.top) + cardGapPx)
                    .coerceAtLeast(viewportHeightPx - safeBottomPx + edgePadPx).toDp()
                else -> (viewportHeightPx - safeBottomPx + edgePadPx).toDp()
            }
        }
        val maxCardHeightDp = with(density) {
            when {
                placeBelowTarget != null -> (safeBottomPx - (placeBelowTarget.bottom + cardGapPx) - edgePadPx)
                    .coerceAtLeast(180.dp.toPx()).toDp()
                placeAboveTarget != null -> (placeAboveTarget.top - cardGapPx - secondaryTopClearancePx)
                    .coerceAtLeast(180.dp.toPx()).toDp()
                else -> (safeBottomPx - safeTopPx - edgePadPx * 2).coerceAtLeast(220.dp.toPx()).toDp()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = topPaddingDp,
                    bottom = bottomPaddingDp,
                ),
            contentAlignment = cardAlignment,
        ) {
            AppGuideCard(
                step = step,
                stepIndex = safeIndex,
                totalSteps = steps.size,
                reducedMotion = reducedMotion,
                onBack = if (safeIndex > 0) ({ onStepChange(safeIndex - 1) }) else null,
                onNext = {
                    if (safeIndex < steps.lastIndex) onStepChange(safeIndex + 1) else onFinish()
                },
                onSkip = onFinish,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxCardHeightDp),
            )
        }
    }
}

@Composable
private fun AppGuideCard(
    step: AppGuideStep,
    stepIndex: Int,
    totalSteps: Int,
    reducedMotion: Boolean,
    onBack: (() -> Unit)?,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLast = stepIndex == totalSteps - 1
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        color = DashboardCanvas,
        border = BorderStroke(1.dp, DashboardBorder),
        shadowElevation = 20.dp,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(DashboardLavender),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(step.glyph, DashboardInk, Modifier.size(16.dp))
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(DashboardSurface)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "${stepIndex + 1} of $totalSteps · ${step.sectionLabel}",
                            style = dashboardType(11, medium = true, color = DashboardInk),
                        )
                    }
                }
                TextButton(
                    onClick = onSkip,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text("Skip", style = dashboardType(13, medium = true, color = DashboardMuted))
                }
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else {
                        (fadeIn() togetherWith fadeOut()).using(SizeTransform(clip = false))
                    }
                },
                label = "guideCardContent",
            ) { activeStep ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = activeStep.title,
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(19, medium = true, color = DashboardInk),
                    )
                    Text(
                        text = activeStep.description,
                        style = dashboardType(13, color = DashboardMuted),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(DashboardSurface)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "How to use",
                            style = dashboardType(11, medium = true, color = DashboardOrange),
                        )
                        Text(
                            text = activeStep.howToUse,
                            style = dashboardType(12, color = DashboardInk),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                for (index in 0 until totalSteps) {
                    val active = index == stepIndex
                    Box(
                        modifier = Modifier
                            .weight(if (active) 2.2f else 1f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    active -> DashboardOrange
                                    index < stepIndex -> DashboardLavender
                                    else -> DashboardBorder
                                },
                            ),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .clip(CircleShape)
                            .background(DashboardSurface)
                            .clickable(role = Role.Button, onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Back", style = dashboardType(14, medium = true, color = DashboardInk))
                    }
                }
                Button(
                    onClick = onNext,
                    modifier = Modifier.weight(if (onBack != null) 1.4f else 1f).heightIn(min = 46.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardOrange,
                        contentColor = DashboardOnAccent,
                    ),
                ) {
                    Text(
                        text = if (isLast) "Start tracking" else "Next",
                        style = dashboardType(14, medium = true, color = Color.Unspecified),
                    )
                }
            }
        }
    }
}

@Preview(name = "App guide card light", showBackground = true, backgroundColor = 0xFFF8F7F5)
@Composable
private fun AppGuideCardPreviewLight() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Box(Modifier.padding(20.dp)) {
            AppGuideCard(
                step = AppGuideStep.HomeHero,
                stepIndex = 0,
                totalSteps = AppGuideStep.entries.size,
                reducedMotion = true,
                onBack = null,
                onNext = {},
                onSkip = {},
            )
        }
    }
}

@Preview(name = "App guide card dark", showBackground = true, backgroundColor = 0xFF1C1B1C)
@Composable
private fun AppGuideCardPreviewDark() {
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Box(Modifier.padding(20.dp)) {
                AppGuideCard(
                    step = AppGuideStep.Wallets,
                    stepIndex = 6,
                    totalSteps = AppGuideStep.entries.size,
                    reducedMotion = true,
                    onBack = {},
                    onNext = {},
                    onSkip = {},
                )
            }
        }
    }
}
