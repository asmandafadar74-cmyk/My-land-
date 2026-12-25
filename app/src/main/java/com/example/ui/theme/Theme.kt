package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val InstaOneDarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = TextPrimary,
    primaryContainer = DeepIndigo,
    onPrimaryContainer = SoftLavender,
    secondary = NeonMagenta,
    onSecondary = TextPrimary,
    secondaryContainer = Color(0xFF3A1244),
    onSecondaryContainer = TextPrimary,
    tertiary = StatusSaved,
    onTertiary = ObsidianVoid,
    tertiaryContainer = StatusSavedContainer,
    onTertiaryContainer = StatusSaved,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianBase,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianBase,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceElevated,
    surfaceContainerHighest = ObsidianSurfaceHigh,
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF231C3A),
    error = StatusError,
    onError = TextPrimary,
    errorContainer = StatusErrorContainer,
    onErrorContainer = StatusError
)

private val InstaOneShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun InstaOneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = InstaOneDarkColorScheme,
        typography = InstaOneTypography,
        shapes = InstaOneShapes,
        content = content
    )
}
