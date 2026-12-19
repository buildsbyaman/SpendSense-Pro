package com.buildsbyaman.spendsense.ui.profile

import com.buildsbyaman.spendsense.ui.components.AppBackHandler as BackHandler
import com.buildsbyaman.spendsense.ui.components.rememberDraftDismiss
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.preferences.ProfileSettings
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.LedgerEditorHeader
import com.buildsbyaman.spendsense.ui.components.LedgerEditorSaveButton
import com.buildsbyaman.spendsense.ui.components.PillSelector
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardHeroBottomTint
import com.buildsbyaman.spendsense.ui.theme.DashboardHeroLowerDepth
import com.buildsbyaman.spendsense.ui.theme.DashboardHeroSoftTint
import com.buildsbyaman.spendsense.ui.theme.DashboardHeroUpperBloom
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardLavender
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardOnAccent
import com.buildsbyaman.spendsense.ui.theme.DashboardOrange
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.LightInk
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardTheme
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import com.buildsbyaman.spendsense.ui.theme.normalizeOpaqueColorArgb
import com.buildsbyaman.spendsense.ui.theme.resolveDashboardThemeColors

internal const val DefaultPrimarySwatchArgb = 0xFFC7E4FAL
internal const val DefaultSecondarySwatchArgb = 0xFF2563EBL

private enum class ThemeColorMode(val label: String) {
    Predefined("Predefined"),
    Custom("Custom"),
}

private enum class ThemeColorTarget(val label: String) {
    Primary("Primary"),
    Secondary("Secondary"),
}

@Immutable
internal data class ThemePalettePreset(
    val id: String,
    val name: String,
    val primaryArgb: Long?,
    val secondaryArgb: Long?,
)

internal val CuratedThemePalettes = listOf(
    ThemePalettePreset("default", "Sky & Cobalt", null, null),
    ThemePalettePreset("lavender_coral", "Lavender & Coral", 0xFFDCD0F0L, 0xFFFF4935L),
    ThemePalettePreset("ocean_amber", "Ocean & Amber", 0xFFBEDCF5L, 0xFFE67E22L),
    ThemePalettePreset("sage_coral", "Sage & Terracotta", 0xFFC8E3D0L, 0xFFD9534FL),
    ThemePalettePreset("rose_plum", "Rose & Plum", 0xFFF5D0DCL, 0xFFBE185DL),
    ThemePalettePreset("mint_emerald", "Mint & Emerald", 0xFFC5ECE0L, 0xFF059669L),
    ThemePalettePreset("sand_amber", "Sand & Espresso", 0xFFEEDCC8L, 0xFFB45309L),
    ThemePalettePreset("slate_indigo", "Slate & Indigo", 0xFFD1D7E8L, 0xFF4F46E5L),
)

internal fun matchingCuratedThemePalette(
    primaryColorArgb: Long?,
    secondaryColorArgb: Long?,
): ThemePalettePreset? {
    val normPrimary = primaryColorArgb?.let(::normalizeOpaqueColorArgb)
    val normSecondary = secondaryColorArgb?.let(::normalizeOpaqueColorArgb)
    return CuratedThemePalettes.firstOrNull { ( _, _, primary, secondary) ->
        (primary?.let(::normalizeOpaqueColorArgb) == normPrimary) &&
            (secondary?.let(::normalizeOpaqueColorArgb) == normSecondary)
    }
}

internal fun themePaletteSummary(
    primaryColorArgb: Long?,
    secondaryColorArgb: Long?,
): String {
    if (primaryColorArgb == null && secondaryColorArgb == null) return "Default"
    return matchingCuratedThemePalette(primaryColorArgb, secondaryColorArgb)?.name ?: "Custom"
}

internal fun formatColorHex6(argb: Long): String = String.format("%06X", argb.toInt() and 0xFFFFFF)

internal fun parseColorHex6OrNull(raw: String): Long? {
    val clean = raw.trim().removePrefix("#")
    if (clean.length != 6 || clean.any { it !in '0'..'9' && it !in 'a'..'f' && it !in 'A'..'F' }) {
        return null
    }
    val rgb = clean.toLongOrNull(16) ?: return null
    return normalizeOpaqueColorArgb(0xFF000000L or rgb)
}

