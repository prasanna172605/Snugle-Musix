/** vivimusic Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package snuggle.musix.aberrant.ui.component

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastFirstOrNull
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import snuggle.musix.aberrant.ui.component.backdrop.Backdrop
import snuggle.musix.aberrant.ui.component.backdrop.backdrops.rememberCanvasBackdrop
import snuggle.musix.aberrant.ui.component.backdrop.drawBackdrop
import snuggle.musix.aberrant.ui.component.backdrop.effects.blur
import snuggle.musix.aberrant.ui.component.backdrop.effects.colorControls
import snuggle.musix.aberrant.ui.component.backdrop.effects.lens
import snuggle.musix.aberrant.ui.component.backdrop.effects.vibrancy
import snuggle.musix.aberrant.ui.component.backdrop.highlight.Highlight
import snuggle.musix.aberrant.ui.component.backdrop.shadow.InnerShadow
import snuggle.musix.aberrant.ui.component.backdrop.shadow.Shadow

/**
 * User-configurable parameters of the liquid glass effect, sourced from DataStore preferences in
 * [snuggle.musix.aberrant.MainActivity] and distributed through [LocalGlassEffectConfig].
 */
@Stable
data class GlassEffectConfig(
  val globalEnabled: Boolean = false,
  val vibrancy: Float = 1f,
  /** Blur in dp applied to glass pills. Defaults follow Kyant's Apple-matched recipe. */
  val blurRadius: Float = 8f,
  /** 0..1, mapped to 0..[LENS_MAX_DP] dp of lens refraction height. 0.5 = Apple's 24dp. */
  val lensHeight: Float = 0.5f,
  /** 0..1, mapped to 0..[LENS_MAX_DP] dp of lens refraction amount. 0.5 = Apple's 24dp. */
  val lensAmount: Float = 0.5f,
  val chromaticAberration: Boolean = true,
  val depthEffect: Boolean = true,
  /** [Color.Unspecified] means adaptive: light glass on light theme, dark on dark. */
  val surfaceTintColor: Color = Color.Unspecified,
  val surfaceOpacity: Float = 0.4f,
  val textColor: Color = Color.Unspecified,
  val playerEnabled: Boolean = true,
  val miniPlayerEnabled: Boolean = true,
  val navBarEnabled: Boolean = true,
) {
  fun isEnabledFor(component: GlassComponent): Boolean =
    globalEnabled &&
      when (component) {
        GlassComponent.PLAYER -> playerEnabled
        GlassComponent.MINI_PLAYER -> miniPlayerEnabled
        GlassComponent.NAV_BAR -> navBarEnabled
      }
}

enum class GlassComponent {
  PLAYER,
  MINI_PLAYER,
  NAV_BAR,
}

internal const val LENS_MAX_DP = 48f
internal const val PLAYER_BLUR_MULTIPLIER = 4f
internal const val MIN_GLASS_RESOLUTION_SCALE = 0.33f
internal const val MAX_GLASS_RESOLUTION_SCALE = 0.5f
internal const val FULL_QUALITY_BLUR_DP = 8f

fun glassResolutionScale(blurRadiusDp: Float): Float {
  val t = (blurRadiusDp / FULL_QUALITY_BLUR_DP).coerceIn(0f, 1f)
  return MAX_GLASS_RESOLUTION_SCALE - t * (MAX_GLASS_RESOLUTION_SCALE - MIN_GLASS_RESOLUTION_SCALE)
}

fun isGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

fun glassSaturation(vibrancy: Float): Float = 1f + 0.5f * vibrancy.coerceIn(0f, 2f)

val LocalGlassEffectConfig = staticCompositionLocalOf { GlassEffectConfig() }

val LocalAppBackdrop = staticCompositionLocalOf<Backdrop> { error("No AppBackdrop provided") }
val LocalMenuBackdrop = staticCompositionLocalOf<Backdrop> { error("No MenuBackdrop provided") }

/**
 * Observe-only press/drag interaction state for liquid glass surfaces, matching SimpMusic's
 * `GlassInteraction` so surfaces scale slightly and show a radial pointer glow without
 * consuming child clicks.
 */
class GlassInteraction(private val animationScope: CoroutineScope) {
  private val pressSpec =
    spring(dampingRatio = 0.5f, stiffness = 300f, visibilityThreshold = 0.001f)
  private val pressAnimation = Animatable(0f, 0.001f)

  val pressProgress: Float get() = pressAnimation.value
  var touchPosition by mutableStateOf(Offset.Zero)
    private set

  suspend fun detectPress(pointer: PointerInputScope) =
    with(pointer) {
      inspectDragGestures(
        onDragStart = { down ->
          touchPosition = down.position
          animationScope.launch { pressAnimation.animateTo(1f, pressSpec) }
        },
        onDragEnd = { animationScope.launch { pressAnimation.animateTo(0f, pressSpec) } },
        onDragCancel = { animationScope.launch { pressAnimation.animateTo(0f, pressSpec) } },
      ) { change, _ ->
        touchPosition = change.position
      }
    }
}

