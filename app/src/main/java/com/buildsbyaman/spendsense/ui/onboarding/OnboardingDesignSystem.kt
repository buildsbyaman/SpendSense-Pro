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

internal val OnboardingNavyBase = Color(0xFFF7F9FD)
internal val OnboardingUpperGlowCore = Color(0xFFD8E5FF)
internal val OnboardingUpperGlowMid = Color(0xFFE8F0FF)
internal val OnboardingUpperGlowEdge = Color(0xFFF2F6FF)
internal val OnboardingBottomGlowCore = Color(0xFFDCE7FF)
internal val OnboardingBottomGlowEdge = Color(0xFFEDF2FF)

internal val OnboardingHeadlineInk = Color(0xFF0E1322)
internal val OnboardingCopyInk = Color(0xFF5D667B)
internal val OnboardingPrimaryBlue = Color(0xFF075BFF)
internal val OnboardingRestoreMuted = Color(0xFF646E84)
internal val OnboardingRestoreBright = Color(0xFF0E1322)

internal val OnboardingOrbitalRingColor = Color(0xFF4B68A8)
internal val OnboardingOrbitalHaloColor = Color(0xFF3E5DA1)
internal val OnboardingAvatarFill = Color(0xFFE7EEFF)
internal val OnboardingAvatarBorder = Color(0xFF3B66D6).copy(alpha = 0.24f)
internal val OnboardingAvatarIconTint = Color(0xFF075BFF)

internal val OnboardingFieldContainer = Color(0xFFFFFFFF)
internal val OnboardingFieldContainerFocused = Color(0xFFFFFFFF)
internal val OnboardingFieldBorder = Color(0xFFCFD8EA)
internal val OnboardingDisabledButtonContainer = Color(0xFFE6EBF5)
internal val OnboardingDisabledButtonContent = Color(0xFF7D869C)
internal val OnboardingValidationInk = Color(0xFFC93B32)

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

    // Soft sky-blue radial bloom behind the orbital focal area.
    drawRect(
        brush = Brush.radialGradient(
            0.00f to OnboardingUpperGlowCore.copy(alpha = 0.72f),
            0.42f to OnboardingUpperGlowMid.copy(alpha = 0.46f),
            0.78f to OnboardingUpperGlowEdge.copy(alpha = 0.18f),
            1.00f to Color.Transparent,
            center = Offset(x = w * 0.50f, y = h * upperGlowCenterYFraction),
            radius = maxDim * upperGlowRadiusFraction,
        ),
    )

    // Gentle cool-blue glow near the bottom action area.
    drawRect(
        brush = Brush.radialGradient(
            0.00f to OnboardingBottomGlowCore.copy(alpha = 0.48f),
            0.55f to OnboardingBottomGlowEdge.copy(alpha = 0.22f),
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
