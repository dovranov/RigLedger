package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.AppAccentPalette
import com.example.data.AppCornerStyle
import com.example.data.ThemeAppearanceConfig

private data class AccentTokenSet(
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val lightSecondary: Color,
    val lightSecondaryContainer: Color,
    val lightOnSecondaryContainer: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
    val darkSecondary: Color,
    val darkSecondaryContainer: Color,
    val darkOnSecondaryContainer: Color,
    val darkTertiary: Color,
)

private fun accentTokensFor(palette: AppAccentPalette): AccentTokenSet = when (palette) {
    AppAccentPalette.HIGHWAY_AMBER -> AccentTokenSet(
        lightPrimary = HighwayAmber,
        lightOnPrimary = Color.White,
        lightPrimaryContainer = HighwayAmberSoft,
        lightOnPrimaryContainer = Color(0xFF4A2100),
        lightSecondary = DieselEmerald,
        lightSecondaryContainer = DieselEmeraldContainer,
        lightOnSecondaryContainer = Color(0xFF0B3D1D),
        darkPrimary = HighwayAmberBright,
        darkOnPrimary = AsphaltDeep,
        darkPrimaryContainer = HighwayAmberDarkContainer,
        darkOnPrimaryContainer = HighwayAmberSoft,
        darkSecondary = DieselEmeraldDark,
        darkSecondaryContainer = DieselEmeraldDarkContainer,
        darkOnSecondaryContainer = DieselEmeraldContainer,
        darkTertiary = Color(0xFF60A5FA),
    )

    AppAccentPalette.INTERSTATE_BLUE -> AccentTokenSet(
        lightPrimary = Color(0xFF1D4ED8),
        lightOnPrimary = Color.White,
        lightPrimaryContainer = Color(0xFFDBEAFE),
        lightOnPrimaryContainer = Color(0xFF1E3A8A),
        lightSecondary = DieselEmerald,
        lightSecondaryContainer = DieselEmeraldContainer,
        lightOnSecondaryContainer = Color(0xFF0B3D1D),
        darkPrimary = Color(0xFF60A5FA),
        darkOnPrimary = Color(0xFF091A3A),
        darkPrimaryContainer = Color(0xFF172C59),
        darkOnPrimaryContainer = Color(0xFFDBEAFE),
        darkSecondary = DieselEmeraldDark,
        darkSecondaryContainer = DieselEmeraldDarkContainer,
        darkOnSecondaryContainer = DieselEmeraldContainer,
        darkTertiary = HighwayAmberBright,
    )

    AppAccentPalette.DIESEL_EMERALD -> AccentTokenSet(
        lightPrimary = Color(0xFF15803D),
        lightOnPrimary = Color.White,
        lightPrimaryContainer = Color(0xFFDDF5E5),
        lightOnPrimaryContainer = Color(0xFF0B3D1D),
        lightSecondary = HighwayAmber,
        lightSecondaryContainer = HighwayAmberSoft,
        lightOnSecondaryContainer = Color(0xFF4A2100),
        darkPrimary = Color(0xFF4ADE80),
        darkOnPrimary = Color(0xFF062914),
        darkPrimaryContainer = Color(0xFF113821),
        darkOnPrimaryContainer = Color(0xFFDDF5E5),
        darkSecondary = HighwayAmberBright,
        darkSecondaryContainer = HighwayAmberDarkContainer,
        darkOnSecondaryContainer = HighwayAmberSoft,
        darkTertiary = Color(0xFF38BDF8),
    )

    AppAccentPalette.PETERBILT_CRIMSON -> AccentTokenSet(
        lightPrimary = Color(0xFFC83A2B),
        lightOnPrimary = Color.White,
        lightPrimaryContainer = Color(0xFFFDE2DF),
        lightOnPrimaryContainer = Color(0xFF5D130B),
        lightSecondary = DieselEmerald,
        lightSecondaryContainer = DieselEmeraldContainer,
        lightOnSecondaryContainer = Color(0xFF0B3D1D),
        darkPrimary = Color(0xFFF87171),
        darkOnPrimary = Color(0xFF3F0B07),
        darkPrimaryContainer = Color(0xFF531814),
        darkOnPrimaryContainer = Color(0xFFFDE2DF),
        darkSecondary = DieselEmeraldDark,
        darkSecondaryContainer = DieselEmeraldDarkContainer,
        darkOnSecondaryContainer = DieselEmeraldContainer,
        darkTertiary = HighwayAmberBright,
    )

    AppAccentPalette.COBALT_TEAL -> AccentTokenSet(
        lightPrimary = Color(0xFF0F766E),
        lightOnPrimary = Color.White,
        lightPrimaryContainer = Color(0xFFCCFBF1),
        lightOnPrimaryContainer = Color(0xFF134E4A),
        lightSecondary = HighwayAmber,
        lightSecondaryContainer = HighwayAmberSoft,
        lightOnSecondaryContainer = Color(0xFF4A2100),
        darkPrimary = Color(0xFF2DD4BF),
        darkOnPrimary = Color(0xFF062926),
        darkPrimaryContainer = Color(0xFF123B37),
        darkOnPrimaryContainer = Color(0xFFCCFBF1),
        darkSecondary = HighwayAmberBright,
        darkSecondaryContainer = HighwayAmberDarkContainer,
        darkOnSecondaryContainer = HighwayAmberSoft,
        darkTertiary = Color(0xFF60A5FA),
    )

    AppAccentPalette.CHROME_VIOLET -> AccentTokenSet(
        lightPrimary = Color(0xFF6D28D9),
        lightOnPrimary = Color.White,
        lightPrimaryContainer = Color(0xFFEDE9FE),
        lightOnPrimaryContainer = Color(0xFF3B0764),
        lightSecondary = DieselEmerald,
        lightSecondaryContainer = DieselEmeraldContainer,
        lightOnSecondaryContainer = Color(0xFF0B3D1D),
        darkPrimary = Color(0xFFA78BFA),
        darkOnPrimary = Color(0xFF1F0A4A),
        darkPrimaryContainer = Color(0xFF2E1A5E),
        darkOnPrimaryContainer = Color(0xFFEDE9FE),
        darkSecondary = DieselEmeraldDark,
        darkSecondaryContainer = DieselEmeraldDarkContainer,
        darkOnSecondaryContainer = DieselEmeraldContainer,
        darkTertiary = HighwayAmberBright,
    )
}

