package com.buildsbyaman.spendsense.ui.onboarding

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import com.buildsbyaman.spendsense.R
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.theme.LightInk
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardTheme
import com.buildsbyaman.spendsense.ui.theme.OnboardingFont
import com.buildsbyaman.spendsense.ui.theme.OnboardingHeadline
import com.buildsbyaman.spendsense.ui.theme.OnboardingMuted
import com.buildsbyaman.spendsense.ui.theme.OnboardingPaper
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import kotlin.math.roundToInt

private val Paper = OnboardingPaper
private val Muted = OnboardingMuted
private val CardShape = RoundedCornerShape(13.dp)
private val SliderHandleSize = 52.dp

@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
    animateEntrance: Boolean = true,
) {
    val theme = LocalDashboardTheme.current
    val reduced = rememberReducedMotion()
    val skipEntrance = reduced || !animateEntrance
    val motion = if (reduced) remember { mutableFloatStateOf(0f) } else
        rememberInfiniteTransition(label = "Atmosphere").animateFloat(
            -1f, 1f, infiniteRepeatable(tween(4800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "Card drift"
        )
    BoxWithConstraints(modifier.fillMaxSize().background(Paper).windowInsetsPadding(WindowInsets.safeDrawing)) {
        val viewport = maxHeight
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = viewport),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp))
                .background(Brush.verticalGradient(listOf(Color.White, theme.lightHeroSoftTint, theme.lightPrimarySurface))),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Entrance(0, skipEntrance) {
                    Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(start = 28.dp, end = 28.dp, top = 56.dp)) {
                        Text(buildAnnotatedString {
                            append("Your money.\n")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Your business.") }
                        }, style = OnboardingHeadline, color = Color.Black, modifier = Modifier.semantics { heading() })
                        Spacer(Modifier.height(12.dp))
                        Copy("A simpler way to manage your finances. Private, personal, and entirely yours.", 15, Muted)
                    }
                }
                Entrance(90, skipEntrance) {
                    Box(Modifier.fillMaxWidth().height((viewport * .29f).coerceIn(185.dp, 260.dp)), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            val glow = Offset(size.width * (0.63f + (motion.value * 0.08f)), size.height * .6f)
                            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .55f), Color.Transparent), glow, size.height), size.height, glow)
                        }
                        WelcomeCard(front = false, motion = motion)
                        WelcomeCard(front = true, motion = motion)
                    }
                }
            }
            Entrance(180, skipEntrance) {
                Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(horizontal = 28.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Advantage("Completely offline", stringResource(R.string.onboarding_offline_explanation), offline = true)
                    Advantage("Back up on your terms", "Encrypted backups. Restore whenever you need.", false)
                }
            }
            Entrance(260, skipEntrance) {
                Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    StartSlider(onGetStarted)
                    TextButton(onClick = onRestore) {
                        Copy("Already have a backup? ", 13, Muted)
                        Copy("Restore", 13, Color.Black, FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeCard(front: Boolean, motion: State<Float>) {
    val theme = LocalDashboardTheme.current
    val finish = if (front) {
        listOf(Color(0xFF3E424A), Color(0xFF1F2126))
    } else {
        listOf(theme.onboardingCardTop, theme.onboardingCardBottom)
    }
    Box(
        Modifier
            .offset(x = if (front) (-31).dp else 38.dp, y = if (front) 14.dp else (-14).dp)
            .width(194.dp)
            .aspectRatio(1.586f)
            .graphicsLayer {
                val drift = motion.value * if (front) 1f else -1f
                translationY = drift * 3.dp.toPx()
                rotationZ = (if (front) -9f else 13f) + drift
                rotationY = drift * 4f
                cameraDistance = density * 18f
            }
            .background(Brush.linearGradient(finish), CardShape)
            .border(Dp.Hairline, Color.White.copy(alpha = if (front) .14f else .28f), CardShape)
            .clearAndSetSemantics {}
    ) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f)) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Canvas(Modifier.size(24.dp, 18.dp)) {
                    val corners = CornerRadius(3.dp.toPx())
                    drawRoundRect(
                        Brush.linearGradient(listOf(Color(0xFFDDD2BE), Color(0xFF9C9080))),
                        cornerRadius = corners
                    )
                    val contact = Color(0xFF544A42).copy(alpha = .55f)
                    val stroke = 0.7.dp.toPx()
                    drawRoundRect(
                        contact, Offset(size.width * .32f, size.height * .25f),
                        Size(size.width * .36f, size.height * .5f),
                        CornerRadius(2.dp.toPx()), style = Stroke(stroke)
                    )
                    for (fraction in listOf(.38f, .62f)) {
                        val y = size.height * fraction
                        drawLine(contact, Offset(0f, y), Offset(size.width * .32f, y), stroke)
                        drawLine(contact, Offset(size.width * .68f, y), Offset(size.width, y), stroke)
                    }
                }
                Copy(if (front) "•••• 9286" else "•••• 4821", 15, Color.White.copy(alpha = 0.94f), FontWeight.Medium)
                Copy(if (front) "08/32" else "12/29", 10, Color.White.copy(alpha = 0.78f), FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun Entrance(delay: Int, reduced: Boolean, content: @Composable () -> Unit) {
    val value = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) value.snapTo(1f) else value.animateTo(1f, tween(480, delay))
    }
    Box(Modifier.graphicsLayer { alpha = value.value; translationY = (1f - value.value) * 12.dp.toPx() }) { content() }
}

@Composable
private fun Copy(value: String, size: Int, color: Color, weight: FontWeight = FontWeight.Normal) {
    Text(value, color = color, fontSize = size.sp, lineHeight = (size + 6).sp, fontWeight = weight, fontFamily = OnboardingFont)
}

@Composable
private fun Advantage(title: String, body: String, offline: Boolean) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(Modifier.size(24.dp)) {
            val unit = size.width / 24
            val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            if (offline) {
                drawRoundRect(
                    Color.Black, Offset(6 * unit, 2 * unit), Size(12 * unit, 20 * unit),
                    CornerRadius(3 * unit), style = stroke
                )
                drawLine(
                    Color.Black, Offset(10.5f * unit, 18.5f * unit), Offset(13.5f * unit, 18.5f * unit),
                    stroke.width, StrokeCap.Round
                )
            } else {
                val outline = Path().apply {
                    moveTo(4 * unit, 15 * unit)
                    lineTo(4 * unit, 19 * unit)
                    quadraticTo(4 * unit, 21 * unit, 6 * unit, 21 * unit)
                    lineTo(18 * unit, 21 * unit)
                    quadraticTo(20 * unit, 21 * unit, 20 * unit, 19 * unit)
                    lineTo(20 * unit, 15 * unit)
                    moveTo(12 * unit, 15 * unit)
                    lineTo(12 * unit, 3 * unit)
                    moveTo(8 * unit, 7 * unit)
                    lineTo(12 * unit, 3 * unit)
                    lineTo(16 * unit, 7 * unit)
                }
                drawPath(outline, Color.Black, style = stroke)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Copy(title, 16, Color.Black, FontWeight.Bold)
            Copy(body, 14, Muted)
        }
    }
}

