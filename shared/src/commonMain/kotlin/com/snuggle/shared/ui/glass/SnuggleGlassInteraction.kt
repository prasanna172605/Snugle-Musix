package com.snuggle.shared.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastFirstOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.time.TimeSource

/**
 * Tracks touch press, position, and elastic drag deformation for liquid glass surfaces so the
 * whole glass capsule stretches gently toward the gesture vector and springs back on release.
 */
class GlassInteraction(val scope: CoroutineScope) {
    val pressProgressAnimation = Animatable(0f, 0.001f)
    val pressProgress: Float get() = pressProgressAnimation.value

    val stretchXAnimation = Animatable(0f, 0.001f)
    val stretchYAnimation = Animatable(0f, 0.001f)
    val stretchX: Float get() = stretchXAnimation.value
    val stretchY: Float get() = stretchYAnimation.value

    var touchPosition by mutableStateOf(Offset.Zero)
    var surfaceSize by mutableStateOf(IntSize.Zero)

    private val pressSpec = spring<Float>(dampingRatio = 0.65f, stiffness = 480f, visibilityThreshold = 0.001f)
    private val releaseStretchSpec = spring<Float>(dampingRatio = 0.52f, stiffness = 360f, visibilityThreshold = 0.001f)

    fun press(position: Offset) {
        touchPosition = position
        scope.launch {
            pressProgressAnimation.animateTo(1f, pressSpec)
        }
    }

    fun dragDelta(position: Offset, delta: Offset) {
        touchPosition = position
        val nextX = (stretchXAnimation.value + delta.x * 0.14f).coerceIn(-14f, 14f)
        val nextY = (stretchYAnimation.value + delta.y * 0.14f).coerceIn(-10f, 10f)
        scope.launch {
            stretchXAnimation.snapTo(nextX)
            stretchYAnimation.snapTo(nextY)
        }
    }

    fun release() {
        scope.launch {
            launch { pressProgressAnimation.animateTo(0f, pressSpec) }
            launch { stretchXAnimation.animateTo(0f, releaseStretchSpec) }
            launch { stretchYAnimation.animateTo(0f, releaseStretchSpec) }
        }
    }

    suspend fun detectPress(pointerScope: PointerInputScope) {
        pointerScope.inspectDragGestures(
            onDragStart = { down -> press(down.position) },
            onDragEnd = { release() },
            onDragCancel = { release() },
        ) { change, dragAmount ->
            dragDelta(change.position, dragAmount)
        }
    }
}

@Composable
fun rememberGlassInteraction(): GlassInteraction {
    val scope = rememberCoroutineScope()
    return remember(scope) { GlassInteraction(scope) }
}

/**
 * Attaches passive touch observation + elastic spring stretch/compression deformation to a liquid
 * glass container without stealing child clicks or horizontal/vertical scroll gestures.
 */
fun Modifier.snuggleGlassSurfaceDeformation(
    interaction: GlassInteraction,
    enabled: Boolean = true,
    pressedScaleBoost: Float = 0.025f,
): Modifier {
    if (!enabled) return this
    return this
        .onSizeChanged { interaction.surfaceSize = it }
        .pointerInput(interaction) { interaction.detectPress(this) }
        .graphicsLayer {
            val w = size.width.coerceAtLeast(1f)
            val h = size.height.coerceAtLeast(1f)
            val press = interaction.pressProgress
            val dxNorm = (interaction.stretchX / 14f).coerceIn(-1f, 1f)
            val dyNorm = (interaction.stretchY / 10f).coerceIn(-1f, 1f)
            val pullX = abs(dxNorm) * 0.032f
            val pullY = abs(dyNorm) * 0.032f

            scaleX = 1f + press * pressedScaleBoost + pullX - pullY * 0.45f
            scaleY = 1f + press * pressedScaleBoost + pullY - pullX * 0.45f
            translationX = interaction.stretchX * 0.65f
            translationY = interaction.stretchY * 0.45f

            val pivotX =
                if (dxNorm != 0f) {
                    (0.5f - dxNorm * 0.25f).coerceIn(0.2f, 0.8f)
                } else if (interaction.touchPosition != Offset.Zero) {
                    (interaction.touchPosition.x / w).coerceIn(0.2f, 0.8f)
                } else {
                    0.5f
                }
            val pivotY =
                if (dyNorm != 0f) {
                    (0.5f - dyNorm * 0.25f).coerceIn(0.2f, 0.8f)
                } else {
                    0.5f
                }
            transformOrigin = TransformOrigin(pivotX, pivotY)
        }
}

internal suspend fun PointerInputScope.inspectDragGestures(
    onDragStart: (down: PointerInputChange) -> Unit = {},
    onDragEnd: (change: PointerInputChange) -> Unit = {},
    onDragCancel: () -> Unit = {},
    onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit,
) {
    awaitEachGesture {
        val initialDown = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        onDragStart(initialDown)
        onDrag(initialDown, Offset.Zero)
        val upEvent =
            dragObserve(
                pointerId = initialDown.id,
                onDrag = { change -> onDrag(change, change.positionChange()) },
            )
        if (upEvent == null) {
            onDragCancel()
        } else {
            onDragEnd(upEvent)
        }
    }
}

