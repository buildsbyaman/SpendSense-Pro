package com.buildsbyaman.spendsense.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateMeasurement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.NavTransitionSpringDamping
import com.buildsbyaman.spendsense.ui.components.NavTransitionSpringStiffness
import com.buildsbyaman.spendsense.ui.guide.GuideAnchor
import com.buildsbyaman.spendsense.ui.guide.guideAnchor
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.dashboardType

internal enum class HomeSectionTab(val label: String, val glyph: HomeGlyph, val guideAnchor: GuideAnchor) {
    Analytics("Analytics", HomeGlyph.Analytics, GuideAnchor.TabAnalytics),
    Budgets("Budgets", HomeGlyph.Budget, GuideAnchor.TabBudgets),
    Subscriptions("Subscriptions", HomeGlyph.Subscriptions, GuideAnchor.TabSubscriptions),
    Categories("Categories", HomeGlyph.Categories, GuideAnchor.TabCategories),
}

private val HomeTabEasing = CubicBezierEasing(0.22f, 0.8f, 0.25f, 1f)
internal const val TabTransitionMillis = 340

@Stable
internal class TabParallaxState(initialTab: HomeSectionTab) {
    var settledTab by mutableStateOf(initialTab)
    var direction by mutableFloatStateOf(1f)
    val progress = Animatable(1f)
}

internal data class TabParallaxContext(
    val targetTab: HomeSectionTab,
    val state: TabParallaxState,
    val reducedMotion: Boolean,
)

internal val LocalTabParallax = compositionLocalOf<TabParallaxContext?> { null }

internal fun Modifier.tabParallax(
    order: Int,
    distance: Dp = 16.dp,
): Modifier = this then TabParallaxElement(order = order, distance = distance)

private data class TabParallaxElement(
    val order: Int,
    val distance: Dp,
) : ModifierNodeElement<TabParallaxNode>() {
    override fun create(): TabParallaxNode = TabParallaxNode(order = order, distance = distance)

    override fun update(node: TabParallaxNode) {
        if (node.order != order || node.distance != distance) {
            node.order = order
            node.distance = distance
            node.invalidateMeasurement()
        }
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "tabParallax"
        properties["order"] = order
        properties["distance"] = distance
    }
}

private class TabParallaxNode(
    var order: Int,
    var distance: Dp,
) : Modifier.Node(), LayoutModifierNode, CompositionLocalConsumerModifierNode {
    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        val ctx = currentValueOf(LocalTabParallax)
        if (ctx == null || ctx.reducedMotion) {
            return layout(placeable.width, placeable.height) {
                placeable.place(0, 0)
            }
        }
        val distancePx = distance.toPx()
        val layoutSign = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val target = ctx.targetTab
                val state = ctx.state
                val progress = if (target != state.settledTab) 0f else state.progress.value
                if (progress >= 1f) {
                    translationX = 0f
                    alpha = 1f
                } else {
                    val dir = if (target != state.settledTab) {
                        if (target.ordinal >= state.settledTab.ordinal) 1f else -1f
                    } else {
                        state.direction
                    }
                    val delayMillis = order.coerceIn(0, 4) * 20
                    val durationMillis = minOf(300, TabTransitionMillis - delayMillis)
                    val fraction = ((progress * TabTransitionMillis - delayMillis) / durationMillis)
                        .coerceIn(0f, 1f)
                    val eased = HomeTabEasing.transform(fraction)
                    translationX = dir * layoutSign * distancePx * (1f - eased)
                    alpha = 0.38f + 0.62f * eased
                }
            }
        }
    }
}

@Composable
internal fun HomeSectionTabBar(
    activeTab: HomeSectionTab,
    enabled: Boolean,
    reducedMotion: Boolean,
    onSelectTab: (HomeSectionTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabCount = HomeSectionTab.entries.size
    val indicatorPositionState = animateFloatAsState(
        targetValue = activeTab.ordinal.toFloat(),
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = NavTransitionSpringDamping,
                stiffness = NavTransitionSpringStiffness,
                visibilityThreshold = 0.001f,
            )
        },
        label = "homeTabUnderlinePosition",
    )

    val ink = DashboardInk
    val divider = DashboardBorder
    val muted = DashboardMuted
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DashboardCanvas)
            .then(modifier)
            .matchAppRefreshRate()
            .height(IntrinsicSize.Min)
            .drawBehind {
                val tabWidth = size.width / tabCount
                val underlineWidth = tabWidth * 0.65f
                val rawPos = indicatorPositionState.value
                val position = if (layoutDirection == LayoutDirection.Rtl) {
                    tabCount - 1 - rawPos
                } else {
                    rawPos
                }
                val left = tabWidth * position + (tabWidth - underlineWidth) / 2f
                val dividerHeight = 1.dp.toPx()
                val underlineHeight = 2.dp.toPx()
                drawRect(
                    color = divider,
                    topLeft = Offset(0f, size.height - dividerHeight),
                    size = Size(size.width, dividerHeight),
                )
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(left, size.height - underlineHeight),
                    size = Size(underlineWidth, underlineHeight),
                    cornerRadius = CornerRadius(underlineHeight / 2),
                )
            }
            .selectableGroup(),
    ) {
        HomeSectionTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val contentColorState = animateColorAsState(
                targetValue = if (selected) ink else muted,
                animationSpec = if (reducedMotion) {
                    snap()
                } else {
                    spring(dampingRatio = 1f, stiffness = NavTransitionSpringStiffness)
                },
                label = "homeTabColor-${tab.name}",
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 52.dp)
                    .guideAnchor(tab.guideAnchor, cornerRadiusDp = 14f, paddingDp = 2f)
                    .selectable(
                        selected = selected,
                        enabled = enabled,
                        interactionSource = null,
                        indication = ripple(color = ink),
                        role = Role.Tab,
                        onClick = { onSelectTab(tab) },
                    )
                    .padding(start = 1.dp, end = 1.dp, top = 10.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HomeIcon(tab.glyph, colorProvider = { contentColorState.value }, Modifier.size(19.dp))
                BasicText(
                    text = tab.label,
                    style = dashboardType(11, medium = selected, color = ink).copy(textAlign = TextAlign.Center),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = { contentColorState.value },
                )
            }
        }
    }
}
