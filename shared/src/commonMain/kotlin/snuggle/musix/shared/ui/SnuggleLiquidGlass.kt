package snuggle.musix.shared.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.util.fastFirstOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Stable
class SnuggleBackdropState(
  val layer: GraphicsLayer,
) {
  var rootOrigin by mutableStateOf(Offset.Zero)
  var contentVersion by mutableStateOf(0)
}

@Composable
fun rememberSnuggleBackdrop(): SnuggleBackdropState {
  val layer = rememberGraphicsLayer()
  return remember(layer) { SnuggleBackdropState(layer) }
}

/**
 * Observe-only press/drag interaction state for Liquid Glass surfaces.
 * Matches SimpMusic Desktop's `GlassInteraction` and Android Snuggle's `GlassEffect.kt`:
 *   - spring(dampingRatio = 0.5f, stiffness = 300f, visibilityThreshold = 0.001f)
 *   - scales gently on press, deepens refraction/blur, emits pointer-position radial glow
 *   - NEVER consumes pointer events so wrapped buttons, sliders & scrolls stay responsive.
 */
@Stable
class SnuggleGlassInteraction(
  private val scope: CoroutineScope,
) {
  private val pressSpec = spring(dampingRatio = 0.5f, stiffness = 300f, visibilityThreshold = 0.001f)
  private val pressAnimation = Animatable(0f, 0.001f)

  val pressProgress: Float get() = pressAnimation.value

  var touchPosition by mutableStateOf(Offset.Zero)
    private set

  suspend fun detectPress(pointer: PointerInputScope) = with(pointer) {
    awaitEachGesture {
      val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
      touchPosition = down.position
      scope.launch { pressAnimation.animateTo(1f, pressSpec) }

      val up = trackPointerUntilUp(down.id)
      if (up != null) {
        touchPosition = up.position
      }
      scope.launch { pressAnimation.animateTo(0f, pressSpec) }
    }
  }

  private suspend fun androidx.compose.ui.input.pointer.AwaitPointerEventScope.trackPointerUntilUp(
    pointerId: PointerId,
  ): PointerInputChange? {
    var activeId = pointerId
    while (true) {
      val event = awaitPointerEvent(PointerEventPass.Initial)
      val change = event.changes.fastFirstOrNull { it.id == activeId } ?: return null
      if (change.changedToUpIgnoreConsumed()) {
        val other = event.changes.fastFirstOrNull { it.pressed }
        if (other == null) return change
        activeId = other.id
      } else {
        if (change.positionChange() != Offset.Zero) {
          touchPosition = change.position
        }
      }
    }
  }
}

@Composable
fun rememberSnuggleGlassInteraction(): SnuggleGlassInteraction {
  val scope = rememberCoroutineScope()
  return remember(scope) { SnuggleGlassInteraction(scope) }
}

fun Modifier.snuggleBackdropSource(backdrop: SnuggleBackdropState): Modifier =
  this
    .onGloballyPositioned { coords ->
      val p = coords.positionInRoot()
      if (p != backdrop.rootOrigin) {
        backdrop.rootOrigin = p
      }
    }
    .drawWithContent {
      backdrop.layer.record {
        this@drawWithContent.drawContent()
      }
      drawContent()
    }

@Composable
expect fun Modifier.snuggleLiquidGlass(
  backdrop: SnuggleBackdropState,
  shape: RoundedCornerShape,
  enabled: Boolean = true,
  blurRadiusDp: Float = 16f,
  tintColor: Color = Color(0x4412141C),
  refractionHeightDp: Float = 18f,
  refractionAmountDp: Float = 28f,
  chromaticAberration: Float = 0.09f,
  interactive: Boolean = true,
  pressedScale: Float = 1.04f,
): Modifier
