package com.buildsbyaman.spendsense.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

internal val LocalDashboardDark = staticCompositionLocalOf { false }

internal const val DefaultPrimaryArgb = 0xFFC7E4FAL
internal const val DefaultSecondaryArgb = 0xFF2563EBL

internal val LightCanvas = Color(0xFFF8F7F5)
internal val DarkCanvas = Color(0xFF1C1B1C)
internal val LightInk = Color(0xFF141414)
internal val DarkInk = Color(0xFFF4F1F4)
internal val ProfileLightCanvas = Color(0xFFF3F2F0)

internal val DefaultPrimaryColor = Color(DefaultPrimaryArgb)
internal val DefaultDashboardOrange = Color(DefaultSecondaryArgb)
internal val DashboardDanger = Color(0xFFFF4935)
internal val DashboardNegative = Color(0xFFCC3D38)
internal val DashboardCard = RoundedCornerShape(18.dp)

internal fun negativeBalanceColor(amount: Long, defaultColor: Color): Color =
    if (amount < 0L) DashboardNegative else defaultColor

@Immutable
internal data class DashboardThemeColors(
    val primarySwatch: Color,
    val secondarySwatch: Color,
    val lightPrimarySurface: Color,
    val darkPrimarySurface: Color,
    val secondaryAccent: Color,
    val lightHeroSoftTint: Color,
    val darkHeroSoftTint: Color,
    val lightHeroBottomTint: Color,
    val darkHeroBottomTint: Color,
    val lightHeroUpperBloom: Color,
    val darkHeroUpperBloom: Color,
    val lightHeroLowerDepth: Color,
    val darkHeroLowerDepth: Color,
    val lightHeroPointerSheen: Color,
    val darkHeroPointerSheen: Color,
    val onboardingCardTop: Color,
    val onboardingCardBottom: Color,
)

private val DefaultDashboardThemeColors = resolveDashboardThemeColors(
    primaryColorArgb = DefaultPrimaryArgb,
    secondaryColorArgb = DefaultSecondaryArgb,
)

internal val LocalDashboardTheme = staticCompositionLocalOf { DefaultDashboardThemeColors }

internal fun normalizeOpaqueColorArgb(argb: Long): Long = (argb or 0xFF000000L) and 0xFFFFFFFFL

internal fun resolveDashboardThemeColors(
    primaryColorArgb: Long?,
    secondaryColorArgb: Long?,
): DashboardThemeColors {
    val effectivePrimary = normalizeOpaqueColorArgb(primaryColorArgb ?: DefaultPrimaryArgb)
    val effectiveSecondary = normalizeOpaqueColorArgb(secondaryColorArgb ?: DefaultSecondaryArgb)
    val swatch = Color(effectivePrimary)
    val secondarySwatch = Color(effectiveSecondary)
    val (hue, sat) = rgbToHueSat(swatch.red, swatch.green, swatch.blue)
    fun hslColor(s: Float, l: Float, alpha: Float = 1f): Color =
        Color.hsl(hue, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f), alpha = alpha)

    val lightSat = if (sat < 0.04f) 0f else (sat * 0.72f).coerceIn(0.22f, 0.68f)
    val darkSat = if (sat < 0.04f) 0f else (sat * 0.48f).coerceIn(0.14f, 0.44f)
    val softLightSat = if (sat < 0.04f) 0f else (lightSat * 0.85f).coerceIn(0.16f, 0.60f)
    val cardSat = if (sat < 0.04f) 0f else (sat * 0.42f).coerceIn(0.14f, 0.36f)

    return DashboardThemeColors(
        primarySwatch = swatch,
        secondarySwatch = secondarySwatch,
        lightPrimarySurface = hslColor(lightSat, 0.86f),
        darkPrimarySurface = hslColor(darkSat, 0.30f),
        secondaryAccent = secondarySwatch,
        lightHeroSoftTint = hslColor(softLightSat, 0.94f),
        darkHeroSoftTint = hslColor(darkSat, 0.24f),
        lightHeroBottomTint = hslColor(lightSat, 0.81f),
        darkHeroBottomTint = hslColor(darkSat, 0.23f),
        lightHeroUpperBloom = hslColor(softLightSat, 0.97f, alpha = 0.62f),
        darkHeroUpperBloom = hslColor(darkSat, 0.42f, alpha = 0.40f),
        lightHeroLowerDepth = hslColor(lightSat, 0.76f, alpha = 0.44f),
        darkHeroLowerDepth = hslColor(darkSat, 0.16f, alpha = 0.54f),
        lightHeroPointerSheen = Color.White.copy(alpha = 0.30f),
        darkHeroPointerSheen = hslColor(darkSat, 0.92f, alpha = 0.16f),
        onboardingCardTop = hslColor(cardSat, 0.44f),
        onboardingCardBottom = hslColor(cardSat, 0.26f),
    )
}

