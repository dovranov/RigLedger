package com.example

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.AppAccentPalette
import com.example.data.AppCornerStyle
import com.example.data.AppFontPreset
import com.example.data.AppTextScale
import com.example.data.IftaJurisdictionValidator
import com.example.data.ThemeAppearanceConfig
import com.example.data.ThemeMode
import com.example.data.formatSignedCurrency
import com.example.ui.theme.buildAppColorScheme
import com.example.ui.theme.buildAppShapes
import com.example.ui.theme.buildAppTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeAppearanceTest {

    @Test
    fun themeEnumsParseCaseInsensitivelyWithSafeFallbacks() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromRaw(" dark "))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromRaw("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromRaw("invalid"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromRaw(null))

        assertEquals(AppAccentPalette.INTERSTATE_BLUE, AppAccentPalette.fromRaw("interstate_blue"))
        assertEquals(AppAccentPalette.HIGHWAY_AMBER, AppAccentPalette.fromRaw("unknown"))

        assertEquals(AppFontPreset.HIGHWAY, AppFontPreset.fromRaw("HIGHWAY"))
        assertEquals(AppFontPreset.INDUSTRIAL, AppFontPreset.fromRaw(""))

        assertEquals(AppTextScale.CAB_XL, AppTextScale.fromRaw("cab_xl"))
        assertEquals(AppTextScale.STANDARD, AppTextScale.fromRaw(null))

        assertEquals(AppCornerStyle.SHARP, AppCornerStyle.fromRaw("sharp"))
        assertEquals(AppCornerStyle.BALANCED, AppCornerStyle.fromRaw("other"))
    }

    @Test
    fun themeAppearanceConfigTracksDarkFirstDefaultStateAccurately() {
        val defaults = ThemeAppearanceConfig()
        assertEquals(ThemeMode.DARK, defaults.themeMode)
        assertTrue(defaults.isDefault)

        assertFalse(defaults.copy(themeMode = ThemeMode.LIGHT).isDefault)
        assertFalse(defaults.copy(themeMode = ThemeMode.SYSTEM).isDefault)
        assertFalse(defaults.copy(accentPalette = AppAccentPalette.DIESEL_EMERALD).isDefault)
        assertFalse(defaults.copy(useDynamicColor = true).isDefault)
        assertFalse(defaults.copy(fontPreset = AppFontPreset.MODERN).isDefault)
        assertFalse(defaults.copy(textScale = AppTextScale.LARGE).isDefault)
        assertFalse(defaults.copy(cornerStyle = AppCornerStyle.ROUNDED).isDefault)
        assertFalse(defaults.copy(highContrast = true).isDefault)
    }

    @Test
    fun buildAppColorSchemeProducesDistinctPalettesAndHighContrastSurfaces() {
        val lightPrimaries = AppAccentPalette.entries.map { palette ->
            buildAppColorScheme(palette = palette, darkTheme = false, highContrast = false).primary
        }.toSet()
        val darkPrimaries = AppAccentPalette.entries.map { palette ->
            buildAppColorScheme(palette = palette, darkTheme = true, highContrast = false).primary
        }.toSet()

        assertEquals(AppAccentPalette.entries.size, lightPrimaries.size)
        assertEquals(AppAccentPalette.entries.size, darkPrimaries.size)

        val standardDark = buildAppColorScheme(
            palette = AppAccentPalette.HIGHWAY_AMBER,
            darkTheme = true,
            highContrast = false,
        )
        val oledDark = buildAppColorScheme(
            palette = AppAccentPalette.HIGHWAY_AMBER,
            darkTheme = true,
            highContrast = true,
        )
        assertEquals(Color(0xFF06090D), oledDark.background)
        assertNotEquals(standardDark.background, oledDark.background)

        val highContrastLight = buildAppColorScheme(
            palette = AppAccentPalette.INTERSTATE_BLUE,
            darkTheme = false,
            highContrast = true,
        )
        assertEquals(Color(0xFFFFFFFF), highContrastLight.background)
    }

    @Test
    fun buildAppTypographyScalesMonotonicallyAcrossCabTextSizes() {
        val compact = buildAppTypography(AppFontPreset.INDUSTRIAL, AppTextScale.COMPACT)
        val standard = buildAppTypography(AppFontPreset.INDUSTRIAL, AppTextScale.STANDARD)
        val large = buildAppTypography(AppFontPreset.INDUSTRIAL, AppTextScale.LARGE)
        val cabXl = buildAppTypography(AppFontPreset.INDUSTRIAL, AppTextScale.CAB_XL)

        assertTrue(compact.displaySmall.fontSize.value < standard.displaySmall.fontSize.value)
        assertTrue(standard.displaySmall.fontSize.value < large.displaySmall.fontSize.value)
        assertTrue(large.displaySmall.fontSize.value < cabXl.displaySmall.fontSize.value)

        assertTrue(compact.bodyMedium.fontSize.value < standard.bodyMedium.fontSize.value)
        assertTrue(standard.bodyMedium.fontSize.value < large.bodyMedium.fontSize.value)
        assertTrue(large.bodyMedium.fontSize.value < cabXl.bodyMedium.fontSize.value)

        assertEquals(14f * AppTextScale.CAB_XL.multiplier, cabXl.bodyMedium.fontSize.value, 0.01f)
        assertEquals("tnum", standard.displaySmall.fontFeatureSettings)
    }

    @Test
    fun buildAppShapesReturnsDistinctCornerProfilesAndUnifiedBalancedScale() {
        val sharp = buildAppShapes(AppCornerStyle.SHARP)
        val balanced = buildAppShapes(AppCornerStyle.BALANCED)
        val rounded = buildAppShapes(AppCornerStyle.ROUNDED)

        assertNotEquals(sharp, balanced)
        assertNotEquals(balanced, rounded)
        assertNotEquals(sharp, rounded)
        assertEquals(RoundedCornerShape(8.dp), balanced.small)
        assertEquals(RoundedCornerShape(12.dp), balanced.medium)
        assertEquals(RoundedCornerShape(12.dp), balanced.large)
    }

    @Test
    fun signedNetCurrencyDerivesSignFromComputedValue() {
        assertEquals("+$6,001.86", formatSignedCurrency(600_186L))
        assertEquals("-$123.45", formatSignedCurrency(-12_345L))
        assertEquals("$0.00", formatSignedCurrency(0L))
    }

    @Test
    fun iftaStateValidatorAcceptsUsAndCanadianCodesAndRejectsJunk() {
        assertTrue(IftaJurisdictionValidator.isValid("TX"))
        assertTrue(IftaJurisdictionValidator.isValid("ON"))
        assertTrue(IftaJurisdictionValidator.isValid("tx"))
        assertFalse(IftaJurisdictionValidator.isValid("W"))
        assertFalse(IftaJurisdictionValidator.isValid("XA"))
    }
}