fun buildAppColorScheme(
    palette: AppAccentPalette,
    darkTheme: Boolean,
    highContrast: Boolean,
): ColorScheme {
    val tokens = accentTokensFor(palette)
    return if (darkTheme) {
        val bg = if (highContrast) Color(0xFF06090D) else DarkSurface
        val card = if (highContrast) Color(0xFF11161D) else DarkCard
        val surfaceLow = if (highContrast) Color(0xFF0C1016) else Color(0xFF171D25)
        val surfaceHigh = if (highContrast) Color(0xFF1D2632) else DarkSurfaceVariant
        val outlineColor = if (highContrast) Color(0xFF5D6F86) else DarkOutline
        val outlineVariantColor = if (highContrast) Color(0xFF415063) else Color(0xFF2B3543)
        val onBg = if (highContrast) Color.White else Color(0xFFF3F4F6)
        val onVar = if (highContrast) Color(0xFFD6E0EC) else Color(0xFFB4BFCD)

        darkColorScheme(
            primary = tokens.darkPrimary,
            onPrimary = tokens.darkOnPrimary,
            primaryContainer = tokens.darkPrimaryContainer,
            onPrimaryContainer = tokens.darkOnPrimaryContainer,
            secondary = tokens.darkSecondary,
            onSecondary = AsphaltDeep,
            secondaryContainer = tokens.darkSecondaryContainer,
            onSecondaryContainer = tokens.darkOnSecondaryContainer,
            tertiary = tokens.darkTertiary,
            onTertiary = AsphaltDeep,
            background = bg,
            onBackground = onBg,
            surface = card,
            onSurface = onBg,
            surfaceVariant = surfaceHigh,
            onSurfaceVariant = onVar,
            surfaceContainerLowest = if (highContrast) Color.Black else AsphaltDeep,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = card,
            surfaceContainerHigh = surfaceHigh,
            outline = outlineColor,
            outlineVariant = outlineVariantColor,
            error = CrimsonAlertDark,
            onError = AsphaltDeep,
            errorContainer = CrimsonAlertDarkContainer,
            onErrorContainer = CrimsonAlertContainer,
        )
    } else {
        val bg = if (highContrast) Color(0xFFFFFFFF) else AlabasterBg
        val card = AlabasterCard
        val surfaceLow = if (highContrast) Color(0xFFF4F6F8) else Color(0xFFFAF8F4)
        val surfaceHigh = if (highContrast) Color(0xFFE5E9EF) else AlabasterSurfaceVariant
        val outlineColor = if (highContrast) Color(0xFF6B7785) else AlabasterOutline
        val outlineVariantColor = if (highContrast) Color(0xFF94A3B8) else Color(0xFFE4DFD5)
        val onBg = if (highContrast) Color(0xFF0B1016) else AsphaltSlate
        val onVar = if (highContrast) Color(0xFF334155) else SteelMuted

        lightColorScheme(
            primary = tokens.lightPrimary,
            onPrimary = tokens.lightOnPrimary,
            primaryContainer = tokens.lightPrimaryContainer,
            onPrimaryContainer = tokens.lightOnPrimaryContainer,
            secondary = tokens.lightSecondary,
            onSecondary = Color.White,
            secondaryContainer = tokens.lightSecondaryContainer,
            onSecondaryContainer = tokens.lightOnSecondaryContainer,
            tertiary = AsphaltSlate,
            onTertiary = Color.White,
            background = bg,
            onBackground = onBg,
            surface = card,
            onSurface = onBg,
            surfaceVariant = surfaceHigh,
            onSurfaceVariant = onVar,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = card,
            surfaceContainerHigh = surfaceHigh,
            outline = outlineColor,
            outlineVariant = outlineVariantColor,
            error = CrimsonAlert,
            onError = Color.White,
            errorContainer = CrimsonAlertContainer,
            onErrorContainer = Color(0xFF5D130B),
        )
    }
}

