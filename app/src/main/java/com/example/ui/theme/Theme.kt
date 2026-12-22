package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SenszDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = Color(0xFF041319),
    primaryContainer = Color(0xFF083542),
    onPrimaryContainer = NeonCyan,
    secondary = NeonEmerald,
    onSecondary = Color(0xFF041B10),
    secondaryContainer = Color(0xFF0A3623),
    onSecondaryContainer = NeonEmerald,
    tertiary = NeonViolet,
    onTertiary = Color(0xFF1A0D35),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = Color(0xFF2B3456),
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF1F2742),
    error = NeonRose,
    onError = Color.White
)

private val SenszShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SenszCopyIdTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SenszDarkColorScheme,
        typography = AppTypography,
        shapes = SenszShapes,
        content = content
    )
}
