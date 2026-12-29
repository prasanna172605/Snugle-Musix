package snuggle.musix.aberrant.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey

internal val CyberpunkThemeKey = booleanPreferencesKey("snuggle_cyberpunk_theme")

internal fun cyberpunkColorScheme() = with(CyberpunkPalette) {
  darkColorScheme(
    primary = Color(primary),
    onPrimary = Color(onPrimary),
    primaryContainer = Color(0xFF123A48),
    onPrimaryContainer = Color(primary),
    inversePrimary = Color(0xFF006A69),
    secondary = Color(secondary),
    onSecondary = Color(onSecondary),
    secondaryContainer = Color(0xFF422447),
    onSecondaryContainer = Color(0xFFFFBAE1),
    tertiary = Color(tertiary),
    onTertiary = Color(onTertiary),
    tertiaryContainer = Color(0xFF483714),
    onTertiaryContainer = Color(tertiary),
    background = Color(background),
    onBackground = Color(text),
    surface = Color(surface),
    onSurface = Color(text),
    surfaceVariant = Color(variant),
    onSurfaceVariant = Color(muted),
    surfaceTint = Color(primary),
    inverseSurface = Color(text),
    inverseOnSurface = Color(background),
    error = Color(error),
    onError = Color(onError),
    errorContainer = Color(0xFF4E2639),
    onErrorContainer = Color(error),
    outline = Color(outline),
    outlineVariant = Color(outlineVariant),
    surfaceBright = Color(variant),
    surfaceDim = Color(background),
    surfaceContainerLowest = Color(background),
    surfaceContainerLow = Color(surface),
    surfaceContainer = Color(raised),
    surfaceContainerHigh = Color(0xFF202D47),
    surfaceContainerHighest = Color(variant),
  )
}

internal val CyberpunkShapes = Shapes(
  extraSmall = CutCornerShape(4.dp),
  small = CutCornerShape(6.dp),
  medium = CutCornerShape(8.dp),
  large = CutCornerShape(12.dp),
  extraLarge = CutCornerShape(16.dp),
)

/** HUD-style headings, with the user's original body font kept for readability. */
internal fun cyberpunkTypography(base: Typography) = base.copy(
  displayLarge = base.displayLarge.copy(fontFamily = FontFamily.Monospace),
  displayMedium = base.displayMedium.copy(fontFamily = FontFamily.Monospace),
  displaySmall = base.displaySmall.copy(fontFamily = FontFamily.Monospace),
  headlineLarge = base.headlineLarge.copy(fontFamily = FontFamily.Monospace),
  headlineMedium = base.headlineMedium.copy(fontFamily = FontFamily.Monospace),
  headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.Monospace),
  titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Monospace),
  titleMedium = base.titleMedium.copy(fontFamily = FontFamily.Monospace),
)
