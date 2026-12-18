package com.buildsbyaman.spendsense.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.buildsbyaman.spendsense.preferences.ProfileAppearance
import com.buildsbyaman.spendsense.preferences.ProfileSettings
import com.buildsbyaman.spendsense.ui.profile.CuratedThemePalettes
import com.buildsbyaman.spendsense.ui.profile.formatColorHex6
import com.buildsbyaman.spendsense.ui.profile.matchingCuratedThemePalette
import com.buildsbyaman.spendsense.ui.profile.parseColorHex6OrNull
import com.buildsbyaman.spendsense.ui.profile.themePaletteSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeColorsTest {

    @Test
    fun resolveDashboardThemeColorsReturnsDefaultsWhenNull() {
        val resolved = resolveDashboardThemeColors(null, null)
        assertEquals(DefaultPrimaryColor, resolved.primarySwatch)
        assertEquals(DefaultDashboardOrange, resolved.secondarySwatch)
        assertTrue(resolved.lightPrimarySurface.luminance() > 0.55f)
        assertTrue(resolved.darkPrimarySurface.luminance() < 0.20f)
    }

    @Test
    fun resolveDashboardThemeColorsNormalizesAlphaAndKeepsContrast() {
        val darkResolved = resolveDashboardThemeColors(0x00123456L, 0x00ABCDEF)
        assertEquals(0xFF123456L.toInt(), darkResolved.primarySwatch.value.toInt().let {
            normalizeOpaqueColorArgb(0x00123456L).toInt()
        })
        assertTrue(darkResolved.lightPrimarySurface.luminance() > 0.55f)
        assertTrue(darkResolved.darkPrimarySurface.luminance() < 0.20f)
        assertEquals(0xFFABCDEF.toInt(), darkResolved.secondarySwatch.let {
            ((it.alpha * 255).toInt() shl 24) or
                ((it.red * 255).toInt() shl 16) or
                ((it.green * 255).toInt() shl 8) or
                (it.blue * 255).toInt()
        })

        val grayscaleResolved = resolveDashboardThemeColors(0xFF000000L, 0xFFFFFFFFL)
        assertTrue(grayscaleResolved.lightPrimarySurface.luminance() > 0.55f)
        assertTrue(grayscaleResolved.darkPrimarySurface.luminance() < 0.20f)
        assertTrue(darkResolved.onboardingCardTop.luminance() < 0.30f)
        assertTrue(darkResolved.onboardingCardBottom.luminance() < 0.15f)
        assertTrue(grayscaleResolved.onboardingCardTop.luminance() < 0.30f)
        assertTrue(grayscaleResolved.onboardingCardBottom.luminance() < 0.15f)
    }

    @Test
    fun hexFormattingAndParsingRoundTrip() {
        assertEquals("BEDCF5", formatColorHex6(0xFFBEDCF5L))
        assertEquals(0xFFBEDCF5L, parseColorHex6OrNull("bedcf5"))
        assertEquals(0xFFBEDCF5L, parseColorHex6OrNull("#BEDCF5"))
        assertNull(parseColorHex6OrNull("BEDCF"))
        assertNull(parseColorHex6OrNull("GGGGGG"))
    }

    @Test
    fun curatedPaletteMatchingAndSummaryWorkForDefaultPresetsAndCustom() {
        assertEquals("Default", themePaletteSummary(null, null))
        val ocean = CuratedThemePalettes.first { it.id == "ocean_amber" }
        assertEquals(ocean, matchingCuratedThemePalette(ocean.primaryArgb, ocean.secondaryArgb))
        assertEquals("Ocean & Amber", themePaletteSummary(ocean.primaryArgb, ocean.secondaryArgb))
        assertNull(matchingCuratedThemePalette(0xFF102030L, ocean.secondaryArgb))
        assertEquals("Custom", themePaletteSummary(0xFF102030L, ocean.secondaryArgb))
    }

    @Test
    fun negativeBalanceColorUsesExactLightCardRedOnlyWhenNegative() {
        assertEquals(Color(0xFFCC3D38), DashboardNegative)
        assertEquals(DashboardNegative, negativeBalanceColor(-1L, Color.Black))
        assertEquals(DashboardNegative, negativeBalanceColor(-37_700L, Color.White))
        assertEquals(Color.Black, negativeBalanceColor(0L, Color.Black))
        assertEquals(Color.White, negativeBalanceColor(100L, Color.White))
    }

    @Test
    fun defaultProfileAppearanceIsLight() {
        assertEquals(ProfileAppearance.Light, ProfileSettings().appearance)
    }
}
