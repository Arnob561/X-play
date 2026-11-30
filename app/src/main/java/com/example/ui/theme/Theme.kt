package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.model.SurfaceStyle

private val XplayDarkColorScheme = darkColorScheme(
  primary = PureWhite,
  onPrimary = ObsidianBlack,
  primaryContainer = SlateElevated,
  onPrimaryContainer = PureWhite,
  secondary = SilverMist,
  onSecondary = ObsidianBlack,
  secondaryContainer = CharcoalMid,
  onSecondaryContainer = SoftWhite,
  tertiary = AccentAndroidM3,
  onTertiary = ObsidianBlack,
  background = ObsidianBlack,
  onBackground = PureWhite,
  surface = CharcoalDeep,
  onSurface = PureWhite,
  surfaceVariant = CharcoalMid,
  onSurfaceVariant = SilverMist,
  outline = SlateBorder,
  outlineVariant = Color(0xFF262930),
  error = AccentHeart,
  onError = PureWhite,
)

val LocalSurfaceStyle = staticCompositionLocalOf { SurfaceStyle.LIQUID_GLASS }

object XplayBrushes {
  val appBackgroundGradient: Brush
    get() = Brush.verticalGradient(
      colors = listOf(
        Color(0xFF21242B),
        Color(0xFF14161A),
        Color(0xFF0C0D10),
        Color(0xFF07080A),
      )
    )

  val cardGradient: Brush
    get() = Brush.linearGradient(
      colors = listOf(
        Color(0xFF252830),
        Color(0xFF17191E),
      )
    )

  val liquidGlassFill: Brush
    get() = Brush.linearGradient(
      colors = listOf(
        Color(0x26FFFFFF),
        Color(0x10FFFFFF),
        Color(0x1A9CA3AF),
      )
    )

  val liquidGlassBorder: Brush
    get() = Brush.linearGradient(
      colors = listOf(
        GlassStrokeStart,
        GlassStrokeMid,
        GlassStrokeEnd,
      )
    )
}

@Composable
fun XplayTheme(
  fontChoice: AppFontChoice = AppFontChoice.PLUS_JAKARTA,
  surfaceStyle: SurfaceStyle = SurfaceStyle.LIQUID_GLASS,
  content: @Composable () -> Unit,
) {
  val typography = createXplayTypography(fontChoice)
  CompositionLocalProvider(LocalSurfaceStyle provides surfaceStyle) {
    MaterialTheme(
      colorScheme = XplayDarkColorScheme,
      typography = typography,
      content = content,
    )
  }
}
