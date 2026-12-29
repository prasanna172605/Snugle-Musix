package snuggle.musix.aberrant.ui.theme

import kotlin.math.pow
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CyberpunkPaletteTest {
  @Test fun neonIsOptInAndNeverOverridesLightOrOtherModes() {
    assertTrue(CyberpunkPalette.active(true, true, false, false, false))
    assertFalse(CyberpunkPalette.active(false, true, false, false, false))
    assertFalse(CyberpunkPalette.active(true, false, false, false, false))
    assertFalse(CyberpunkPalette.active(true, true, true, false, false))
    assertFalse(CyberpunkPalette.active(true, true, false, true, false))
    assertFalse(CyberpunkPalette.active(true, true, false, false, true))
  }

  @Test fun neonAndMutedForegoundsMeetNormalTextContrast() = with(CyberpunkPalette) {
    val pairs = listOf(text to background, text to surface, muted to variant,
      primary to surface, secondary to surface, tertiary to surface,
      onPrimary to primary, onSecondary to secondary, onTertiary to tertiary,
      onError to error)
    pairs.forEach { (fg, bg) ->
      val x = luminance(fg)
      val y = luminance(bg)
      assertTrue((maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05) >= 4.5)
    }
  }

  private fun luminance(color: Long): Double {
    fun channel(shift: Int): Double {
      val srgb = ((color shr shift) and 255).toDouble() / 255.0
      return if (srgb <= 0.04045) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
  }
}
