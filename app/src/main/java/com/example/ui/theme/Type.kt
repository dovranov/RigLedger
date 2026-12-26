package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppFontPreset
import com.example.data.AppTextScale
import com.example.data.ThemeAppearanceConfig

val DisplayFontFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold),
)

val BodyFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val MonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold),
)

val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold),
)

val OutfitFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold),
)

val BarlowFontFamily = FontFamily(
    Font(R.font.barlow, FontWeight.Normal),
    Font(R.font.barlow, FontWeight.Medium),
    Font(R.font.barlow, FontWeight.SemiBold),
    Font(R.font.barlow, FontWeight.Bold),
)

val RobotoMonoFontFamily = FontFamily(
    Font(R.font.roboto_mono, FontWeight.Normal),
    Font(R.font.roboto_mono, FontWeight.Medium),
    Font(R.font.roboto_mono, FontWeight.SemiBold),
    Font(R.font.roboto_mono, FontWeight.Bold),
)

val LocalAppMonoFontFamily = staticCompositionLocalOf { MonoFontFamily }
val LocalThemeAppearance = staticCompositionLocalOf { ThemeAppearanceConfig() }

fun displayFontFamilyFor(preset: AppFontPreset): FontFamily = when (preset) {
    AppFontPreset.INDUSTRIAL -> DisplayFontFamily
    AppFontPreset.HIGHWAY -> BarlowFontFamily
    AppFontPreset.MODERN -> OutfitFontFamily
    AppFontPreset.DISPATCH_MONO -> DisplayFontFamily
    AppFontPreset.SYSTEM -> FontFamily.SansSerif
}

fun bodyFontFamilyFor(preset: AppFontPreset): FontFamily = when (preset) {
    AppFontPreset.INDUSTRIAL -> BodyFontFamily
    AppFontPreset.HIGHWAY -> BarlowFontFamily
    AppFontPreset.MODERN -> InterFontFamily
    AppFontPreset.DISPATCH_MONO -> RobotoMonoFontFamily
    AppFontPreset.SYSTEM -> FontFamily.SansSerif
}

fun monoFontFamilyFor(preset: AppFontPreset): FontFamily = when (preset) {
    AppFontPreset.INDUSTRIAL -> MonoFontFamily
    AppFontPreset.HIGHWAY -> MonoFontFamily
    AppFontPreset.MODERN -> MonoFontFamily
    AppFontPreset.DISPATCH_MONO -> RobotoMonoFontFamily
    AppFontPreset.SYSTEM -> FontFamily.Monospace
}

fun buildAppTypography(
    fontPreset: AppFontPreset = AppFontPreset.INDUSTRIAL,
    textScale: AppTextScale = AppTextScale.STANDARD,
): Typography {
    val display = displayFontFamilyFor(fontPreset)
    val body = bodyFontFamilyFor(fontPreset)
    val scale = textScale.multiplier

    fun scaled(sizeSp: Float) = (sizeSp * scale).sp

    return Typography(
        displaySmall = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(30f),
            lineHeight = scaled(36f),
            letterSpacing = (-0.5).sp,
            fontFeatureSettings = "tnum",
        ),
        headlineLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(28f),
            lineHeight = scaled(34f),
            letterSpacing = (-0.4).sp,
            fontFeatureSettings = "tnum",
        ),
        headlineMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(24f),
            lineHeight = scaled(30f),
            letterSpacing = (-0.25).sp,
            fontFeatureSettings = "tnum",
        ),
        headlineSmall = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaled(20f),
            lineHeight = scaled(26f),
            fontFeatureSettings = "tnum",
        ),
        titleLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaled(18f),
            lineHeight = scaled(24f),
            fontFeatureSettings = "tnum",
        ),
        titleMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaled(16f),
            lineHeight = scaled(22f),
            fontFeatureSettings = "tnum",
        ),
        titleSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaled(14f),
            lineHeight = scaled(20f),
            fontFeatureSettings = "tnum",
        ),
        bodyLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = scaled(15f),
            lineHeight = scaled(22f),
            fontFeatureSettings = "tnum",
        ),
        bodyMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = scaled(14f),
            lineHeight = scaled(20f),
            fontFeatureSettings = "tnum",
        ),
        bodySmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = scaled(12f),
            lineHeight = scaled(16f),
            fontFeatureSettings = "tnum",
        ),
        labelLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaled(14f),
            lineHeight = scaled(18f),
            fontFeatureSettings = "tnum",
        ),
        labelMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaled(12f),
            lineHeight = scaled(16f),
            fontFeatureSettings = "tnum",
        ),
        labelSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = scaled(11f),
            lineHeight = scaled(14f),
            letterSpacing = 0.3.sp,
            fontFeatureSettings = "tnum",
        ),
    )
}

val Typography = buildAppTypography(
    fontPreset = AppFontPreset.INDUSTRIAL,
    textScale = AppTextScale.STANDARD,
)