@Composable
fun rememberGlassInteraction(): GlassInteraction {
  val scope = rememberCoroutineScope()
  return remember(scope) { GlassInteraction(scope) }
}

/**
 * Renders this composable as a SimpMusic-style liquid glass surface sampling [LocalAppBackdrop].
 *
 * Uses Kyant's `vibrancy()`, `colorControls(brightness = 0.05f, contrast = 1f, saturation = ...)`,
 * `blur()`, `lens()` refraction + chromatic aberration, directional `Highlight.Default`, optional
 * `InnerShadow` / `Shadow`, and an adaptive veil scrim with observe-only press glow.
 *
 * When [isSelectedIndicator] is true (used for the moving selected-tab indicator inside Snuggle's
 * navbar), applies a stronger frosted blur and crisp specular rim/shadow so the sliding pill
 * itself renders real backdrop glass over the capsule.
 */
@Composable
fun Modifier.liquidGlass(
  config: GlassEffectConfig,
  shape: CornerBasedShape = RoundedCornerShape(0.dp),
  applyEdgeEffects: Boolean = true,
  blurRadiusDp: Float = config.blurRadius,
  interactive: Boolean = false,
  isSelectedIndicator: Boolean = false,
  backdrop: Backdrop = LocalAppBackdrop.current,
  dragStretch: Float = 1f,
  dragRippleFraction: Float? = null,
  disableChromaticAberration: Boolean = false,
  customTintColor: Color = Color.Unspecified,
): Modifier {
  if (!isGlassSupported()) {
    return this.clip(shape)
      .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.8f))
  }
  val density = LocalDensity.current
  val effectiveBlurDp = if (isSelectedIndicator) (blurRadiusDp + 12f) else blurRadiusDp
  val resolutionScale = glassResolutionScale(effectiveBlurDp)
  val blurPx = with(density) { effectiveBlurDp.dp.toPx() } * resolutionScale
  val saturation = glassSaturation(config.vibrancy)
  val lensHeightPx =
    with(density) {
      val baseDp = if (isSelectedIndicator) 10f else (config.lensHeight * LENS_MAX_DP)
      baseDp.dp.toPx()
    } * resolutionScale
  val lensAmountPx =
    with(density) {
      val baseDp = if (isSelectedIndicator) 14f else (config.lensAmount * LENS_MAX_DP)
      baseDp.dp.toPx()
    } * resolutionScale

  val isLightTheme = MaterialTheme.colorScheme.surface.luminance() > 0.5f
  val surfaceTintColor =
    when {
      customTintColor.isSpecified -> customTintColor
      config.surfaceTintColor.isSpecified -> config.surfaceTintColor
      isSelectedIndicator -> if (isLightTheme) Color.Black else Color.Black
      isLightTheme -> Color(0xFFFAFAFA)
      else -> Color(0xFF121212)
    }
  val effectiveOpacity =
    when {
      customTintColor.isSpecified -> customTintColor.alpha
      isSelectedIndicator -> if (isLightTheme) 0.09f else 0.34f
      else -> config.surfaceOpacity
    }

  val interaction = if (interactive) rememberGlassInteraction() else null

  return this
    .drawBackdrop(
      backdrop = backdrop,
      shape = { shape },
      effects = {
        val press = interaction?.pressProgress ?: 0f
        vibrancy()
        colorControls(
          brightness = 0.05f,
          contrast = 1f,
          saturation = saturation,
        )
        if (blurPx > 0f || press > 0f) {
          blur(blurPx + 2f.dp.toPx() * press * resolutionScale)
        }
        if (
          applyEdgeEffects &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            (lensHeightPx > 0f || lensAmountPx > 0f)
        ) {
          lens(
            refractionHeight = lensHeightPx + 2f.dp.toPx() * press * resolutionScale,
            refractionAmount = lensAmountPx,
            depthEffect = if (isSelectedIndicator) false else config.depthEffect,
            chromaticAberration =
              if (disableChromaticAberration) false
              else if (isSelectedIndicator) true
              else config.chromaticAberration,
          )
        }
      },
      highlight =
        if (applyEdgeEffects) {
          {
            when {
              isSelectedIndicator -> Highlight.Default.copy(alpha = 0.6f)
              disableChromaticAberration -> Highlight.Default.copy(alpha = 0.24f)
              else -> Highlight.Default
            }
          }
        } else null,
      innerShadow =
        if (isSelectedIndicator && interaction != null) {
          {
            val p = interaction.pressProgress
            InnerShadow(radius = 8.dp * p, alpha = p)
          }
        } else null,
      shadow =
        if (applyEdgeEffects) {
          {
            if (isSelectedIndicator) Shadow(radius = 4.dp, alpha = 0.4f)
            else Shadow.Default
          }
        } else null,
      onDrawSurface = {
        if (effectiveOpacity > 0f) {
          drawRect(color = surfaceTintColor.copy(alpha = effectiveOpacity), size = size)
        }
        val press = interaction?.pressProgress ?: 0f
        if (press > 0f) {
          drawRect(
            brush =
              Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.18f * press), Color.Transparent),
                center =
                  interaction?.touchPosition ?: Offset(size.width / 2f, size.height / 2f),
                radius = size.minDimension * 1.2f,
              ),
            blendMode = BlendMode.Plus,
          )
        }
        if (dragRippleFraction != null) {
          val cx = (dragRippleFraction.coerceIn(0f, 1f)) * size.width
          drawRect(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    Color.White.copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.08f),
                    Color.Transparent,
                  ),
                center = Offset(cx, size.height * 0.5f),
                radius = size.maxDimension * 0.72f,
              ),
            blendMode = BlendMode.Plus,
          )
        }
      },
      layerBlock =
        if (interaction != null || dragStretch != 1f) {
          {
            val baseScale = lerp(1f, 1.05f, interaction?.pressProgress ?: 0f)
            val safeStretch = dragStretch.coerceIn(0.9f, 1.25f)
            val yCompress = if (safeStretch > 1f) 1f / kotlin.math.sqrt(safeStretch) else 1f
            scaleX = baseScale * safeStretch
            scaleY = baseScale * yCompress
          }
        } else null,
      backdropScale = resolutionScale,
    )
    .then(
      if (interaction != null) {
        Modifier.pointerInput(interaction) { interaction.detectPress(this) }
      } else {
        Modifier
      },
    )
}

