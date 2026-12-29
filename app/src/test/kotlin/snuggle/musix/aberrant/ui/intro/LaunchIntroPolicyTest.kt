package snuggle.musix.aberrant.ui.intro

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LaunchIntroPolicyTest {
  @Test fun firstLauncherMainActivityOnly() {
    val gate = LaunchIntroGate()
    assertFalse(gate.consider(false, true, false))
    assertTrue(gate.consider(true, true, false))
    assertFalse(gate.consider(true, true, false))
    assertFalse(gate.consider(true, true, true))
  }

  @Test fun recreationAndDeepLinksNeverIntroduce() {
    assertFalse(LaunchIntroGate().consider(true, true, true))
    val gate = LaunchIntroGate()
    assertFalse(gate.consider(true, false, false))
    assertFalse(gate.consider(true, true, false))
  }

  @Test fun defaultsAndAccessibility() {
    assertFalse(LaunchIntroPolicy.DEFAULT_ENABLED)
    assertFalse(LaunchIntroPolicy.DEFAULT_SOUND)
    assertTrue(LaunchIntroPolicy.animate(true, true, false))
    assertFalse(LaunchIntroPolicy.animate(true, false, false))
    assertFalse(LaunchIntroPolicy.animate(true, true, true))
    assertFalse(LaunchIntroPolicy.animate(false, true, false))
  }

  @Test fun soundRespectsOptInAndSystemConditions() {
    assertTrue(LaunchIntroPolicy.sound(true, true, false, 2, true))
    assertFalse(LaunchIntroPolicy.sound(false, true, false, 2, true))
    assertFalse(LaunchIntroPolicy.sound(true, false, false, 2, true))
    assertFalse(LaunchIntroPolicy.sound(true, true, true, 2, true))
    assertFalse(LaunchIntroPolicy.sound(true, true, false, 0, true))
    assertFalse(LaunchIntroPolicy.sound(true, true, false, 2, false))
  }

  @Test fun animationIsBounded() {
    for (i in -5..105) {
      val f = i / 100f
      assertTrue(LaunchIntroPolicy.logoScale(f) in .80f..1.05f)
      assertTrue(LaunchIntroPolicy.overlayAlpha(f) in 0f..1f)
    }
    assertTrue(LaunchIntroPolicy.overlayAlpha(1f) < .0001f)
    assertTrue(LaunchIntroPolicy.ANIMATION_MS < LaunchIntroPolicy.MAX_OVERLAY_MS)
    assertTrue(LaunchIntroPolicy.MAX_OVERLAY_MS < 1000L)
  }
}
