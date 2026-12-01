package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
  primary = NeonCyan,
  onPrimary = Color(0xFF03141A),
  primaryContainer = NeonCyanContainer,
  onPrimaryContainer = OnNeonCyanContainer,
  secondary = NeonMagenta,
  onSecondary = Color(0xFF1A0412),
  secondaryContainer = NeonMagentaContainer,
  onSecondaryContainer = OnNeonMagentaContainer,
  tertiary = NeonPurple,
  onTertiary = Color(0xFF12062B),
  tertiaryContainer = NeonPurpleContainer,
  onTertiaryContainer = OnNeonPurpleContainer,
  background = StudioBg,
  onBackground = TextPrimary,
  surface = StudioSurface,
  onSurface = TextPrimary,
  surfaceVariant = StudioCard,
  onSurfaceVariant = TextSecondary,
  outline = StudioBorder,
  outlineVariant = Color(0xFF1C2136)
)

@Composable
fun BooDaBeatTheme(
  content: @Composable () -> Unit,
) {
  // Enforce consistent high-contrast Neon Ghost Studio dark styling
  MaterialTheme(
    colorScheme = DarkColorScheme,
    typography = Typography,
    content = content
  )
}
