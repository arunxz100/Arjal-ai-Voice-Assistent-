package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ArjalDarkColorScheme = darkColorScheme(
    primary = NeonRed,
    onPrimary = PureWhite,
    primaryContainer = CrimsonRed,
    onPrimaryContainer = PureWhite,
    secondary = FlameRed,
    onSecondary = ObsidianBlack,
    secondaryContainer = DeepRuby,
    onSecondaryContainer = PureWhite,
    tertiary = CrimsonRed,
    onTertiary = PureWhite,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = DeepCrimsonBg,
    onSurface = PureWhite,
    surfaceVariant = ElevatedDarkSurface,
    onSurfaceVariant = SecondaryGray,
    outline = CrimsonBorder,
    outlineVariant = SubtleGlassBorder,
    error = FlameRed,
    onError = ObsidianBlack
)

private val ArjalShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ArjalTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ArjalDarkColorScheme,
        typography = ArjalTypography,
        shapes = ArjalShapes,
        content = content
    )
}
