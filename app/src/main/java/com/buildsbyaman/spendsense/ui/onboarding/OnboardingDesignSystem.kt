package com.buildsbyaman.spendsense.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buildsbyaman.spendsense.ui.components.rememberPressScale
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.theme.OnboardingFont

internal val OnboardingNavyBase = Color(0xFF070A13)
internal val OnboardingUpperGlowCore = Color(0xFF102252)
internal val OnboardingUpperGlowMid = Color(0xFF0B1739)
internal val OnboardingUpperGlowEdge = Color(0xFF080E22)
internal val OnboardingBottomGlowCore = Color(0xFF0E2461)
internal val OnboardingBottomGlowEdge = Color(0xFF0A163A)

internal val OnboardingHeadlineInk = Color(0xFFF6F8FC)
internal val OnboardingCopyInk = Color(0xFF969DAF)
internal val OnboardingPrimaryBlue = Color(0xFF075BFF)
internal val OnboardingRestoreMuted = Color(0xFF8C94A8)
internal val OnboardingRestoreBright = Color(0xFFE4EAFA)

internal val OnboardingOrbitalRingColor = Color(0xFF7E97CF)
internal val OnboardingOrbitalHaloColor = Color(0xFF8AA4DE)
internal val OnboardingAvatarFill = Color(0xFF162344)
internal val OnboardingAvatarBorder = Color(0xFF7B95D1).copy(alpha = 0.28f)
internal val OnboardingAvatarIconTint = Color(0xFFDCE6FF)

internal val OnboardingFieldContainer = Color(0xFF0D1324)
internal val OnboardingFieldContainerFocused = Color(0xFF10182E)
internal val OnboardingFieldBorder = OnboardingOrbitalRingColor.copy(alpha = 0.24f)
internal val OnboardingDisabledButtonContainer = Color(0xFF141C32)
internal val OnboardingDisabledButtonContent = Color(0xFF7D87A3)
internal val OnboardingValidationInk = Color(0xFFE7958A)

internal val OnboardingHorizontalPadding = 22.dp
internal val OnboardingMaxContentWidth = 460.dp

internal fun Modifier.onboardingDarkBackground(
    upperGlowCenterYFraction: Float = 0.36f,
    upperGlowRadiusFraction: Float = 0.58f,
): Modifier = drawBehind {
    drawRect(color = OnboardingNavyBase)
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@drawBehind
    val maxDim = maxOf(w, h)

    // Restrained deep-blue radial glow behind the orbital focal area.
    drawRect(
        brush = Brush.radialGradient(
            0.00f to OnboardingUpperGlowCore.copy(alpha = 0.62f),
            0.42f to OnboardingUpperGlowMid.copy(alpha = 0.34f),
            0.78f to OnboardingUpperGlowEdge.copy(alpha = 0.12f),
            1.00f to Color.Transparent,
            center = Offset(x = w * 0.50f, y = h * upperGlowCenterYFraction),
            radius = maxDim * upperGlowRadiusFraction,
        ),
    )

    // Subtle deep-blue glow near the bottom action area.
    drawRect(
        brush = Brush.radialGradient(
            0.00f to OnboardingBottomGlowCore.copy(alpha = 0.42f),
            0.55f to OnboardingBottomGlowEdge.copy(alpha = 0.18f),
            1.00f to Color.Transparent,
            center = Offset(x = w * 0.50f, y = h * 0.96f),
            radius = maxDim * 0.44f,
        ),
    )
}

@Composable
internal fun OnboardingPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = if (enabled) rememberPressScale(interactionSource, pressedScale = 0.975f) else 1f
    val colorSpec = if (reducedMotion) snap() else tween<Color>(durationMillis = 200)
    val containerColor by animateColorAsState(
        targetValue = if (enabled) OnboardingPrimaryBlue else OnboardingDisabledButtonContainer,
        animationSpec = colorSpec,
        label = "OnboardingPrimaryContainerColor",
    )
    val contentColor by animateColorAsState(
        targetValue = if (enabled) Color.White else OnboardingDisabledButtonContent,
        animationSpec = colorSpec,
        label = "OnboardingPrimaryContentColor",
    )

    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor,
            disabledContentColor = contentColor,
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
    ) {
        Text(
            text = text,
            style = TextStyle(
                color = contentColor,
                fontFamily = OnboardingFont,
                fontWeight = FontWeight.SemiBold,
                fontSynthesis = FontSynthesis.None,
                fontSize = 16.sp,
                lineHeight = 20.sp,
            ),
            maxLines = 1,
        )
    }
}
