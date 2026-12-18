package com.buildsbyaman.spendsense.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.ui.components.ProfileAvatar
import com.buildsbyaman.spendsense.ui.components.rememberProfileAvatar
import com.buildsbyaman.spendsense.ui.guide.GuideAnchor
import com.buildsbyaman.spendsense.ui.guide.guideAnchor
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardHeroBottomTint
import com.buildsbyaman.spendsense.ui.theme.DashboardHeroLowerDepth
import com.buildsbyaman.spendsense.ui.theme.DashboardHeroPointerSheen
import com.buildsbyaman.spendsense.ui.theme.DashboardHeroSoftTint
import com.buildsbyaman.spendsense.ui.theme.DashboardHeroUpperBloom
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardLavender
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import com.buildsbyaman.spendsense.ui.theme.dashboardTypeStyle
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private val HomeHeroShape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
private val BalanceTransitionEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private const val BalanceTransitionMillis = 520

@Composable
internal fun DashboardHeroSection(
    firstName: String,
    profileName: String,
    avatarFile: String?,
    balanceCents: Long,
    currencyCode: String,
    formatAmount: (Long) -> String,
    reducedMotion: Boolean,
    collapseController: HeroCollapseController,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ink = DashboardInk
    val density = LocalDensity.current
    val topPadPx = with(density) { 10.dp.roundToPx() }
    val gapPx = with(density) { 20.dp.roundToPx() }
    val expandedBottomPx = with(density) { 26.dp.roundToPx() }
    val collapsedBottomPx = with(density) { 16.dp.roundToPx() }

    val defaultPointer = Offset(0.72f, 0.42f)
    var pointerTarget by remember { mutableStateOf(defaultPointer) }
    var pointerActive by remember { mutableStateOf(false) }

    val animatedPointerPos = animateOffsetAsState(
        targetValue = pointerTarget,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.92f, stiffness = 140f)
        },
        label = "heroPointerLightPosition",
    )
    val animatedPointerStrength = animateFloatAsState(
        targetValue = if (pointerActive) 1f else 0.55f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            tween(durationMillis = 420, easing = BalanceTransitionEasing)
        },
        label = "heroPointerLightStrength",
    )

    val isDark = LocalDashboardDark.current
    val heroTopColor = if (isDark) DashboardCanvas else Color.White
    val softLavender = DashboardHeroSoftTint
    val midTint = DashboardLavender
    val bottomTint = DashboardHeroBottomTint
    val upperBloom = DashboardHeroUpperBloom
    val lowerDepth = DashboardHeroLowerDepth
    val pointerSheen = DashboardHeroPointerSheen

    Box(
        modifier = modifier
            .fillMaxWidth()
            .guideAnchor(GuideAnchor.HomeHero, cornerRadiusDp = 32f, paddingDp = 2f)
            .clip(HomeHeroShape)
            .matchAppRefreshRate()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull() ?: continue
                        val isHoverOrMouse = event.type == PointerEventType.Move ||
                            event.type == PointerEventType.Enter ||
                            change.type == PointerType.Mouse
                        if (event.type == PointerEventType.Exit) {
                            pointerTarget = defaultPointer
                            pointerActive = false
                        } else if (isHoverOrMouse && size.width > 0 && size.height > 0) {
                            pointerTarget = Offset(
                                x = (change.position.x / size.width).coerceIn(0f, 1f),
                                y = (change.position.y / size.height).coerceIn(0f, 1f),
                            )
                            pointerActive = true
                        }
                    }
                }
            }
            .drawBehind {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@drawBehind
                val scroll = collapseController.offsetPx.coerceIn(0f, collapseController.maxCollapsePx)
                val scrollFraction = collapseController.fraction
                val maxDim = maxOf(w, h)

                drawRect(
                    brush = if (isDark) {
                        Brush.verticalGradient(
                            0.00f to heroTopColor,
                            0.08f to lerp(heroTopColor, softLavender, 0.06f),
                            0.18f to lerp(heroTopColor, softLavender, 0.22f),
                            0.30f to lerp(heroTopColor, softLavender, 0.50f),
                            0.44f to lerp(heroTopColor, softLavender, 0.80f),
                            0.58f to softLavender,
                            0.78f to midTint,
                            1.00f to bottomTint,
                            startY = 0f,
                            endY = h,
                        )
                    } else {
                        Brush.verticalGradient(
                            0.00f to heroTopColor,
                            0.10f to lerp(heroTopColor, softLavender, 0.06f),
                            0.20f to lerp(heroTopColor, softLavender, 0.22f),
                            0.32f to lerp(heroTopColor, softLavender, 0.50f),
                            0.46f to lerp(heroTopColor, softLavender, 0.80f),
                            0.60f to softLavender,
                            0.80f to midTint,
                            1.00f to bottomTint,
                            startY = 0f,
                            endY = h,
                        )
                    },
                )

                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(upperBloom, Color.Transparent),
                        center = Offset(
                            x = w * 0.26f + scroll * 0.08f,
                            y = h * 0.54f + scroll * 0.14f,
                        ),
                        radius = maxDim * 0.75f,
                    ),
                )

                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(lowerDepth, Color.Transparent),
                        center = Offset(
                            x = w * 0.82f - scroll * 0.05f,
                            y = h * 0.88f + scroll * 0.12f,
                        ),
                        radius = maxDim * 0.78f,
                    ),
                )

                val pointerPos = animatedPointerPos.value
                val pointerStrength = animatedPointerStrength.value * (1f - 0.65f * scrollFraction)
                if (pointerStrength > 0.01f) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                pointerSheen.copy(alpha = pointerSheen.alpha * pointerStrength),
                                Color.Transparent,
                            ),
                            center = Offset(
                                x = w * pointerPos.x,
                                y = h * pointerPos.y.coerceAtLeast(0.32f) + scroll * 0.08f,
                            ),
                            radius = maxDim * 0.64f,
                        ),
                    )
                }

                // Feather top edge smoothly into heroTopColor with an ease-in-out falloff so there is no crease near the top menu.
                drawRect(
                    brush = if (isDark) {
                        Brush.verticalGradient(
                            0.00f to heroTopColor,
                            0.06f to heroTopColor.copy(alpha = 0.96f),
                            0.14f to heroTopColor.copy(alpha = 0.85f),
                            0.24f to heroTopColor.copy(alpha = 0.65f),
                            0.36f to heroTopColor.copy(alpha = 0.40f),
                            0.48f to heroTopColor.copy(alpha = 0.18f),
                            0.58f to heroTopColor.copy(alpha = 0.05f),
                            0.66f to heroTopColor.copy(alpha = 0f),
                            startY = 0f,
                            endY = h,
                        )
                    } else {
                        Brush.verticalGradient(
                            0.00f to heroTopColor,
                            0.08f to heroTopColor,
                            0.16f to heroTopColor.copy(alpha = 0.94f),
                            0.26f to heroTopColor.copy(alpha = 0.76f),
                            0.38f to heroTopColor.copy(alpha = 0.50f),
                            0.50f to heroTopColor.copy(alpha = 0.24f),
                            0.60f to heroTopColor.copy(alpha = 0.07f),
                            0.70f to heroTopColor.copy(alpha = 0f),
                            startY = 0f,
                            endY = h,
                        )
                    },
                )
            },
    ) {
        Layout(
            content = {
                DashboardHeader(
                    firstName = firstName,
                    profileName = profileName,
                    avatarFile = avatarFile,
                    onOpenProfile = onOpenProfile,
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Total balance",
                        style = dashboardType(14, medium = true, color = ink.copy(alpha = 0.78f)),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    AnimatedHeroBalanceText(
                        balanceCents = balanceCents,
                        currencyCode = currencyCode,
                        formatAmount = formatAmount,
                        reducedMotion = reducedMotion,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Across all your wallets",
                        style = dashboardType(12, color = ink.copy(alpha = 0.68f)),
                        textAlign = TextAlign.Center,
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        ) { measurables, constraints ->
            val headerPlaceable = measurables[0].measure(constraints)
            val balancePlaceable = measurables[1].measure(constraints)
            val collapsedHeight = topPadPx + headerPlaceable.height + collapsedBottomPx
            val expandedHeight = topPadPx + headerPlaceable.height + gapPx + balancePlaceable.height + expandedBottomPx
            val maxCollapse = (expandedHeight - collapsedHeight).coerceAtLeast(1).toFloat()
            collapseController.updateMaxCollapse(maxCollapse)

            val offset = collapseController.offsetPx.coerceIn(0f, maxCollapse)
            val fraction = (offset / maxCollapse).coerceIn(0f, 1f)
            val currentHeight = (expandedHeight - offset).roundToInt().coerceIn(collapsedHeight, expandedHeight)

            layout(constraints.maxWidth, currentHeight) {
                headerPlaceable.placeRelative(0, topPadPx)
                val balanceAlpha = (1f - fraction * 1.18f).coerceIn(0f, 1f)
                if (balanceAlpha > 0.001f) {
                    val balanceScale = 1f - 0.06f * fraction
                    val balanceStartY = topPadPx + headerPlaceable.height + gapPx
                    balancePlaceable.placeRelativeWithLayer(0, balanceStartY) {
                        translationY = -offset * 0.14f
                        scaleX = balanceScale
                        scaleY = balanceScale
                        alpha = balanceAlpha
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    firstName: String,
    profileName: String,
    avatarFile: String?,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val avatarBitmap = rememberProfileAvatar(avatarFile)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Hello, $firstName",
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = dashboardType(28, medium = true),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(48.dp)
                .guideAnchor(GuideAnchor.ProfileButton, isCircle = true, paddingDp = 4f)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onOpenProfile)
                .semantics { contentDescription = "Open profile" },
            contentAlignment = Alignment.Center,
        ) {
            ProfileAvatar(
                name = profileName,
                avatarBitmap = avatarBitmap,
                size = 34.dp,
                textSize = 15,
            )
        }
    }
}

@Composable
private fun AnimatedHeroBalanceText(
    balanceCents: Long,
    currencyCode: String,
    formatAmount: (Long) -> String,
    reducedMotion: Boolean,
) {
    var startCents by remember { mutableLongStateOf(balanceCents) }
    var targetCents by remember { mutableLongStateOf(balanceCents) }
    var lastCurrency by remember { mutableStateOf(currencyCode) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(balanceCents, currencyCode, reducedMotion) {
        if (currencyCode != lastCurrency) {
            lastCurrency = currencyCode
            startCents = balanceCents
            targetCents = balanceCents
            progress.snapTo(1f)
        } else if (balanceCents != targetCents) {
            val currentCents = if (progress.value >= 1f) {
                targetCents
            } else {
                (startCents + (targetCents - startCents) * progress.value.toDouble()).roundToLong()
            }
            startCents = currentCents
            targetCents = balanceCents
            if (reducedMotion) {
                progress.snapTo(1f)
            } else {
                progress.snapTo(0f)
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = BalanceTransitionMillis,
                        easing = BalanceTransitionEasing,
                    ),
                )
            }
        }
    }

    val displayedCents = if (progress.value >= 1f || startCents == targetCents) {
        targetCents
    } else {
        (startCents + (targetCents - startCents) * progress.value.toDouble()).roundToLong()
    }
    val sizingSample = remember(startCents, targetCents, currencyCode) {
        val startText = formatAmount(startCents)
        val targetText = formatAmount(targetCents)
        if (startText.length >= targetText.length) startText else targetText
    }
    AutoFitBalanceText(
        balance = formatAmount(displayedCents),
        sizingReference = sizingSample,
    )
}

@Composable
private fun AutoFitBalanceText(
    balance: String,
    sizingReference: String = balance,
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val fontFamilyResolver = LocalFontFamilyResolver.current
    val layoutDirection = LocalLayoutDirection.current
    val ink = DashboardInk

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val maxWidthPx = constraints.maxWidth
        val fittedStyle = remember(
            sizingReference,
            maxWidthPx,
            ink,
            density,
            fontFamilyResolver,
            layoutDirection,
        ) {
            var chosen = dashboardTypeStyle(16, medium = true, color = ink).copy(
                fontFeatureSettings = "tnum",
                textAlign = TextAlign.Center,
            )
            for (size in 48 downTo 16) {
                val candidate = dashboardTypeStyle(size, medium = true, color = ink).copy(
                    fontFeatureSettings = "tnum",
                    textAlign = TextAlign.Center,
                )
                val measuredWidth = textMeasurer.measure(
                    text = sizingReference,
                    style = candidate,
                    maxLines = 1,
                    softWrap = false,
                    constraints = Constraints(maxWidth = Int.MAX_VALUE),
                ).size.width
                if (measuredWidth <= maxWidthPx) {
                    chosen = candidate
                    break
                }
            }
            chosen
        }
        Text(
            text = balance,
            style = fittedStyle,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
