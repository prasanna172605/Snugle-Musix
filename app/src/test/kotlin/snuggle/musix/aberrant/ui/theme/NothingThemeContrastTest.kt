package snuggle.musix.aberrant.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import snuggle.musix.shared.ui.components.SharedNothingDarkTokens
import snuggle.musix.shared.ui.components.SharedNothingLightTokens

class NothingThemeContrastTest {
  private fun contrast(foreground: Color, background: Color): Float {
    val a = foreground.luminance() + 0.05f
    val b = background.luminance() + 0.05f
    return maxOf(a, b) / minOf(a, b)
  }

  @Test
  fun lightAndroidThemeProvidesMatchingReadableSharedTokens() {
    val shared = sharedNothingTokensFor(darkTheme = false)
    assertEquals(SharedNothingLightTokens, shared)
    assertFalse(shared.isDark)
    assertEquals(NothingLightTokens.textPrimary, shared.textPrimary)
    assertEquals(NothingLightTokens.textSecondary, shared.textSecondary)
    assertEquals(NothingLightTokens.textMuted, shared.textMuted)
    for (surface in listOf(shared.canvas, shared.surface1, shared.surface2)) {
      assertTrue(contrast(shared.textPrimary, surface) >= 4.5f)
      assertTrue(contrast(shared.textSecondary, surface) >= 4.5f)
      assertTrue(contrast(shared.textMuted, surface) >= 4.5f)
    }
  }

  @Test
  fun darkAndroidThemeKeepsExistingWhiteTextAndDarkPalette() {
    val shared = sharedNothingTokensFor(darkTheme = true)
    assertEquals(SharedNothingDarkTokens, shared)
    assertTrue(shared.isDark)
    assertEquals(NothingDarkTokens.textPrimary, shared.textPrimary)
    assertEquals(Color.White, shared.textPrimary)
    assertTrue(contrast(shared.textPrimary, shared.canvas) >= 4.5f)
  }
}