fun buildAppShapes(cornerStyle: AppCornerStyle): Shapes = when (cornerStyle) {
    AppCornerStyle.SHARP -> Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(10.dp),
        large = RoundedCornerShape(12.dp),
        extraLarge = RoundedCornerShape(16.dp),
    )

    AppCornerStyle.BALANCED -> Shapes(
        extraSmall = RoundedCornerShape(6.dp),
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(12.dp),
        extraLarge = RoundedCornerShape(24.dp),
    )

    AppCornerStyle.ROUNDED -> Shapes(
        extraSmall = RoundedCornerShape(12.dp),
        small = RoundedCornerShape(18.dp),
        medium = RoundedCornerShape(24.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(34.dp),
    )
}

val RigLedgerShapes = buildAppShapes(AppCornerStyle.BALANCED)

@Composable
fun RigLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    appearance: ThemeAppearanceConfig = ThemeAppearanceConfig(),
    content: @Composable () -> Unit,
) {
    val useDynamic = dynamicColor || appearance.useDynamicColor
    val colorScheme = when {
        useDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> remember(appearance.accentPalette, darkTheme, appearance.highContrast) {
            buildAppColorScheme(
                palette = appearance.accentPalette,
                darkTheme = darkTheme,
                highContrast = appearance.highContrast,
            )
        }
    }

    val typography = remember(appearance.fontPreset, appearance.textScale) {
        buildAppTypography(
            fontPreset = appearance.fontPreset,
            textScale = appearance.textScale,
        )
    }
    val shapes = remember(appearance.cornerStyle) {
        buildAppShapes(appearance.cornerStyle)
    }
    val monoFont = remember(appearance.fontPreset) {
        monoFontFamilyFor(appearance.fontPreset)
    }

    CompositionLocalProvider(
        LocalThemeAppearance provides appearance,
        LocalAppMonoFontFamily provides monoFont,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    RigLedgerTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, content = content)
}
