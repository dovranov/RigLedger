package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = HighwayAmberBright,
    onPrimary = AsphaltDeep,
    primaryContainer = HighwayAmberDarkContainer,
    onPrimaryContainer = HighwayAmberSoft,
    secondary = DieselEmeraldDark,
    onSecondary = AsphaltDeep,
    secondaryContainer = DieselEmeraldDarkContainer,
    onSecondaryContainer = DieselEmeraldContainer,
    tertiary = Color(0xFF60A5FA),
    onTertiary = AsphaltDeep,
    background = DarkSurface,
    onBackground = Color(0xFFF3F4F6),
    surface = DarkCard,
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB4BFCD),
    surfaceContainerLowest = AsphaltDeep,
    surfaceContainerLow = Color(0xFF171D25),
    surfaceContainer = DarkCard,
    surfaceContainerHigh = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF2B3543),
    error = CrimsonAlertDark,
    onError = AsphaltDeep,
    errorContainer = CrimsonAlertDarkContainer,
    onErrorContainer = CrimsonAlertContainer,
)

private val LightColorScheme = lightColorScheme(
    primary = HighwayAmber,
    onPrimary = Color.White,
    primaryContainer = HighwayAmberSoft,
    onPrimaryContainer = Color(0xFF4A2100),
    secondary = DieselEmerald,
    onSecondary = Color.White,
    secondaryContainer = DieselEmeraldContainer,
    onSecondaryContainer = Color(0xFF0B3D1D),
    tertiary = AsphaltSlate,
    onTertiary = Color.White,
    background = AlabasterBg,
    onBackground = AsphaltSlate,
    surface = AlabasterCard,
    onSurface = AsphaltSlate,
    surfaceVariant = AlabasterSurfaceVariant,
    onSurfaceVariant = SteelMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAF8F4),
    surfaceContainer = AlabasterCard,
    surfaceContainerHigh = AlabasterSurfaceVariant,
    outline = AlabasterOutline,
    outlineVariant = Color(0xFFE4DFD5),
    error = CrimsonAlert,
    onError = Color.White,
    errorContainer = CrimsonAlertContainer,
    onErrorContainer = Color(0xFF5D130B),
)

val RigLedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun RigLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = RigLedgerShapes,
        content = content,
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    RigLedgerTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, content = content)
}