/**
 * Shared convenience modifier for secondary UI surfaces (search bars, chips, album action pills,
 * playback controls, lyrics controls, and sheets). Applies real backdrop glass when global
 * Liquid Glass is enabled and supported, and falls back to [fallbackColor] otherwise.
 */
@Composable
fun Modifier.snuggleGlassSurface(
  shape: CornerBasedShape = RoundedCornerShape(24.dp),
  fallbackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.8f),
  applyEdgeEffects: Boolean = true,
  interactive: Boolean = false,
  backdrop: Backdrop = LocalAppBackdrop.current,
  disableChromaticAberration: Boolean = false,
  customTintColor: Color = Color.Unspecified,
  blurRadiusDp: Float? = null,
): Modifier {
  val config = LocalGlassEffectConfig.current
  return if (config.globalEnabled) {
    this.liquidGlass(
      config = config,
      shape = shape,
      applyEdgeEffects = applyEdgeEffects,
      blurRadiusDp = blurRadiusDp ?: config.blurRadius,
      interactive = interactive,
      backdrop = backdrop,
      disableChromaticAberration = disableChromaticAberration,
      customTintColor = customTintColor,
    )
  } else {
    this.clip(shape).background(fallbackColor)
  }
}

/**
 * Cycle-safe Liquid Glass surface for composables inside `NavHost` (which is itself wrapped in
 * `layerBackdrop(appBackdrop)`) or inside separate `ModalBottomSheet` / `Dialog` windows.
 */
@Composable
fun Modifier.snuggleLocalGlassSurface(
  shape: CornerBasedShape = RoundedCornerShape(24.dp),
  fallbackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.8f),
  applyEdgeEffects: Boolean = true,
  interactive: Boolean = false,
): Modifier {
  val localBackdrop = rememberCanvasBackdrop { drawRect(fallbackColor) }
  return snuggleGlassSurface(
    shape = shape,
    fallbackColor = fallbackColor,
    applyEdgeEffects = applyEdgeEffects,
    interactive = interactive,
    backdrop = localBackdrop,
  )
}

internal suspend fun PointerInputScope.inspectDragGestures(
  onDragStart: (down: PointerInputChange) -> Unit = {},
  onDragEnd: (change: PointerInputChange) -> Unit = {},
  onDragCancel: () -> Unit = {},
  onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit,
) {
  awaitEachGesture {
    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
    val down = awaitFirstDown(requireUnconsumed = false)
    onDragStart(down)
    onDrag(down, Offset.Zero)
    val upEvent =
      drag(pointerId = down.id, onDrag = { onDrag(it, it.positionChange()) })
    if (upEvent == null) onDragCancel() else onDragEnd(upEvent)
  }
}

private suspend inline fun AwaitPointerEventScope.drag(
  pointerId: PointerId,
  onDrag: (PointerInputChange) -> Unit,
): PointerInputChange? {
  val isPointerUp = currentEvent.changes.fastFirstOrNull { it.id == pointerId }?.pressed != true
  if (isPointerUp) return null
  var pointer = pointerId
  while (true) {
    val change = awaitDragOrUp(pointer) ?: return null
    if (change.isConsumed) return null
    if (change.changedToUpIgnoreConsumed()) return change
    onDrag(change)
    pointer = change.id
  }
}

private suspend inline fun AwaitPointerEventScope.awaitDragOrUp(
  pointerId: PointerId,
): PointerInputChange? {
  var pointer = pointerId
  while (true) {
    val event = awaitPointerEvent()
    val dragEvent = event.changes.fastFirstOrNull { it.id == pointer } ?: return null
    if (dragEvent.changedToUpIgnoreConsumed()) {
      val otherDown = event.changes.fastFirstOrNull { it.pressed }
      if (otherDown == null) return dragEvent else pointer = otherDown.id
    } else if (dragEvent.previousPosition != dragEvent.position) {
      return dragEvent
    }
  }
}
