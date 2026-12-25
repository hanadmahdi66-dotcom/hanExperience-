package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

object LiquidRadii {
    val Icon = 19.dp
    val SmallPill = 14.dp
    val Card = 26.dp
    val Panel = 30.dp
    val Dock = 32.dp
}

private val GlassDarkColorScheme = darkColorScheme(
    primary = IcePrimary,
    onPrimary = OnLightButton,
    primaryContainer = IceAccentDeep,
    onPrimaryContainer = TextPrimary,
    secondary = IceAccent,
    onSecondary = OnLightButton,
    tertiary = ActiveBlue,
    background = ObsidianBase,
    onBackground = TextPrimary,
    surface = ObsidianElevated,
    onSurface = TextPrimary,
    surfaceVariant = GlassSurfaceStrong,
    onSurfaceVariant = TextSecondary,
    outline = GlassStrokeTop,
    outlineVariant = GlassDivider,
)

private val GlassShapes = Shapes(
    small = RoundedCornerShape(LiquidRadii.SmallPill),
    medium = RoundedCornerShape(LiquidRadii.Icon),
    large = RoundedCornerShape(LiquidRadii.Card),
    extraLarge = RoundedCornerShape(LiquidRadii.Dock),
)

@Composable
fun GlassBlurTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GlassDarkColorScheme,
        typography = GlassTypography,
        shapes = GlassShapes,
        content = content,
    )
}
