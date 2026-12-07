package com.buildsbyaman.spendsense.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext

@Composable
fun SpendsenseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    primaryColorArgb: Long? = null,
    secondaryColorArgb: Long? = null,
    content: @Composable () -> Unit,
) {
    val themeColors = remember(primaryColorArgb, secondaryColorArgb) {
        resolveDashboardThemeColors(primaryColorArgb, secondaryColorArgb)
    }
    val onAccent = if (themeColors.secondaryAccent.luminance() > 0.52f) LightInk else Color.White
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> darkColorScheme(
            primary = themeColors.secondaryAccent,
            onPrimary = onAccent,
            secondary = themeColors.darkPrimarySurface,
            onSecondary = DarkInk,
            tertiary = Color(0xFF477058),
            background = DarkCanvas,
            onBackground = DarkInk,
            surface = DarkCanvas,
            onSurface = DarkInk,
            surfaceVariant = Color(0xFF282629),
            onSurfaceVariant = DarkInk.copy(alpha = 0.68f),
            outline = DarkInk.copy(alpha = 0.15f),
        )
        else -> lightColorScheme(
            primary = themeColors.secondaryAccent,
            onPrimary = onAccent,
            secondary = themeColors.lightPrimarySurface,
            onSecondary = LightInk,
            tertiary = Color(0xFFD2EDD8),
            background = LightCanvas,
            onBackground = LightInk,
            surface = LightCanvas,
            onSurface = LightInk,
            surfaceVariant = ProfileLightCanvas,
            onSurfaceVariant = LightInk.copy(alpha = 0.68f),
            outline = LightInk.copy(alpha = 0.15f),
        )
    }

    CompositionLocalProvider(
        LocalDashboardDark provides darkTheme,
        LocalDashboardTheme provides themeColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
