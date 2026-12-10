package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.NeonAccent
import com.example.domain.model.StudioThemeMode

@Immutable
data class AppForgeExtendedColors(
  val isDark: Boolean,
  val neonPrimary: Color,
  val neonSecondary: Color,
  val neonTertiary: Color,
  val glassSurface: Color,
  val glassSurfaceStrong: Color,
  val glassBorder: Color,
  val codeSurface: Color,
  val success: Color,
  val warning: Color,
  val danger: Color,
)

val LocalAppForgeColors =
  staticCompositionLocalOf {
    AppForgeExtendedColors(
      isDark = true,
      neonPrimary = Color(0xFF00E5FF),
      neonSecondary = Color(0xFF7C4DFF),
      neonTertiary = Color(0xFF00FFA3),
      glassSurface = Color(0xBF121A2B),
      glassSurfaceStrong = Color(0xE6182238),
      glassBorder = Color(0x30FFFFFF),
      codeSurface = Color(0xFF0A0F1A),
      success = StatusEmerald,
      warning = StatusAmber,
      danger = StatusCrimson,
    )
  }

val AppForgeShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun AppForgeTheme(
  themeMode: StudioThemeMode = StudioThemeMode.DARK,
  accent: NeonAccent = NeonAccent.ELECTRIC_CYAN,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val isDark =
    when (themeMode) {
      StudioThemeMode.DARK -> true
      StudioThemeMode.LIGHT -> false
      StudioThemeMode.SYSTEM -> systemDark
    }

  val primary = Color(accent.primaryHex)
  val secondary = Color(accent.secondaryHex)
  val tertiary = Color(accent.tertiaryHex)

  val colorScheme =
    if (isDark) {
      darkColorScheme(
        primary = primary,
        onPrimary = Color(0xFF041018),
        primaryContainer = primary.copy(alpha = 0.18f),
        onPrimaryContainer = primary,
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = secondary.copy(alpha = 0.22f),
        onSecondaryContainer = Color(0xFFE2E8F0),
        tertiary = tertiary,
        onTertiary = Color(0xFF041410),
        background = ObsidianBg,
        onBackground = TextPrimaryDark,
        surface = GraphiteSurface,
        onSurface = TextPrimaryDark,
        surfaceVariant = GraphiteSurfaceElevated,
        onSurfaceVariant = TextSecondaryDark,
        surfaceContainerLowest = ObsidianBg,
        surfaceContainerLow = GraphiteSurface,
        surfaceContainer = GraphiteSurfaceElevated,
        surfaceContainerHigh = GraphiteSurfaceHigh,
        outline = Color(0xFF334155),
        outlineVariant = Color(0xFF1E293B),
        error = StatusCrimson,
        onError = Color.White,
      )
    } else {
      val lightPrimary = primary.copy(red = (primary.red * 0.65f), green = (primary.green * 0.65f), blue = (primary.blue * 0.72f))
      lightColorScheme(
        primary = lightPrimary,
        onPrimary = Color.White,
        primaryContainer = primary.copy(alpha = 0.16f),
        onPrimaryContainer = TextPrimaryLight,
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = secondary.copy(alpha = 0.14f),
        onSecondaryContainer = TextPrimaryLight,
        tertiary = tertiary,
        background = StudioLightBg,
        onBackground = TextPrimaryLight,
        surface = StudioLightSurface,
        onSurface = TextPrimaryLight,
        surfaceVariant = StudioLightElevated,
        onSurfaceVariant = TextSecondaryLight,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF8FAFC),
        surfaceContainer = StudioLightSurface,
        surfaceContainerHigh = StudioLightElevated,
        outline = Color(0xFFCBD5E1),
        outlineVariant = Color(0xFFE2E8F0),
        error = StatusCrimson,
        onError = Color.White,
      )
    }

  val extended =
    if (isDark) {
      AppForgeExtendedColors(
        isDark = true,
        neonPrimary = primary,
        neonSecondary = secondary,
        neonTertiary = tertiary,
        glassSurface = Color(0xBA131C2F),
        glassSurfaceStrong = Color(0xE818233A),
        glassBorder = GlassBorderDark,
        codeSurface = Color(0xFF070B13),
        success = StatusEmerald,
        warning = StatusAmber,
        danger = StatusCrimson,
      )
    } else {
      AppForgeExtendedColors(
        isDark = false,
        neonPrimary = colorScheme.primary,
        neonSecondary = secondary,
        neonTertiary = tertiary,
        glassSurface = Color(0xD9FFFFFF),
        glassSurfaceStrong = Color(0xF5FFFFFF),
        glassBorder = GlassBorderLight,
        codeSurface = Color(0xFFF8FAFC),
        success = Color(0xFF059669),
        warning = Color(0xFFD97706),
        danger = Color(0xFFDC2626),
      )
    }

  CompositionLocalProvider(LocalAppForgeColors provides extended) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppForgeTypography,
      shapes = AppForgeShapes,
      content = content,
    )
  }
}
