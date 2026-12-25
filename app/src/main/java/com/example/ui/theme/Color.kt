package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Obsidian & Electric Violet Luxury Palette
val ObsidianVoid = Color(0xFF07050D)
val ObsidianBase = Color(0xFF0C0915)
val ObsidianSurface = Color(0xFF130F21)
val ObsidianSurfaceElevated = Color(0xFF1C1630)
val ObsidianSurfaceHigh = Color(0xFF261E40)
val ObsidianBorder = Color(0xFF332852)

val ElectricViolet = Color(0xFF8B5CF6)
val VividPurple = Color(0xFFA855F7)
val NeonMagenta = Color(0xFFC026D3)
val SoftLavender = Color(0xFFC4B5FD)
val DeepIndigo = Color(0xFF4C1D95)

val TextPrimary = Color(0xFFF6F4FA)
val TextSecondary = Color(0xFFB3A9CA)
val TextMuted = Color(0xFF7B7096)

val StatusSaved = Color(0xFF22C55E)
val StatusSavedContainer = Color(0xFF0F2C1E)
val StatusWarning = Color(0xFFF59E0B)
val StatusWarningContainer = Color(0xFF2D210B)
val StatusError = Color(0xFFF43F5E)
val StatusErrorContainer = Color(0xFF32101A)

val PrimaryGradientBrush = Brush.horizontalGradient(
    colors = listOf(Color(0xFF7C3AED), Color(0xFFA855F7), Color(0xFFD946EF))
)

val AccentVerticalGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF1E1438), ObsidianVoid)
)

val CardSheenGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF1F1736),
        Color(0xFF120E20)
    )
)

val MediaScrimBottom = Brush.verticalGradient(
    colors = listOf(
        Color.Transparent,
        Color(0x9907050D),
        Color(0xE607050D)
    )
)

val MediaScrimTop = Brush.verticalGradient(
    colors = listOf(
        Color(0xB307050D),
        Color.Transparent
    )
)