private fun argbToHsv(argb: Long): Triple<Float, Float, Float> {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(normalizeOpaqueColorArgb(argb).toInt(), hsv)
    return Triple(hsv[0], hsv[1], hsv[2])
}

private fun hsvToArgb(hue: Float, sat: Float, value: Float): Long {
    val rgb = android.graphics.Color.HSVToColor(
        floatArrayOf(
            hue.coerceIn(0f, 360f),
            sat.coerceIn(0f, 1f),
            value.coerceIn(0f, 1f),
        ),
    )
    return normalizeOpaqueColorArgb(rgb.toLong())
}

@Composable
internal fun ThemeColorsScreen(
    settings: ProfileSettings,
    onBack: () -> Unit,
    onApply: (primaryColorArgb: Long?, secondaryColorArgb: Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val reducedMotion = rememberReducedMotion()
    val savedPrimary = remember(settings.primaryColorArgb) {
        settings.primaryColorArgb?.let(::normalizeOpaqueColorArgb)
    }
    val savedSecondary = remember(settings.secondaryColorArgb) {
        settings.secondaryColorArgb?.let(::normalizeOpaqueColorArgb)
    }
    val savedPreset = remember(savedPrimary, savedSecondary) {
        matchingCuratedThemePalette(savedPrimary, savedSecondary)
    }

    // Separate state for Predefined palettes vs Custom spectrum colors so switching modes never mixes them.
    var activeMode by rememberSaveable(savedPrimary, savedSecondary) {
        mutableStateOf(
            if (savedPreset != null) ThemeColorMode.Predefined else ThemeColorMode.Custom,
        )
    }
    var selectedPresetId by rememberSaveable(savedPrimary, savedSecondary) {
        mutableStateOf(savedPreset?.id ?: CuratedThemePalettes.first().id)
    }
    var customPrimaryArgb by rememberSaveable(savedPrimary, savedSecondary) {
        mutableLongStateOf(savedPrimary ?: DefaultPrimarySwatchArgb)
    }
    var customSecondaryArgb by rememberSaveable(savedPrimary, savedSecondary) {
        mutableLongStateOf(savedSecondary ?: DefaultSecondarySwatchArgb)
    }
    var activeCustomTarget by rememberSaveable { mutableStateOf(ThemeColorTarget.Primary) }

    val activeCustomColorArgb = when (activeCustomTarget) {
        ThemeColorTarget.Primary -> customPrimaryArgb
        ThemeColorTarget.Secondary -> customSecondaryArgb
    }
    val initialHsv = remember { argbToHsv(activeCustomColorArgb) }
    var hue by rememberSaveable { mutableFloatStateOf(initialHsv.first) }
    var sat by rememberSaveable { mutableFloatStateOf(initialHsv.second) }
    var brightness by rememberSaveable { mutableFloatStateOf(initialHsv.third) }
    var hexInput by rememberSaveable { mutableStateOf(formatColorHex6(activeCustomColorArgb)) }

    fun syncControlsFromArgb(argb: Long) {
        val (h, s, v) = argbToHsv(argb)
        hue = h
        sat = s
        brightness = v
        hexInput = formatColorHex6(argb)
    }

    fun updateActiveCustomColor(argb: Long) {
        val normalized = normalizeOpaqueColorArgb(argb)
        if (activeCustomTarget == ThemeColorTarget.Primary) {
            customPrimaryArgb = normalized
        } else {
            customSecondaryArgb = normalized
        }
    }

    val selectedPreset = CuratedThemePalettes.firstOrNull { it.id == selectedPresetId }
        ?: CuratedThemePalettes.first()
    val effectivePrimaryArgb = when (activeMode) {
        ThemeColorMode.Predefined -> selectedPreset.primaryArgb
        ThemeColorMode.Custom -> customPrimaryArgb
    }
    val effectiveSecondaryArgb = when (activeMode) {
        ThemeColorMode.Predefined -> selectedPreset.secondaryArgb
        ThemeColorMode.Custom -> customSecondaryArgb
    }
    val previewTheme = remember(effectivePrimaryArgb, effectiveSecondaryArgb) {
        resolveDashboardThemeColors(effectivePrimaryArgb, effectiveSecondaryArgb)
    }
    val previewBadge = when (activeMode) {
        ThemeColorMode.Predefined -> {
            if (selectedPreset.primaryArgb == null && selectedPreset.secondaryArgb == null) {
                "Predefined · Default"
            } else {
                "Predefined · ${selectedPreset.name}"
            }
        }
        ThemeColorMode.Custom -> "Custom"
    }
    val hasChanges = effectivePrimaryArgb != savedPrimary || effectiveSecondaryArgb != savedSecondary
    val canReset = activeMode == ThemeColorMode.Custom ||
        effectivePrimaryArgb != null ||
        effectiveSecondaryArgb != null
    val invalidHex = hexInput.length < 6 || parseColorHex6OrNull(hexInput) == null
    val handleBack = rememberDraftDismiss(dirty = hasChanges) {
        focusManager.clearFocus()
        onBack()
    }

    BackHandler(onBack = handleBack)

    Box(modifier.fillMaxSize().background(DashboardCanvas), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            LedgerEditorHeader(
                title = "Theme colors",
                onBack = handleBack,
                enabled = true,
                trailing = {
                    TextButton(
                        onClick = {
                            focusManager.clearFocus()
                            activeMode = ThemeColorMode.Predefined
                            selectedPresetId = CuratedThemePalettes.first().id
                        },
                        enabled = canReset,
                    ) {
                        Text(
                            "Reset",
                            style = dashboardType(
                                14,
                                medium = true,
                                color = if (canReset) DashboardInk else DashboardMuted,
                            ),
                        )
                    }
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 8.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CompositionLocalProvider(LocalDashboardTheme provides previewTheme) {
                    ThemeColorsPreviewCard(badgeLabel = previewBadge)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (activeMode == ThemeColorMode.Predefined) {
                                "Predefined palettes"
                            } else {
                                "Choose custom colors"
                            },
                            modifier = Modifier.semantics { heading() },
                            style = dashboardType(15, medium = true),
                        )
                        Text(
                            if (activeMode == ThemeColorMode.Predefined) {
                                "Curated primary & secondary pairings"
                            } else {
                                "Pick any color from the spectrum"
                            },
                            style = dashboardType(12, color = DashboardMuted),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    PillSelector(
                        label = activeMode.label,
                        glyph = if (activeMode == ThemeColorMode.Predefined) {
                            HomeGlyph.Palette
                        } else {
                            HomeGlyph.Appearance
                        },
                        options = ThemeColorMode.entries,
                        selected = activeMode,
                        optionLabel = { it.label },
                        optionGlyph = { mode ->
                            if (mode == ThemeColorMode.Predefined) {
                                HomeGlyph.Palette
                            } else {
                                HomeGlyph.Appearance
                            }
                        },
                        onSelect = { mode ->
                            focusManager.clearFocus()
                            activeMode = mode
                            if (mode == ThemeColorMode.Custom) {
                                syncControlsFromArgb(
                                    if (activeCustomTarget == ThemeColorTarget.Primary) {
                                        customPrimaryArgb
                                    } else {
                                        customSecondaryArgb
                                    },
                                )
                            }
                        },
                    )
                }
            }

            AnimatedContent(
                targetState = activeMode,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    if (reducedMotion) {
                        (EnterTransition.None togetherWith ExitTransition.None)
                            .using(SizeTransform(clip = false))
                    } else {
                        val enter = fadeIn(spring(dampingRatio = 1f, stiffness = 460f))
                        val exit = fadeOut(spring(dampingRatio = 1f, stiffness = 560f))
                        (enter togetherWith exit).using(SizeTransform(clip = false))
                    }
                },
                label = "ThemeColorModeTransition",
            ) { mode ->
                when (mode) {
                    ThemeColorMode.Predefined -> PredefinedPalettesPanel(
                        selectedPresetId = selectedPresetId,
                        onSelectPreset = { preset ->
                            focusManager.clearFocus()
                            selectedPresetId = preset.id
                        },
                    )
                    ThemeColorMode.Custom -> CustomSpectrumPanel(
                        primaryArgb = customPrimaryArgb,
                        secondaryArgb = customSecondaryArgb,
                        activeTarget = activeCustomTarget,
                        hue = hue,
                        sat = sat,
                        brightness = brightness,
                        hexInput = hexInput,
                        invalidHex = invalidHex,
                        onSelectTarget = { target ->
                            focusManager.clearFocus()
                            activeCustomTarget = target
                            syncControlsFromArgb(
                                if (target == ThemeColorTarget.Primary) {
                                    customPrimaryArgb
                                } else {
                                    customSecondaryArgb
                                },
                            )
                        },
                        onSvChange = { nextSat, nextBrightness ->
                            focusManager.clearFocus()
                            sat = nextSat
                            brightness = nextBrightness
                            val argb = hsvToArgb(hue, nextSat, nextBrightness)
                            updateActiveCustomColor(argb)
                            hexInput = formatColorHex6(argb)
                        },
                        onHueChange = { nextHue ->
                            focusManager.clearFocus()
                            hue = nextHue
                            val argb = hsvToArgb(nextHue, sat, brightness)
                            updateActiveCustomColor(argb)
                            hexInput = formatColorHex6(argb)
                        },
                        onHexChange = { raw ->
                            val filtered = raw.uppercase().filter {
                                it in '0'..'9' || it in 'A'..'F'
                            }.take(6)
                            hexInput = filtered
                            val parsed = parseColorHex6OrNull(filtered)
                            if (parsed != null) {
                                val (h, s, v) = argbToHsv(parsed)
                                hue = h
                                sat = s
                                brightness = v
                                updateActiveCustomColor(parsed)
                            }
                        },
                        onSyncFromCurrentPreview = {
                            focusManager.clearFocus()
                            val nextPrimary = selectedPreset.primaryArgb ?: DefaultPrimarySwatchArgb
                            val nextSecondary = selectedPreset.secondaryArgb ?: DefaultSecondarySwatchArgb
                            customPrimaryArgb = nextPrimary
                            customSecondaryArgb = nextSecondary
                            syncControlsFromArgb(
                                if (activeCustomTarget == ThemeColorTarget.Primary) {
                                    nextPrimary
                                } else {
                                    nextSecondary
                                },
                            )
                        },
                    )
                }
            }

            LedgerEditorSaveButton(
                label = "Apply colors",
                enabled = hasChanges,
                saving = false,
                onClick = {
                    focusManager.clearFocus()
                    onApply(effectivePrimaryArgb, effectiveSecondaryArgb)
                },
            )
        }
    }
}

