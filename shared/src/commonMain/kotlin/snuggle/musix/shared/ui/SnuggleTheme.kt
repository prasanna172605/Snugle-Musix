package snuggle.musix.shared.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import snuggle.musix.shared.model.SnuggleThemeStyle
import snuggle.musix.shared.ui.components.LocalSharedIsNothingTheme
import snuggle.musix.shared.ui.components.LocalSharedNothingTokens
import snuggle.musix.shared.ui.components.SharedNothingDarkTokens
import snuggle.musix.shared.ui.components.SharedNothingLightTokens
import snuggle.musix.shared.ui.components.SharedNothingRed

/**
 * Default Snuggle brand seed color sampled directly from SimpMusic reference:
 * `D:\SimpMusic Reference\composeApp\src\commonMain\kotlin\com\maxrave\simpmusic\ui\theme\Color.kt:13`
 * `val seed = Color(0xFF8ECAE6)` (light cyan-blue).
 * Material You system-derived palette is intentionally removed; Album Art Theme Recoloring
 * runs as an independent toggle (ON by default).
 */
val SnuggleAndroidDefaultSeedColor = Color(0xFF8ECAE6)

data class SnugglePalette(
  val background: Color = Color(0xFF100E0F),
  val surface: Color = Color(0xFF171415),
  val surfaceElevated: Color = Color(0xFF211C1E),
  val surfaceHover: Color = Color(0xFF2C2628),
  val glassSurface: Color = Color(0x701A1719),
  val glassBorder: Color = Color(0x38FFFFFF),
  val glassHighlight: Color = Color(0x28FFFFFF),
  val accent: Color = SnuggleAndroidDefaultSeedColor,
  val onAccent: Color = Color.White,
  val accentSoft: Color = Color(0x33ED5564),
  val textPrimary: Color = Color(0xFFF6F2F3),
  val textSecondary: Color = Color(0xFFC2B7BA),
  val textMuted: Color = Color(0xFF8C8184),
  val divider: Color = Color(0x1EFFFFFF),
  val error: Color = Color(0xFFFFB4AB),
  val themeStyle: SnuggleThemeStyle = SnuggleThemeStyle.DEFAULT,
  val isDark: Boolean = true,
)

val LocalSnugglePalette = compositionLocalOf { SnugglePalette() }

private val SnuggleTypography = Typography(
  displaySmall = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
  headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
  headlineSmall = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
  titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
  titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
  titleSmall = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
  bodyLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
  bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal),
  bodySmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Normal),
  labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
  labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
  labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp),
)

