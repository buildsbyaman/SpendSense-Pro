package com.buildsbyaman.spendsense.ui.onboarding

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val RingStrokeColor = OnboardingOrbitalRingColor
private val HaloStrokeColor = OnboardingOrbitalHaloColor
private val AvatarCircleFill = OnboardingAvatarFill
private val AvatarCircleBorder = OnboardingAvatarBorder
private val AvatarIconTint = OnboardingAvatarIconTint

private val BadgeLightTop = Color(0xFFEDF3FF)
private val BadgeLightBottom = Color(0xFFD0DDFB)
private val BadgeBorder = Color.White.copy(alpha = 0.45f)

private val MusicBadgeGreen = Color(0xFF6AB82D)
private val BagBadgeCoral = Color(0xFFD96B62)
private val DollarBadgeBlue = Color(0xFF1664FF)

private val CoralDotColor = OnboardingValidationInk
private val LimeDotColor = Color(0xFFB4F227)
private val ElectricBlueDotColor = Color(0xFF0A5EFF)
private val SubduedBlueDotUpper = Color(0xFF2B457A)
private val SubduedBlueDotLower = Color(0xFF1F335E)

@Composable
internal fun OnboardingOrbitalIllustration(
    modifier: Modifier = Modifier,
) {
    val animate = !rememberReducedMotion()
    val ring1Orbit: State<Float>
    val ring2Orbit: State<Float>
    val ring3Orbit: State<Float>
    val ring4Orbit: State<Float>
    if (!animate) {
        ring1Orbit = remember { mutableFloatStateOf(0f) }
        ring2Orbit = remember { mutableFloatStateOf(0f) }
        ring3Orbit = remember { mutableFloatStateOf(0f) }
        ring4Orbit = remember { mutableFloatStateOf(0f) }
    } else {
        val transition = rememberInfiniteTransition(label = "OrbitalPlanets")
        ring1Orbit = transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 24_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "Ring1Orbit",
        )
        ring2Orbit = transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 34_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "Ring2Orbit",
        )
        ring3Orbit = transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 46_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "Ring3Orbit",
        )
        ring4Orbit = transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 62_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "Ring4Orbit",
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .clearAndSetSemantics {},
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val avatarSize = 48.dp
        val avatarRadiusPx = with(density) { (avatarSize / 2).toPx() }
        val badgeSize = 42.dp
        val badgeHalfPx = with(density) { (badgeSize / 2).toPx() }

        // Scale rings proportionally from width on standard phones, capped by height on compact screens
        // so the outer ring never hits the top/bottom bounds (0.59 * 0.83 = 0.49 < 0.50).
        val orbitUnit = minOf(widthPx, heightPx * 0.83f).coerceAtLeast(1f)
        val center = Offset(x = widthPx * 0.50f, y = heightPx * 0.51f)

        val ring1Radius = orbitUnit * 0.215f
        val ring2Radius = orbitUnit * 0.345f
        val ring3Radius = orbitUnit * 0.465f
        val ring4Radius = orbitUnit * 0.590f

        Canvas(Modifier.fillMaxSize()) {
            val haloStroke = 1.dp.toPx()
            val ringStroke = 1.dp.toPx()

            // Two subtle halos immediately around the center avatar.
            drawCircle(
                color = HaloStrokeColor.copy(alpha = 0.16f),
                radius = avatarRadiusPx + 6.dp.toPx(),
                center = center,
                style = Stroke(width = haloStroke),
            )
            drawCircle(
                color = HaloStrokeColor.copy(alpha = 0.08f),
                radius = avatarRadiusPx + 13.dp.toPx(),
                center = center,
                style = Stroke(width = haloStroke),
            )

            // Four large concentric orbital rings, outer rings extending past screen edges.
            drawCircle(
                color = RingStrokeColor.copy(alpha = 0.17f),
                radius = ring1Radius,
                center = center,
                style = Stroke(width = ringStroke),
            )
            drawCircle(
                color = RingStrokeColor.copy(alpha = 0.14f),
                radius = ring2Radius,
                center = center,
                style = Stroke(width = ringStroke),
            )
            drawCircle(
                color = RingStrokeColor.copy(alpha = 0.11f),
                radius = ring3Radius,
                center = center,
                style = Stroke(width = ringStroke),
            )
            drawCircle(
                color = RingStrokeColor.copy(alpha = 0.075f),
                radius = ring4Radius,
                center = center,
                style = Stroke(width = ringStroke),
            )

            // Sparse solid accent dots orbiting along their rings.
            drawCircle(
                color = CoralDotColor,
                radius = 6.5.dp.toPx(),
                center = polarOffset(center, ring1Radius, degrees = -42f + ring1Orbit.value),
            )
            drawCircle(
                color = LimeDotColor,
                radius = 9.5.dp.toPx(),
                center = polarOffset(center, ring2Radius, degrees = 152f + ring2Orbit.value),
            )
            drawCircle(
                color = SubduedBlueDotUpper,
                radius = 6.5.dp.toPx(),
                center = polarOffset(center, ring3Radius, degrees = -135f + ring3Orbit.value),
            )
            drawCircle(
                color = ElectricBlueDotColor,
                radius = 8.dp.toPx(),
                center = polarOffset(center, ring4Radius, degrees = -34f + ring4Orbit.value),
            )
            drawCircle(
                color = SubduedBlueDotLower,
                radius = 6.dp.toPx(),
                center = polarOffset(center, ring4Radius, degrees = 133f + ring4Orbit.value),
            )
        }

        // Center user avatar icon (generic head-and-shoulders outline inside muted dark-blue circle).
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (center.x - avatarRadiusPx).roundToInt(),
                        y = (center.y - avatarRadiusPx).roundToInt(),
                    )
                }
                .size(avatarSize)
                .background(AvatarCircleFill, CircleShape)
                .border(1.dp, AvatarCircleBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            HomeIcon(
                glyph = HomeGlyph.Profile,
                color = AvatarIconTint,
                modifier = Modifier.size(23.dp),
            )
        }

        // Upper-right: pale circular badge with green music-note outline (Ring 3).
        OrbitalIconBadge(
            center = center,
            orbitRadius = ring3Radius,
            baseDegrees = -69f,
            orbitDegrees = ring3Orbit,
            badgeHalfPx = badgeHalfPx,
            size = badgeSize,
        ) {
            Canvas(Modifier.size(20.dp)) {
                drawMusicNoteGlyph(MusicBadgeGreen)
            }
        }

        // Upper-left: pale circular badge with muted coral shopping-bag outline (Ring 2).
        OrbitalIconBadge(
            center = center,
            orbitRadius = ring2Radius,
            baseDegrees = -155f,
            orbitDegrees = ring2Orbit,
            badgeHalfPx = badgeHalfPx,
            size = badgeSize,
        ) {
            HomeIcon(
                glyph = HomeGlyph.ShoppingBag,
                color = BagBadgeCoral,
                modifier = Modifier.size(20.dp),
            )
        }

        // Lower-right: pale circular badge with blue dollar-sign icon (Ring 2).
        OrbitalIconBadge(
            center = center,
            orbitRadius = ring2Radius,
            baseDegrees = 28f,
            orbitDegrees = ring2Orbit,
            badgeHalfPx = badgeHalfPx,
            size = badgeSize,
        ) {
            Canvas(Modifier.size(20.dp)) {
                drawDollarGlyph(DollarBadgeBlue)
            }
        }
    }
}