@Composable
private fun PredefinedPalettesPanel(
    selectedPresetId: String,
    onSelectPreset: (ThemePalettePreset) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .matchAppRefreshRate()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CuratedThemePalettes.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { preset ->
                    PalettePresetCard(
                        preset = preset,
                        selected = selectedPresetId == preset.id,
                        modifier = Modifier.weight(1f),
                    ) { onSelectPreset(preset) }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun CustomSpectrumPanel(
    primaryArgb: Long,
    secondaryArgb: Long,
    activeTarget: ThemeColorTarget,
    hue: Float,
    sat: Float,
    brightness: Float,
    hexInput: String,
    invalidHex: Boolean,
    onSelectTarget: (ThemeColorTarget) -> Unit,
    onSvChange: (Float, Float) -> Unit,
    onHueChange: (Float) -> Unit,
    onHexChange: (String) -> Unit,
    onSyncFromCurrentPreview: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val activeArgb = if (activeTarget == ThemeColorTarget.Primary) primaryArgb else secondaryArgb

    Column(
        modifier = Modifier
            .fillMaxSize()
            .matchAppRefreshRate()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Primary & secondary",
                style = dashboardType(13, medium = true, color = DashboardMuted),
            )
            TextButton(onClick = onSyncFromCurrentPreview) {
                Text("Use preset", style = dashboardType(12, medium = true))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ThemeColorTarget.entries.forEach { target ->
                val selected = activeTarget == target
                val argb = if (target == ThemeColorTarget.Primary) primaryArgb else secondaryArgb
                ThemeTargetPill(
                    target = target,
                    swatchColor = Color(argb),
                    hexCode = "#${formatColorHex6(argb)}",
                    selected = selected,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTarget(target) },
                )
            }
        }

        SaturationBrightnessCanvas(
            hue = hue,
            saturation = sat,
            brightness = brightness,
            onChange = onSvChange,
        )

        HueSpectrumBar(
            hue = hue,
            onHueChange = onHueChange,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(activeArgb))
                    .border(1.dp, DashboardBorder, CircleShape)
                    .semantics {
                        contentDescription = "${activeTarget.label} color swatch #${formatColorHex6(activeArgb)}"
                    },
            )
            OutlinedTextField(
                value = hexInput,
                onValueChange = onHexChange,
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = "Hex color code" },
                singleLine = true,
                isError = invalidHex,
                shape = DashboardCard,
                label = { Text("${activeTarget.label} hex", style = dashboardType(12)) },
                prefix = { Text("#", style = dashboardType(15, medium = true)) },
                textStyle = dashboardType(15, medium = true),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DashboardInk,
                    unfocusedBorderColor = DashboardBorder,
                    errorBorderColor = DashboardDanger,
                    cursorColor = DashboardInk,
                    focusedLabelColor = DashboardInk,
                    unfocusedLabelColor = DashboardMuted,
                    errorLabelColor = DashboardDanger,
                ),
            )
        }
        if (invalidHex) {
            Text(
                "Enter 6 hex characters (0–9, A–F).",
                style = dashboardType(12, color = DashboardDanger),
            )
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun ThemeColorsPreviewCard(badgeLabel: String) {
    val softTop = DashboardHeroSoftTint
    val baseLavender = DashboardLavender
    val bottomTint = DashboardHeroBottomTint
    val upperBloom = DashboardHeroUpperBloom
    val lowerDepth = DashboardHeroLowerDepth
    val accent = DashboardOrange
    val onAccent = DashboardOnAccent

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = DashboardCanvas,
        border = BorderStroke(1.dp, DashboardBorder),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to softTop,
                        0.55f to baseLavender,
                        1f to bottomTint,
                    ),
                )
                .padding(16.dp),
        ) {
            Canvas(Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(upperBloom, Color.Transparent),
                        center = Offset(size.width * 0.22f, size.height * 0.1f),
                        radius = size.maxDimension * 0.65f,
                    ),
                    center = Offset(size.width * 0.22f, size.height * 0.1f),
                    radius = size.maxDimension * 0.65f,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(lowerDepth, Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.9f),
                        radius = size.maxDimension * 0.6f,
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.9f),
                    radius = size.maxDimension * 0.6f,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Live preview", style = dashboardType(12, medium = true, color = DashboardMuted))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(DashboardCanvas.copy(alpha = 0.68f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(badgeLabel, style = dashboardType(11, medium = true))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Total balance", style = dashboardType(12, color = DashboardMuted))
                        Text("$12,480.00", style = dashboardType(22, medium = true))
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(HomeGlyph.Add, onAccent, Modifier.size(17.dp))
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(DashboardCanvas.copy(alpha = 0.86f))
                        .border(1.dp, DashboardBorder, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        HomeIcon(HomeGlyph.Home, accent, Modifier.size(14.dp))
                        Text("Home", style = dashboardType(12, medium = true, color = accent))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        HomeIcon(HomeGlyph.History, DashboardMuted, Modifier.size(14.dp))
                        Text("History", style = dashboardType(12, color = DashboardMuted))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        HomeIcon(HomeGlyph.Wallet, DashboardMuted, Modifier.size(14.dp))
                        Text("Wallets", style = dashboardType(12, color = DashboardMuted))
                    }
                }
            }
        }
    }
}