private fun rgbToHueSat(rf: Float, gf: Float, bf: Float): Pair<Float, Float> {
    val max = maxOf(rf, gf, bf)
    val min = minOf(rf, gf, bf)
    val delta = max - min
    val l = (max + min) / 2f
    if (delta == 0f) return 0f to 0f
    val s = delta / (1f - kotlin.math.abs(2f * l - 1f))
    val h = when (max) {
        rf -> ((gf - bf) / delta) % 6f
        gf -> (bf - rf) / delta + 2f
        else -> (rf - gf) / delta + 4f
    } * 60f
    return ((h + 360f) % 360f) to s.coerceIn(0f, 1f)
}

internal val DashboardCanvas: Color
    @Composable get() = if (LocalDashboardDark.current) DarkCanvas else LightCanvas

internal val DashboardInk: Color
    @Composable get() = if (LocalDashboardDark.current) DarkInk else LightInk

internal val DashboardLavender: Color
    @Composable get() = with(LocalDashboardTheme.current) {
        if (LocalDashboardDark.current) darkPrimarySurface else lightPrimarySurface
    }

internal val DashboardOrange: Color
    @Composable get() = LocalDashboardTheme.current.secondaryAccent

internal val DashboardOnAccent: Color
    @Composable get() = if (DashboardOrange.luminance() > 0.52f) LightInk else Color.White

internal val DashboardHeroSoftTint: Color
    @Composable get() = with(LocalDashboardTheme.current) {
        if (LocalDashboardDark.current) darkHeroSoftTint else lightHeroSoftTint
    }

internal val DashboardHeroBottomTint: Color
    @Composable get() = with(LocalDashboardTheme.current) {
        if (LocalDashboardDark.current) darkHeroBottomTint else lightHeroBottomTint
    }

internal val DashboardHeroUpperBloom: Color
    @Composable get() = with(LocalDashboardTheme.current) {
        if (LocalDashboardDark.current) darkHeroUpperBloom else lightHeroUpperBloom
    }

internal val DashboardHeroLowerDepth: Color
    @Composable get() = with(LocalDashboardTheme.current) {
        if (LocalDashboardDark.current) darkHeroLowerDepth else lightHeroLowerDepth
    }

internal val DashboardHeroPointerSheen: Color
    @Composable get() = with(LocalDashboardTheme.current) {
        if (LocalDashboardDark.current) darkHeroPointerSheen else lightHeroPointerSheen
    }

internal val DashboardSurface: Color
    @Composable get() = DashboardInk.copy(alpha = 0.05f)

internal val DashboardMuted: Color
    @Composable get() = DashboardInk.copy(alpha = 0.68f)

internal val DashboardBorder: Color
    @Composable get() = DashboardInk.copy(alpha = 0.15f)

internal val DashboardMint: Color
    @Composable get() = if (LocalDashboardDark.current) Color(0xFF2E4D3B) else Color(0xFFD2EDD8)

internal val DashboardMintBorder: Color
    @Composable get() = if (LocalDashboardDark.current) Color(0xFF477058) else Color(0xFFA9D8B4)

internal val OnboardingPaper = Color(0xFFFAF8F5)
internal val OnboardingInk = Color(0xFF101315)
internal val OnboardingMuted = Color(0xFF5F6268)
internal val OnboardingDisabledContainer = Color(0xFFE9ECF1)
internal val OnboardingDisabledContent = Color(0xFF838790)
internal val OnboardingFieldBorder = Color(0xFFD5D9E0)
