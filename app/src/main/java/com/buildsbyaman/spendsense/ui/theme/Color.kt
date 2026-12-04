package com.buildsbyaman.spendsense.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal val LocalDashboardDark = staticCompositionLocalOf { false }

internal val LightCanvas = Color(0xFFF8F7F5)
internal val DarkCanvas = Color(0xFF1C1B1C)
internal val LightInk = Color(0xFF141414)
internal val DarkInk = Color(0xFFF4F1F4)
internal val LightLavender = Color(0xFFDCD0F0)
internal val DarkLavender = Color(0xFF4D3E65)
internal val ProfileLightCanvas = Color(0xFFF3F2F0)

internal val DashboardOrange = Color(0xFFFF4935)
internal val DashboardCard = RoundedCornerShape(18.dp)

internal val DashboardCanvas: Color
    @Composable get() = if (LocalDashboardDark.current) DarkCanvas else LightCanvas

internal val DashboardInk: Color
    @Composable get() = if (LocalDashboardDark.current) DarkInk else LightInk

internal val DashboardLavender: Color
    @Composable get() = if (LocalDashboardDark.current) DarkLavender else LightLavender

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
internal val OnboardingMuted = Color(0xFF625F67)
internal val OnboardingLavender = Color(0xFFD9C8F2)
internal val OnboardingSoftLavender = Color(0xFFEAE0F8)
internal val OnboardingOrange = Color(0xFFF66D32)
internal val OnboardingDisabledContainer = Color(0xFFEBE7EF)
internal val OnboardingDisabledContent = Color(0xFF8C8792)
internal val OnboardingFieldBorder = Color(0xFFDCD5E3)