@Composable
private fun PalettePresetCard(
    preset: ThemePalettePreset,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val primaryColor = Color(preset.primaryArgb ?: DefaultPrimarySwatchArgb)
    val secondaryColor = Color(preset.secondaryArgb ?: DefaultSecondarySwatchArgb)
    Row(
        modifier = modifier
            .heightIn(min = 58.dp)
            .clip(DashboardCard)
            .background(if (selected) DashboardInk.copy(alpha = 0.08f) else DashboardSurface)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) DashboardInk else DashboardBorder,
                shape = DashboardCard,
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.width(34.dp).height(22.dp)) {
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(primaryColor)
                    .border(1.dp, DashboardBorder, CircleShape),
            )
            Box(
                Modifier
                    .offset(x = 12.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(secondaryColor)
                    .border(1.5.dp, DashboardCanvas, CircleShape),
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                preset.name,
                style = dashboardType(13, medium = selected),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (preset.primaryArgb == null && preset.secondaryArgb == null) {
                Text("Default", style = dashboardType(11, color = DashboardMuted))
            }
        }
        if (selected) {
            HomeIcon(HomeGlyph.Check, DashboardInk, Modifier.size(15.dp))
        }
    }
}

@Composable
private fun ThemeTargetPill(
    target: ThemeColorTarget,
    swatchColor: Color,
    hexCode: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(DashboardCard)
            .background(if (selected) DashboardInk.copy(alpha = 0.09f) else DashboardSurface)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) DashboardInk else DashboardBorder,
                shape = DashboardCard,
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .border(1.dp, DashboardBorder, CircleShape),
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(target.label, style = dashboardType(13, medium = true))
            Text(hexCode, style = dashboardType(11, color = DashboardMuted), maxLines = 1)
        }
    }
}

