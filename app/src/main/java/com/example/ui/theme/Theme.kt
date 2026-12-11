package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ResonanceDarkColorScheme = darkColorScheme(
  primary = AmberGold,
  onPrimary = ObsidianBackground,
  primaryContainer = AmberContainer,
  onPrimaryContainer = OnAmberContainer,
  secondary = CyanPulse,
  onSecondary = ObsidianBackground,
  secondaryContainer = CyanContainer,
  onSecondaryContainer = OnCyanContainer,
  tertiary = EmeraldDownload,
  onTertiary = ObsidianBackground,
  background = ObsidianBackground,
  onBackground = PearlText,
  surface = StudioSurface,
  onSurface = PearlText,
  surfaceVariant = StudioSurfaceElevated,
  onSurfaceVariant = SlateText,
  surfaceContainerLowest = ObsidianBackground,
  surfaceContainerLow = StudioSurface,
  surfaceContainer = StudioSurfaceElevated,
  surfaceContainerHigh = StudioSurfaceHigh,
  outline = SubtleOutline,
  outlineVariant = SubtleOutline,
  error = CoralError,
  onError = Color.White,
)

private val ResonanceLightColorScheme = lightColorScheme(
  primary = LightPrimary,
  onPrimary = Color.White,
  primaryContainer = Color(0xFFFFE4BA),
  onPrimaryContainer = Color(0xFF361F00),
  secondary = LightSecondary,
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFC9F2F8),
  onSecondaryContainer = Color(0xFF002D35),
  tertiary = Color(0xFF0E875E),
  onTertiary = Color.White,
  background = LightBackground,
  onBackground = LightOnBackground,
  surface = LightSurface,
  onSurface = LightOnBackground,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightSlateText,
  outline = Color(0xFFD5D3CA),
)

val ResonanceShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun ResonanceTheme(
  darkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) ResonanceDarkColorScheme else ResonanceLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = ResonanceTypography,
    shapes = ResonanceShapes,
    content = content,
  )
}