private val SnuggleShapes = Shapes(
  extraSmall = RoundedCornerShape(24.dp),
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

fun computeSnugglePalette(
  themeStyle: SnuggleThemeStyle,
  pureBlack: Boolean,
  liquidGlassEnabled: Boolean,
  artworkSeedColor: Color?,
  isDark: Boolean = true,
  isNothing: Boolean = themeStyle == SnuggleThemeStyle.NOTHING,
  isMonochrome: Boolean = false,
  selectedSeedColor: Color = SnuggleAndroidDefaultSeedColor,
): SnugglePalette {
  val seed = when {
    isNothing -> SharedNothingRed
    isMonochrome -> if (isDark) Color(0xFFE0E0E0) else Color(0xFF202020)
    artworkSeedColor != null -> artworkSeedColor
    else -> selectedSeedColor
  }

  val accent = when {
    isNothing -> if (isDark) Color(0xFFFFFFFF) else Color(0xFF000000)
    isMonochrome -> if (isDark) Color(0xFFF0F0F0) else Color(0xFF141414)
    isDark -> lerp(seed, Color.White, 0.14f)
    else -> lerp(seed, Color.Black, 0.08f)
  }
  val onAccent = when {
    accent.luminance() > 0.55f -> Color(0xFF121012)
    else -> Color.White
  }

  if (!isDark) {
    val bg = when {
      isNothing -> SharedNothingLightTokens.canvas
      isMonochrome -> Color(0xFFF6F6F6)
      else -> lerp(Color(0xFFFAF7F8), seed, 0.03f)
    }
    val surface = when {
      isNothing -> SharedNothingLightTokens.surface1
      else -> lerp(Color(0xFFFFFFFF), seed, 0.02f)
    }
    val elevated = when {
      isNothing -> SharedNothingLightTokens.surface2
      else -> lerp(Color(0xFFF1ECEE), seed, 0.04f)
    }
    val hover = lerp(elevated, Color.Black, 0.06f)
    val glass = if (liquidGlassEnabled) Color(0xB8FFFFFF) else elevated.copy(alpha = 0.96f)
    return SnugglePalette(
      background = bg,
      surface = surface,
      surfaceElevated = elevated,
      surfaceHover = hover,
      glassSurface = glass,
      glassBorder = if (isNothing) SharedNothingLightTokens.border else Color(0x28000000),
      glassHighlight = Color(0x66FFFFFF),
      accent = accent,
      onAccent = onAccent,
      accentSoft = accent.copy(alpha = 0.16f),
      textPrimary = Color(0xFF141213),
      textSecondary = Color(0xFF544B4E),
      textMuted = Color(0xFF7B7174),
      divider = Color(0x18000000),
      error = Color(0xFFB3261E),
      themeStyle = themeStyle,
      isDark = false,
    )
  }

  val effectivePureBlack = pureBlack || themeStyle == SnuggleThemeStyle.PURE_BLACK || isNothing
  val bg = when {
    effectivePureBlack -> Color.Black
    isMonochrome -> Color(0xFF101010)
    else -> lerp(Color(0xFF111011), seed, 0.04f)
  }
  val surface = when {
    isNothing -> SharedNothingDarkTokens.surface1
    effectivePureBlack -> Color(0xFF0C0C0C)
    isMonochrome -> Color(0xFF171717)
    else -> lerp(Color(0xFF171516), seed, 0.05f)
  }
  val elevated = when {
    isNothing -> SharedNothingDarkTokens.surface2
    effectivePureBlack -> Color(0xFF1B1B1B)
    isMonochrome -> Color(0xFF212121)
    else -> lerp(Color(0xFF211E20), seed, 0.06f)
  }
  val hover = when {
    isNothing -> Color(0xFF242424)
    effectivePureBlack -> Color(0xFF222222)
    isMonochrome -> Color(0xFF2B2B2B)
    else -> lerp(Color(0xFF2B2729), seed, 0.08f)
  }
  val glass = if (liquidGlassEnabled) {
    lerp(Color(0xFF191719), seed, 0.08f).copy(alpha = 0.56f)
  } else {
    elevated.copy(alpha = 0.96f)
  }
  val border = when {
    isNothing -> SharedNothingDarkTokens.border
    liquidGlassEnabled -> Color(0x4DFFFFFF)
    else -> Color(0x26FFFFFF)
  }
  return SnugglePalette(
    background = bg,
    surface = surface,
    surfaceElevated = elevated,
    surfaceHover = hover,
    glassSurface = glass,
    glassBorder = border,
    glassHighlight = if (liquidGlassEnabled) Color(0x33FFFFFF) else Color(0x14FFFFFF),
    accent = accent,
    onAccent = onAccent,
    accentSoft = accent.copy(alpha = 0.22f),
    textPrimary = Color(0xFFF6F2F3),
    textSecondary = if (isNothing || isMonochrome) Color(0xFFB8B8B8) else lerp(Color(0xFFC4BEC0), seed, 0.05f),
    textMuted = if (isNothing || isMonochrome) Color(0xFF7A7A7A) else Color(0xFF8C8587),
    divider = if (isNothing) Color(0x26FFFFFF) else Color(0x1AFFFFFF),
    error = Color(0xFFFFB4AB),
    themeStyle = themeStyle,
    isDark = true,
  )
}

private fun buildColorScheme(palette: SnugglePalette, pureBlack: Boolean, isNothing: Boolean): ColorScheme {
  if (!palette.isDark) {
    return lightColorScheme(
      primary = palette.accent,
      onPrimary = palette.onAccent,
      primaryContainer = lerp(palette.surface, palette.accent, 0.16f),
      onPrimaryContainer = lerp(palette.accent, Color.Black, 0.45f),
      secondary = lerp(Color(0xFF6B5B5E), palette.accent, 0.20f),
      onSecondary = Color.White,
      secondaryContainer = lerp(palette.surfaceElevated, palette.accent, 0.12f),
      onSecondaryContainer = palette.textPrimary,
      background = palette.background,
      onBackground = palette.textPrimary,
      surface = palette.surface,
      onSurface = palette.textPrimary,
      surfaceVariant = palette.surfaceElevated,
      onSurfaceVariant = palette.textSecondary,
      surfaceContainerLowest = Color.White,
      surfaceContainerLow = palette.background,
      surfaceContainer = palette.surface,
      surfaceContainerHigh = palette.surfaceElevated,
      surfaceContainerHighest = palette.surfaceHover,
      outline = palette.glassBorder,
      outlineVariant = palette.divider,
      error = palette.error,
    )
  }
  return darkColorScheme(
    primary = palette.accent,
    onPrimary = palette.onAccent,
    primaryContainer = lerp(palette.surface, palette.accent, 0.30f),
    onPrimaryContainer = lerp(palette.accent, Color.White, 0.72f),
    secondary = lerp(Color(0xFFD6C8CB), palette.accent, 0.14f),
    onSecondary = Color(0xFF22181A),
    secondaryContainer = lerp(palette.surfaceElevated, palette.accent, 0.14f),
    onSecondaryContainer = palette.textPrimary,
    background = palette.background,
    onBackground = palette.textPrimary,
    surface = palette.surface,
    onSurface = palette.textPrimary,
    surfaceVariant = palette.surfaceElevated,
    onSurfaceVariant = palette.textSecondary,
    surfaceContainerLowest = if (pureBlack || isNothing) Color.Black else lerp(Color.Black, palette.surface, 0.45f),
    surfaceContainerLow = if (pureBlack) Color(0xFF0C0C0C) else lerp(palette.background, palette.surface, 0.65f),
    surfaceContainer = if (pureBlack) Color(0xFF141414) else palette.surface,
    surfaceContainerHigh = if (pureBlack) Color(0xFF1B1B1B) else palette.surfaceElevated,
    surfaceContainerHighest = if (pureBlack) Color(0xFF222222) else palette.surfaceHover,
    outline = palette.glassBorder,
    outlineVariant = palette.divider,
    error = palette.error,
  )
}

@Composable
fun SnuggleSharedTheme(
  themeStyle: SnuggleThemeStyle = SnuggleThemeStyle.DEFAULT,
  darkMode: String = "ON",
  isNothingTheme: Boolean = themeStyle == SnuggleThemeStyle.NOTHING,
  isMonochromeTheme: Boolean = false,
  selectedThemeColorArgb: Int = 0xFF8ECAE6.toInt(),
  pureBlack: Boolean = false,
  liquidGlassEnabled: Boolean = true,
  artworkSeedColor: Color? = null,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val isDark = when (darkMode) {
    "OFF" -> false
    "AUTO" -> systemDark
    else -> true
  }
  val effectiveNothing = isNothingTheme || themeStyle == SnuggleThemeStyle.NOTHING
  val effectivePureBlack = (pureBlack || themeStyle == SnuggleThemeStyle.PURE_BLACK) && isDark
  val seedColor = Color(selectedThemeColorArgb)
  val palette = computeSnugglePalette(
    themeStyle = themeStyle,
    pureBlack = effectivePureBlack,
    liquidGlassEnabled = liquidGlassEnabled,
    artworkSeedColor = artworkSeedColor,
    isDark = isDark,
    isNothing = effectiveNothing,
    isMonochrome = isMonochromeTheme,
    selectedSeedColor = seedColor,
  )
  val scheme = buildColorScheme(palette, effectivePureBlack, effectiveNothing)
  val nothingTokens = if (isDark) SharedNothingDarkTokens else SharedNothingLightTokens

  CompositionLocalProvider(
    LocalSnugglePalette provides palette,
    LocalSharedIsNothingTheme provides effectiveNothing,
    LocalSharedNothingTokens provides nothingTokens,
  ) {
    MaterialTheme(
      colorScheme = scheme,
      typography = SnuggleTypography,
      shapes = SnuggleShapes,
      content = content,
    )
  }
}
