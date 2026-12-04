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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = DashboardOrange,
    onPrimary = Color.White,
    secondary = DarkLavender,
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

private val LightColorScheme = lightColorScheme(
    primary = DashboardOrange,
    onPrimary = Color.White,
    secondary = LightLavender,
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

@Composable
fun SpendsenseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(LocalDashboardDark provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
