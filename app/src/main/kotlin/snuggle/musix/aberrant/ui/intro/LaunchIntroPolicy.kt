package snuggle.musix.aberrant.ui.intro

/** A cold start is consumed once, including when the user has disabled the intro. */
internal class LaunchIntroGate {
  private var consumed = false

  fun consider(isMainActivity: Boolean, launcherEntry: Boolean, restored: Boolean): Boolean {
    if (!isMainActivity || consumed) return false
    consumed = true
    return launcherEntry && !restored
  }
}

internal object LaunchIntroPolicy {
  const val DEFAULT_ENABLED = false
  const val DEFAULT_SOUND = false
  const val PREFERENCE_TIMEOUT_MS = 150L
  const val ANIMATION_MS = 680L
  const val MAX_OVERLAY_MS = 820L
  const val SOUND_MS = 110

  fun animate(enabled: Boolean, animatorsEnabled: Boolean, touchExploration: Boolean): Boolean =
    enabled && animatorsEnabled && !touchExploration

  fun sound(
    enabled: Boolean, normalRinger: Boolean, mediaActive: Boolean,
    mediaVolume: Int, interruptionsAllowed: Boolean,
  ): Boolean =
    enabled && normalRinger && !mediaActive && mediaVolume > 0 && interruptionsAllowed

  /** Scale up, settle, then fade out. Values bounded even with irregular frame times. */
  fun logoScale(fraction: Float): Float {
    val t = fraction.coerceIn(0f, 1f)
    return if (t < .45f) .80f + .25f * (t / .45f)
    else 1.05f - .05f * ((t - .45f) / .55f)
  }

  fun overlayAlpha(fraction: Float): Float =
    (1f - (fraction.coerceIn(0f, 1f) - .68f).coerceAtLeast(0f) / .32f)
      .coerceIn(0f, 1f)
}
