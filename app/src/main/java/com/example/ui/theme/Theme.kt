package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.ThemeMode

private val FitDarkColorScheme = darkColorScheme(
    primary = ElectricLime,
    onPrimary = ObsidianBg,
    primaryContainer = Color(0xFF263607),
    onPrimaryContainer = ElectricLime,
    secondary = SkyCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = Color(0xFF0C2B3E),
    onSecondaryContainer = SkyCyan,
    tertiary = CoralFlame,
    onTertiary = ObsidianBg,
    tertiaryContainer = Color(0xFF3E1911),
    onTertiaryContainer = CoralFlame,
    background = ObsidianBg,
    onBackground = DarkTextPrimary,
    surface = SlateSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateSurfaceElevated,
    surfaceContainerHigh = SlateSurfaceHighest,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1F2A38),
    error = Color(0xFFEF4444),
    onError = Color.White
)

private val FitLightColorScheme = lightColorScheme(
    primary = DeepForestGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCFCE7),
    onPrimaryContainer = Color(0xFF14532D),
    secondary = SkyCyanDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = CoralFlameDark,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFEDD5),
    onTertiaryContainer = Color(0xFF7C2D12),
    background = AlabasterBg,
    onBackground = LightTextPrimary,
    surface = PureWhiteSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = SoftGraySurface,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLow = PureWhiteSurface,
    surfaceContainer = SoftGraySurface,
    surfaceContainerHigh = Color(0xFFE2E8F0),
    outline = LightOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White
)

val FitTrackShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FitTrackTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (isDark) FitDarkColorScheme else FitLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FitTrackTypography,
        shapes = FitTrackShapes,
        content = content
    )
}
