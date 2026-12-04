package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SnyXDarkColorScheme =
  darkColorScheme(
    primary = NeonCyan,
    onPrimary = VoidObsidian,
    primaryContainer = ElevatedCyberSurface,
    onPrimaryContainer = NeonCyan,
    secondary = NeonViolet,
    onSecondary = TextPrimary,
    secondaryContainer = DeepVioletSurface,
    onSecondaryContainer = TextPrimary,
    tertiary = NeonMagenta,
    onTertiary = TextPrimary,
    background = VoidObsidian,
    onBackground = TextPrimary,
    surface = DeepVioletSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedCyberSurface,
    onSurfaceVariant = TextSecondary,
    outline = CardCyberBorder,
    outlineVariant = NeonViolet,
  )

val SnyXShapes =
  Shapes(
    small = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp),
    medium = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
    large = CutCornerShape(topStart = 18.dp, bottomEnd = 18.dp),
  )

@Composable
fun SnyXTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = SnyXDarkColorScheme,
    typography = SnyXTypography,
    shapes = SnyXShapes,
    content = content,
  )
}