@Composable
private fun OrbitalIconBadge(
    center: Offset,
    orbitRadius: Float,
    baseDegrees: Float,
    orbitDegrees: State<Float>,
    badgeHalfPx: Float,
    size: Dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                val position = polarOffset(center, orbitRadius, baseDegrees + orbitDegrees.value)
                translationX = position.x - badgeHalfPx
                translationY = position.y - badgeHalfPx
            }
            .background(
                brush = Brush.verticalGradient(listOf(BadgeLightTop, BadgeLightBottom)),
                shape = CircleShape,
            )
            .border(0.75.dp, BadgeBorder, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

private fun polarOffset(center: Offset, radius: Float, degrees: Float): Offset {
    val radians = degrees * (PI / 180.0)
    return Offset(
        x = center.x + (radius * cos(radians)).toFloat(),
        y = center.y + (radius * sin(radians)).toFloat(),
    )
}

private fun DrawScope.drawMusicNoteGlyph(color: Color) {
    val unit = size.minDimension / 24f
    val stroke = Stroke(width = 1.65f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Left note head
    rotate(degrees = -16f, pivot = Offset(7.4f * unit, 16.8f * unit)) {
        drawOval(
            color = color,
            topLeft = Offset(5.0f * unit, 15.0f * unit),
            size = Size(4.8f * unit, 3.6f * unit),
            style = stroke,
        )
    }

    // Right note head
    rotate(degrees = -16f, pivot = Offset(15.6f * unit, 15.2f * unit)) {
        drawOval(
            color = color,
            topLeft = Offset(13.2f * unit, 13.4f * unit),
            size = Size(4.8f * unit, 3.6f * unit),
            style = stroke,
        )
    }

    // Stems and connecting top beam
    val stemAndBeam = Path().apply {
        moveTo(9.7f * unit, 16.3f * unit)
        lineTo(9.7f * unit, 6.4f * unit)
        lineTo(17.9f * unit, 4.8f * unit)
        lineTo(17.9f * unit, 14.7f * unit)
        moveTo(9.7f * unit, 9.2f * unit)
        lineTo(17.9f * unit, 7.6f * unit)
    }
    drawPath(stemAndBeam, color = color, style = stroke)
}

private fun DrawScope.drawDollarGlyph(color: Color) {
    val unit = size.minDimension / 24f
    val stroke = Stroke(width = 1.7f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Vertical stem
    drawLine(
        color = color,
        start = Offset(12f * unit, 3.8f * unit),
        end = Offset(12f * unit, 20.2f * unit),
        strokeWidth = stroke.width,
        cap = StrokeCap.Round,
    )

    // Balanced S-curve
    val curve = Path().apply {
        moveTo(15.6f * unit, 8.2f * unit)
        cubicTo(
            15.2f * unit, 6.1f * unit,
            8.6f * unit, 5.9f * unit,
            8.5f * unit, 8.9f * unit,
        )
        cubicTo(
            8.4f * unit, 11.7f * unit,
            15.6f * unit, 11.8f * unit,
            15.6f * unit, 14.9f * unit,
        )
        cubicTo(
            15.6f * unit, 18.0f * unit,
            8.7f * unit, 18.0f * unit,
            8.3f * unit, 15.6f * unit,
        )
    }
    drawPath(curve, color = color, style = stroke)
}

@Preview(name = "Orbital illustration", showBackground = true, backgroundColor = 0xFF070A13)
@Composable
private fun OnboardingOrbitalIllustrationPreview() {
    Box(
        Modifier
            .size(width = 393.dp, height = 470.dp)
            .background(Color(0xFF070A13)),
    ) {
        OnboardingOrbitalIllustration(Modifier.fillMaxSize())
    }
}
