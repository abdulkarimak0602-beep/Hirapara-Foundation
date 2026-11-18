package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
  primary = EmeraldPrimaryDark,
  onPrimary = EmeraldOnPrimaryDark,
  primaryContainer = EmeraldPrimaryContainerDark,
  onPrimaryContainer = EmeraldOnPrimaryContainerDark,
  secondary = HeritageGoldDark,
  onSecondary = HeritageGoldOnSecondaryDark,
  secondaryContainer = HeritageGoldContainerDark,
  onSecondaryContainer = HeritageGoldOnSecondaryContainerDark,
  tertiary = RiverTealDark,
  onTertiary = RiverTealOnTertiaryDark,
  tertiaryContainer = RiverTealContainerDark,
  onTertiaryContainer = RiverTealOnTertiaryContainerDark,
  background = ForestNightBackground,
  onBackground = ForestNightOnSurface,
  surface = ForestNightSurface,
  onSurface = ForestNightOnSurface,
  surfaceVariant = ForestNightSurfaceVariant,
  onSurfaceVariant = ForestNightOnSurfaceVariant,
  outline = OutlineMuted,
  outlineVariant = ForestNightSurfaceVariant,
  error = ErrorCrimson,
)

private val LightColorScheme = lightColorScheme(
  primary = EmeraldPrimary,
  onPrimary = EmeraldOnPrimary,
  primaryContainer = EmeraldPrimaryContainer,
  onPrimaryContainer = EmeraldOnPrimaryContainer,
  secondary = HeritageGoldSecondary,
  onSecondary = HeritageGoldOnSecondary,
  secondaryContainer = HeritageGoldContainer,
  onSecondaryContainer = HeritageGoldOnSecondaryContainer,
  tertiary = RiverTealTertiary,
  onTertiary = RiverTealOnTertiary,
  tertiaryContainer = RiverTealContainer,
  onTertiaryContainer = RiverTealOnTertiaryContainer,
  background = IvoryBackground,
  onBackground = InkOnBackground,
  surface = IvorySurface,
  onSurface = InkOnSurface,
  surfaceVariant = SoftSageSurfaceVariant,
  onSurfaceVariant = SlateOnSurfaceVariant,
  surfaceContainerLow = SurfaceContainerLow,
  surfaceContainer = SurfaceContainer,
  surfaceContainerHigh = SurfaceContainerHigh,
  outline = OutlineMuted,
  outlineVariant = OutlineSubtle,
  error = ErrorCrimson,
  errorContainer = ErrorContainerLight,
)

val FoundationShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FoundationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = FoundationShapes,
    content = content,
  )
}
