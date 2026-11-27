package com.beoskop.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BeoskopDarkColorScheme = darkColorScheme(
    primary = BeoskopBlue,
    onPrimary = BeoskopTextPrimary,
    primaryContainer = BeoskopBlueDark,
    onPrimaryContainer = BeoskopTextPrimary,
    secondary = BeoskopSky,
    onSecondary = BeoskopBlack,
    secondaryContainer = BeoskopSurfaceElevated,
    onSecondaryContainer = BeoskopSky,
    background = BeoskopBlack,
    onBackground = BeoskopTextPrimary,
    surface = BeoskopSurface,
    onSurface = BeoskopTextPrimary,
    surfaceVariant = BeoskopSurfaceElevated,
    onSurfaceVariant = BeoskopTextSecondary,
    outline = BeoskopSurfaceBorder,
    error = BeoskopDanger,
    onError = BeoskopTextPrimary
)

@Composable
fun BeoskopTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BeoskopDarkColorScheme,
        typography = BeoskopTypography,
        content = content
    )
}
