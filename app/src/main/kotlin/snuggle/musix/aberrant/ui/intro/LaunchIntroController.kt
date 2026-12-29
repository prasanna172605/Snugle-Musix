package snuggle.musix.aberrant.ui.intro

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.datastore.preferences.core.booleanPreferencesKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import snuggle.musix.aberrant.MainActivity
import snuggle.musix.aberrant.R
import snuggle.musix.aberrant.constants.DarkModeKey
import snuggle.musix.aberrant.utils.dataStore

// Deliberately separate keys: no existing theme, player or icon preference is overwritten.
internal val LaunchIntroEnabledKey = booleanPreferencesKey("snuggle_launch_intro_enabled")
internal val LaunchIntroSoundKey = booleanPreferencesKey("snuggle_launch_intro_sound")

/**
 * Registered once by Application, outside Compose. The native overlay neither navigates nor
 * blocks initial data loading. Only a normal launcher cold start is considered; rotation,
 * notification/deep-link launches, and resumed playback activities cannot replay it.
 */
internal class LaunchIntroController(private val scope: CoroutineScope) :
  Application.ActivityLifecycleCallbacks {
  private val gate = LaunchIntroGate()
  private var candidate: Activity? = null
  private var job: Job? = null
  private var session: IntroSession? = null

  override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
    val isLauncher = activity.intent?.let {
      it.action == Intent.ACTION_MAIN && it.hasCategory(Intent.CATEGORY_LAUNCHER)
    } == true
    if (gate.consider(activity is MainActivity, isLauncher, savedInstanceState != null)) {
      candidate = activity
    }
  }

  override fun onActivityResumed(activity: Activity) {
    if (activity !== candidate || job != null) return
    job = scope.launch(Dispatchers.Main.immediate) {
      try {
        val settings = withTimeoutOrNull(LaunchIntroPolicy.PREFERENCE_TIMEOUT_MS) {
          activity.applicationContext.dataStore.data.first()
        } ?: return@launch
        if (candidate !== activity || activity.isFinishing || activity.isDestroyed) return@launch
        val accessibility = activity.getSystemService(AccessibilityManager::class.java)
        if (!LaunchIntroPolicy.animate(
            enabled = settings[LaunchIntroEnabledKey] ?: LaunchIntroPolicy.DEFAULT_ENABLED,
            animatorsEnabled = ValueAnimator.areAnimatorsEnabled(),
            touchExploration = accessibility?.isTouchExplorationEnabled == true,
          )) return@launch
        val dark = when (settings[DarkModeKey]) {
          "OFF" -> false
          "ON" -> true
          else -> activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        }
        val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return@launch
        session = IntroSession(
          activity, root, dark, settings[LaunchIntroSoundKey] ?: LaunchIntroPolicy.DEFAULT_SOUND,
        )
        session?.start()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // Optional cosmetics must never prevent the app opening.
        session?.dismiss()
      }
    }
  }

  private fun finish(activity: Activity) {
    if (activity !== candidate) return
    candidate = null
    job?.cancel()
    job = null
    session?.dismiss()
    session = null
  }

  override fun onActivityPaused(activity: Activity) = finish(activity)
  override fun onActivityDestroyed(activity: Activity) = finish(activity)
  override fun onActivityStopped(activity: Activity) = finish(activity)
  override fun onActivityStarted(activity: Activity) = Unit
  override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

  private class IntroSession(
    private val activity: Activity,
    private val root: ViewGroup,
    dark: Boolean,
    private val soundEnabled: Boolean,
  ) {
    private val overlay = FrameLayout(activity).apply {
      background = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        if (dark) intArrayOf(Color.rgb(9, 17, 30), Color.rgb(13, 43, 64))
        else intArrayOf(Color.rgb(245, 249, 252), Color.rgb(214, 235, 248)),
      )
      importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
      isClickable = true
    }
    private val logo = ImageView(activity).apply {
      setImageResource(R.drawable.ic_snuggle_logo_round)
      scaleType = ImageView.ScaleType.FIT_CENTER
      val dp = (124 * resources.displayMetrics.density + .5f).toInt()
      layoutParams = FrameLayout.LayoutParams(dp, dp, Gravity.CENTER)
      scaleX = LaunchIntroPolicy.logoScale(0f)
      scaleY = scaleX
    }
    private var animator: ValueAnimator? = null
    private var tone: ToneGenerator? = null
    private var finished = false
    private val timeout = Runnable { dismiss() }
    private val stopSound = Runnable { releaseTone() }

    fun start() {
      if (finished) return
      overlay.addView(logo)
      overlay.setOnClickListener { dismiss() }
      root.addView(overlay, ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
      ))
      // Hard upper bound even if the system animation duration scale is above 1x.
      overlay.postDelayed(timeout, LaunchIntroPolicy.MAX_OVERLAY_MS)
      animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = LaunchIntroPolicy.ANIMATION_MS
        interpolator = AccelerateDecelerateInterpolator()
        addUpdateListener {
          val f = it.animatedValue as Float
          logo.scaleX = LaunchIntroPolicy.logoScale(f)
          logo.scaleY = logo.scaleX
          overlay.alpha = LaunchIntroPolicy.overlayAlpha(f)
        }
        addListener(object : AnimatorListenerAdapter() {
          override fun onAnimationEnd(animation: Animator) { dismiss() }
          override fun onAnimationCancel(animation: Animator) { dismiss() }
        })
        start()
      }
      playOptInSound()
    }

    private fun playOptInSound() {
      if (!soundEnabled) return
      try {
        val audio = activity.getSystemService(AudioManager::class.java) ?: return
        val notifications = activity.getSystemService(NotificationManager::class.java)
        if (!LaunchIntroPolicy.sound(
            soundEnabled, audio.ringerMode == AudioManager.RINGER_MODE_NORMAL,
            audio.isMusicActive, audio.getStreamVolume(AudioManager.STREAM_MUSIC),
            notifications?.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL,
          )) return
        // One built-in non-musical UI beep; no media, no external audio or audio focus.
        tone = ToneGenerator(AudioManager.STREAM_MUSIC, 14)
        tone?.startTone(ToneGenerator.TONE_PROP_BEEP, LaunchIntroPolicy.SOUND_MS)
        overlay.postDelayed(stopSound, LaunchIntroPolicy.SOUND_MS + 50L)
      } catch (_: Exception) {
        releaseTone()
      }
    }

    private fun releaseTone() {
      try { tone?.release() } catch (_: Exception) {}
      tone = null
    }

    fun dismiss() {
      if (finished) return
      finished = true
      overlay.removeCallbacks(timeout)
      overlay.removeCallbacks(stopSound)
      animator?.removeAllListeners()
      animator?.cancel()
      animator = null
      releaseTone()
      (overlay.parent as? ViewGroup)?.removeView(overlay)
    }
  }
}
