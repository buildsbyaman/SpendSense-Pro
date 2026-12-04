package com.buildsbyaman.spendsense.platform

import android.app.Activity
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.FrameRateCategory
import androidx.compose.ui.Modifier
import androidx.compose.ui.preferredFrameRate
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class DisplayRefreshRateMode(
    val label: String,
    val shortBadge: String,
    val subtitle: String,
) {
    Hz90(
        label = "90 Hz",
        shortBadge = "90 Hz",
        subtitle = "Smooth animations & balanced battery",
    ),
    Hz120(
        label = "120 Hz",
        shortBadge = "120 Hz",
        subtitle = "Maximum smoothness for scrolling & gestures",
    ),
    System(
        label = "System",
        shortBadge = "System",
        subtitle = "Follow Android adaptive refresh rate",
    );

    companion object {
        fun fromStorage(value: String?): DisplayRefreshRateMode =
            entries.firstOrNull { it.name == value } ?: Hz90
    }
}

@Immutable
internal data class DisplayRefreshCapability(
    val supportedRatesHz: List<Int>,
    val activeRateHz: Int,
    val maxSupportedHz: Int,
    val supportsArr: Boolean,
) {
    val supports90Hz: Boolean get() = maxSupportedHz >= 85
    val supports120Hz: Boolean get() = maxSupportedHz >= 115

    fun summaryText(): String = when {
        supportedRatesHz.size <= 1 -> "$maxSupportedHz Hz display detected"
        else -> "Display supports ${supportedRatesHz.joinToString(" · ")} Hz"
    }
}

internal val LocalDisplayRefreshRateMode = staticCompositionLocalOf { DisplayRefreshRateMode.Hz90 }

@Composable
internal fun Modifier.matchAppRefreshRate(active: Boolean = true): Modifier =
    appFrameRate(mode = LocalDisplayRefreshRateMode.current, active = active)

internal fun Modifier.appFrameRate(
    mode: DisplayRefreshRateMode,
    active: Boolean = true,
): Modifier {
    if (!active) return this
    return when (mode) {
        DisplayRefreshRateMode.Hz120 -> preferredFrameRate(120f)
        DisplayRefreshRateMode.Hz90 -> preferredFrameRate(90f)
        DisplayRefreshRateMode.System -> preferredFrameRate(FrameRateCategory.High)
    }
}

internal fun resolveAppDisplay(context: Context): Display? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching { context.display }.getOrNull()?.let { return it }
    }
    val displayManager = context.getSystemService(DisplayManager::class.java)
    displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.let { return it }
    @Suppress("DEPRECATION")
    return context.getSystemService(WindowManager::class.java)?.defaultDisplay
}

internal fun inspectDisplayRefreshCapability(context: Context): DisplayRefreshCapability {
    val display = resolveAppDisplay(context)
        ?: return DisplayRefreshCapability(
            supportedRatesHz = listOf(60),
            activeRateHz = 60,
            maxSupportedHz = 60,
            supportsArr = false,
        )
    val activeMode = display.mode
    val seamlessModes = seamlessModesForCurrentResolution(display, activeMode)
    val rates = seamlessModes
        .map { it.refreshRate.roundToInt() }
        .filter { it > 0 }
        .distinct()
        .sorted()
        .ifEmpty { listOf(activeMode.refreshRate.roundToInt().coerceAtLeast(60)) }
    val activeRate = activeMode.refreshRate.roundToInt().coerceAtLeast(60)
    val maxRate = rates.maxOrNull() ?: activeRate
    val arrSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA && display.hasArrSupport()
    return DisplayRefreshCapability(
        supportedRatesHz = rates,
        activeRateHz = activeRate,
        maxSupportedHz = maxRate,
        supportsArr = arrSupported,
    )
}

internal fun chooseRefreshRateHz(
    supportedRates: List<Float>,
    mode: DisplayRefreshRateMode,
): Float? {
    val valid = supportedRates.filter { it >= 24f }.distinct().sorted()
    if (valid.isEmpty()) return null
    return when (mode) {
        DisplayRefreshRateMode.System -> null
        DisplayRefreshRateMode.Hz90 -> {
            val highRates = valid.filter { it >= 85f }
            if (highRates.isEmpty()) {
                null
            } else {
                // Prefer ~90 Hz; on 60/120 LTPO panels without 90 Hz, avoid dropping to 60 Hz.
                highRates.firstOrNull { it <= 95f } ?: highRates.minByOrNull { abs(it - 90f) }
            }
        }
        DisplayRefreshRateMode.Hz120 -> {
            val highRates = valid.filter { it >= 85f }
            if (highRates.isEmpty()) {
                null
            } else {
                highRates.firstOrNull { it >= 115f } ?: highRates.maxOrNull()
            }
        }
    }
}

private fun seamlessModesForCurrentResolution(
    display: Display,
    activeMode: Display.Mode,
): List<Display.Mode> {
    val sameResolution = display.supportedModes.filter { mode ->
        mode.physicalWidth == activeMode.physicalWidth &&
            mode.physicalHeight == activeMode.physicalHeight
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return sameResolution
    }
    val alternatives = activeMode.alternativeRefreshRates
    if (alternatives.isEmpty()) {
        return sameResolution
    }
    val seamless = sameResolution.filter { candidate ->
        abs(candidate.refreshRate - activeMode.refreshRate) < 1f ||
            alternatives.any { alt -> abs(alt - candidate.refreshRate) < 1f }
    }
    return seamless.ifEmpty { sameResolution }
}

internal fun selectDisplayModeForPreference(
    display: Display,
    mode: DisplayRefreshRateMode,
): Display.Mode? {
    if (mode == DisplayRefreshRateMode.System) return null
    val activeMode = display.mode
    val candidates = seamlessModesForCurrentResolution(display, activeMode)
    val chosenRate = chooseRefreshRateHz(candidates.map { it.refreshRate }, mode) ?: return null
    return candidates.minByOrNull { abs(it.refreshRate - chosenRate) }
}

internal fun applyWindowRefreshRate(
    activity: Activity,
    mode: DisplayRefreshRateMode,
) {
    val window = activity.window ?: return
    val display = resolveAppDisplay(activity) ?: return
    val selectedMode = selectDisplayModeForPreference(display, mode)
    val targetModeId = selectedMode?.modeId ?: 0
    val targetPreferredHz = when (mode) {
        DisplayRefreshRateMode.System -> 0f
        DisplayRefreshRateMode.Hz90, DisplayRefreshRateMode.Hz120 -> selectedMode?.refreshRate ?: 0f
    }

    val params = window.attributes
    val modeChanged = params.preferredDisplayModeId != targetModeId
    val rateChanged = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        abs(params.preferredRefreshRate - targetPreferredHz) > 0.1f
    } else {
        false
    }

    if (modeChanged || rateChanged) {
        params.preferredDisplayModeId = targetModeId
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            params.preferredRefreshRate = targetPreferredHz
        }
        window.attributes = params
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        window.setFrameRateBoostOnTouchEnabled(true)
        window.isFrameRatePowerSavingsBalanced = true
    }
}