private suspend inline fun AwaitPointerEventScope.dragObserve(
    pointerId: PointerId,
    onDrag: (PointerInputChange) -> Unit,
): PointerInputChange? {
    val isPointerUp = currentEvent.changes.fastFirstOrNull { it.id == pointerId }?.pressed != true
    if (isPointerUp) return null
    var pointer = pointerId
    while (true) {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        val dragEvent = event.changes.fastFirstOrNull { it.id == pointer } ?: return null
        if (dragEvent.changedToUpIgnoreConsumed()) {
            val otherDown = event.changes.fastFirstOrNull { it.pressed }
            if (otherDown == null) {
                return dragEvent
            } else {
                pointer = otherDown.id
            }
        } else {
            onDrag(dragEvent)
        }
    }
}

class SnuggleDampedDragAnimation(
    private val animationScope: CoroutineScope,
    val initialValue: Float,
    val valueRange: ClosedRange<Float>,
    val visibilityThreshold: Float,
    val initialScale: Float,
    val pressedScale: Float,
    val onDragStarted: SnuggleDampedDragAnimation.(position: Offset) -> Unit,
    val onDragStopped: SnuggleDampedDragAnimation.() -> Unit,
    val onDrag: SnuggleDampedDragAnimation.(size: IntSize, dragAmount: Offset) -> Unit,
) {
    private val valueAnimationSpec = spring(1f, 1000f, visibilityThreshold)
    private val velocityAnimationSpec = spring(0.5f, 300f, visibilityThreshold * 10f)
    private val pressProgressAnimationSpec = spring(1f, 1000f, 0.001f)
    private val scaleXAnimationSpec = spring(0.6f, 250f, 0.001f)
    private val scaleYAnimationSpec = spring(0.7f, 250f, 0.001f)

    private val valueAnimation = Animatable(initialValue, visibilityThreshold)
    private val velocityAnimation = Animatable(0f, 5f)
    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val scaleXAnimation = Animatable(initialScale, 0.001f)
    private val scaleYAnimation = Animatable(initialScale, 0.001f)

    private val mutatorMutex = MutatorMutex()
    private val velocityTracker = VelocityTracker()
    private val startMark = TimeSource.Monotonic.markNow()

    val value: Float get() = valueAnimation.value
    val targetValue: Float get() = valueAnimation.targetValue
    val pressProgress: Float get() = pressProgressAnimation.value
    val scaleX: Float get() = scaleXAnimation.value
    val scaleY: Float get() = scaleYAnimation.value
    val velocity: Float get() = velocityAnimation.value

    val modifier: Modifier =
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                onDragStarted(down.position)
                press()
                var pointer = down.id
                var finishedCleanly = true
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.fastFirstOrNull { it.id == pointer }
                    if (change == null) {
                        finishedCleanly = false
                        break
                    }
                    if (change.isConsumed) {
                        finishedCleanly = false
                        break
                    }
                    if (change.changedToUpIgnoreConsumed()) {
                        val otherDown = event.changes.fastFirstOrNull { it.pressed }
                        if (otherDown == null) {
                            break
                        } else {
                            pointer = otherDown.id
                        }
                    } else {
                        val delta = change.positionChange()
                        onDrag(size, delta)
                    }
                }
                onDragStopped()
                release()
                if (!finishedCleanly) {
                    // release already reset animations safely
                }
            }
        }

    fun press() {
        velocityTracker.resetTracking()
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(pressedScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(pressedScale, scaleYAnimationSpec) }
        }
    }

    fun release() {
        animationScope.launch {
            withFrameNanos {}
            if (value != targetValue) {
                val threshold = (valueRange.endInclusive - valueRange.start) * 0.025f
                snapshotFlow { valueAnimation.value }
                    .filter { abs(it - valueAnimation.targetValue) < threshold }
                    .first()
            }
            launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(initialScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(initialScale, scaleYAnimationSpec) }
        }
    }

    fun updateValue(value: Float) {
        val target = value.coerceIn(valueRange.start, valueRange.endInclusive)
        animationScope.launch {
            valueAnimation.animateTo(target, valueAnimationSpec) { updateVelocity() }
        }
    }

    fun animateToValue(value: Float) {
        animationScope.launch {
            mutatorMutex.mutate {
                press()
                val target = value.coerceIn(valueRange.start, valueRange.endInclusive)
                launch { valueAnimation.animateTo(target, valueAnimationSpec) }
                if (velocity != 0f) {
                    launch { velocityAnimation.animateTo(0f, velocityAnimationSpec) }
                }
                release()
            }
        }
    }

    private fun updateVelocity() {
        velocityTracker.addPosition(startMark.elapsedNow().inWholeMilliseconds, Offset(value, 0f))
        val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.01f)
        val targetVelocity = (velocityTracker.calculateVelocity().x / span).fastCoerceIn(-5f, 5f)
        animationScope.launch { velocityAnimation.animateTo(targetVelocity, velocityAnimationSpec) }
    }
}