@Composable
private fun StartSlider(onStart: () -> Unit) {
    val accent = LocalDashboardTheme.current.secondaryAccent
    val onAccent = if (accent.luminance() > 0.52f) LightInk else Color.White
    val haptic = LocalHapticFeedback.current
    val start by rememberUpdatedState(onStart)
    var position by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val progress by animateFloatAsState(position, if (dragging) snap() else spring(stiffness = 430f), label = "Slider")
    fun complete() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        start()
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(64.dp).background(Color.White, CircleShape)
        .clickable(
            interactionSource = null,
            indication = null,
            onClickLabel = "Get started",
            role = Role.Button,
            onClick = ::complete,
        )
        .padding(6.dp)) {
        val travel = with(LocalDensity.current) { (maxWidth - SliderHandleSize).toPx().coerceAtLeast(1f) }
        Box(
            Modifier.fillMaxSize().drawWithContent {
                // Only draw the part of the label ahead of the handle.
                val leadingEdge = (progress * travel).roundToInt() + SliderHandleSize.toPx()
                clipRect(left = leadingEdge.coerceAtMost(size.width)) { this@drawWithContent.drawContent() }
            },
            contentAlignment = Alignment.Center
        ) {
            Copy("Let's get started", 16, Color.Black, FontWeight.Bold)
        }
        Box(Modifier.align(AbsoluteAlignment.CenterLeft).absoluteOffset { IntOffset((progress * travel).roundToInt(), 0) }
            .size(SliderHandleSize)
            .background(accent, CircleShape)
            .then(
                if (accent.luminance() > 0.85f) {
                    Modifier.border(Dp.Hairline, Color.Black.copy(alpha = 0.14f), CircleShape)
                } else {
                    Modifier
                },
            )
            .pointerInput(travel) {
                detectHorizontalDragGestures(
                    onDragStart = { position = progress; dragging = true },
                    onDragCancel = { dragging = false; position = 0f },
                    onDragEnd = {
                        if (position >= .95f) complete()
                        dragging = false
                        position = 0f
                    }
                ) { change, distance ->
                    change.consume()
                    position = (position + distance / travel).coerceIn(0f, 1f)
                }
            }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(22.dp)) {
                val tip = Offset(size.width * .84f, center.y)
                val wing = size.width * .28f
                drawLine(onAccent, Offset(size.width * .16f, center.y), tip, 2.dp.toPx(), StrokeCap.Round)
                for (direction in listOf(-1, 1)) drawLine(onAccent, tip, tip + Offset(-wing, wing * direction), 2.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

@Preview(name = "Onboarding default", showBackground = true, backgroundColor = 0xFFFAF8F5)
@Composable
private fun OnboardingScreenPreview() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        OnboardingScreen(
            onGetStarted = {},
            onRestore = {},
            animateEntrance = false,
        )
    }
}