@Composable
private fun SaturationBrightnessCanvas(
    hue: Float,
    saturation: Float,
    brightness: Float,
    onChange: (saturation: Float, brightness: Float) -> Unit,
) {
    val latestOnChange by rememberUpdatedState(onChange)
    val hueColor = remember(hue) {
        Color(hsvToArgb(hue, 1f, 1f))
    }
    val selectedColor = remember(hue, saturation, brightness) {
        Color(hsvToArgb(hue, saturation, brightness))
    }

    fun dispatchAt(pos: Offset, size: IntSize) {
        if (size.width <= 0 || size.height <= 0) return
        val nextSat = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
        val nextVal = (1f - pos.y / size.height.toFloat()).coerceIn(0f, 1f)
        latestOnChange(nextSat, nextVal)
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, DashboardBorder, RoundedCornerShape(16.dp))
            .semantics { contentDescription = "Color spectrum saturation and brightness" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    dispatchAt(down.position, size)
                    drag(down.id) { change ->
                        change.consume()
                        dispatchAt(change.position, size)
                    }
                }
            },
    ) {
        drawRect(Brush.horizontalGradient(listOf(Color.White, hueColor)))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))

        val center = Offset(
            x = (saturation.coerceIn(0f, 1f)) * size.width,
            y = (1f - brightness.coerceIn(0f, 1f)) * size.height,
        )
        val radius = 11.dp.toPx()
        drawCircle(selectedColor, radius = radius, center = center)
        drawCircle(
            color = if (selectedColor.luminance() > 0.65f) LightInk else Color.White,
            radius = radius,
            center = center,
            style = Stroke(width = 2.5.dp.toPx()),
        )
        drawCircle(
            color = Color.Black.copy(alpha = 0.28f),
            radius = radius + 1.5.dp.toPx(),
            center = center,
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

@Composable
private fun HueSpectrumBar(
    hue: Float,
    onHueChange: (Float) -> Unit,
) {
    val latestOnHueChange by rememberUpdatedState(onHueChange)
    val hueStops = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000),
        )
    }
    val thumbColor = remember(hue) { Color(hsvToArgb(hue, 1f, 1f)) }

    fun dispatchAt(pos: Offset, size: IntSize) {
        if (size.width <= 0) return
        val nextHue = ((pos.x / size.width.toFloat()).coerceIn(0f, 1f)) * 360f
        latestOnHueChange(nextHue)
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(CircleShape)
            .border(1.dp, DashboardBorder, CircleShape)
            .semantics { contentDescription = "Hue spectrum slider" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    dispatchAt(down.position, size)
                    drag(down.id) { change ->
                        change.consume()
                        dispatchAt(change.position, size)
                    }
                }
            },
    ) {
        drawRect(Brush.horizontalGradient(hueStops))
        val x = ((hue.coerceIn(0f, 360f) / 360f) * size.width)
            .coerceIn(13.dp.toPx(), (size.width - 13.dp.toPx()).coerceAtLeast(13.dp.toPx()))
        val center = Offset(x, size.height / 2f)
        val radius = 12.dp.toPx()
        drawCircle(thumbColor, radius = radius, center = center)
        drawCircle(Color.White, radius = radius, center = center, style = Stroke(width = 2.5.dp.toPx()))
        drawCircle(
            Color.Black.copy(alpha = 0.25f),
            radius = radius + 1.dp.toPx(),
            center = center,
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

@Preview(name = "Theme colors light", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun ThemeColorsScreenPreview() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        ThemeColorsScreen(
            settings = ProfileSettings(),
            onBack = {},
            onApply = { _, _ -> },
        )
    }
}
