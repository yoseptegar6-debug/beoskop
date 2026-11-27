package com.beoskop.player.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val BeoskopBlack = Color(0xFF000000)
val BeoskopSurface = Color(0xFF0F1218)
val BeoskopSurfaceElevated = Color(0xFF161B25)
val BeoskopSurfaceGlass = Color(0xCC0B0E15)
val BeoskopSurfaceBorder = Color(0xFF232C3D)
val BeoskopBlue = Color(0xFF1E6BFF)
val BeoskopBlueDeep = Color(0xFF0F4AD9)
val BeoskopBlueDark = Color(0xFF144EC2)
val BeoskopSky = Color(0xFF5AA9FF)
val BeoskopTextPrimary = Color(0xFFFFFFFF)
val BeoskopTextSecondary = Color(0xFF9AA4B2)
val BeoskopTextMuted = Color(0xFF6B7484)
val BeoskopDanger = Color(0xFFFF5A5F)
val BeoskopSuccess = Color(0xFF2ED573)

val BeoskopPrimaryGradient = Brush.horizontalGradient(
    colors = listOf(BeoskopBlueDeep, BeoskopBlue, BeoskopSky)
)

val BeoskopPrimaryGradientVertical = Brush.linearGradient(
    colors = listOf(BeoskopBlueDeep, BeoskopBlue, BeoskopSky)
)
