package snuggle.musix.shared.ui

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.PI

// Adapted from Kyant0/backdrop (Apache-2.0) for Android 13+ AGSL RuntimeShader
private const val ANDROID_GLASS_REFRACTION_AGSL = """
uniform shader content;
uniform float2 size;
uniform float4 cornerRadii;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float dispersion;

float radiusAt(float2 coord, float4 radii) {
    if (coord.x >= 0.0) {
        if (coord.y <= 0.0) return radii.y;
        else return radii.z;
    } else {
        if (coord.y <= 0.0) return radii.x;
        else return radii.w;
    }
}

float sdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    float outside = length(max(cornerCoord, 0.0)) - radius;
    float inside = min(max(cornerCoord.x, cornerCoord.y), 0.0);
    return outside + inside;
}

float2 gradSdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    if (cornerCoord.x >= 0.0 || cornerCoord.y >= 0.0) {
        float2 m = max(cornerCoord, 0.0);
        float len = max(length(m), 0.0001);
        return sign(coord) * (m / len);
    } else {
        float gradX = step(cornerCoord.y, cornerCoord.x);
        return sign(coord) * float2(gradX, 1.0 - gradX);
    }
}

float circleMap(float x) {
    float clamped = clamp(x, 0.0, 1.0);
    return 1.0 - sqrt(max(0.0, 1.0 - clamped * clamped));
}

half4 main(float2 coord) {
    float2 halfSize = max(size * 0.5, float2(1.0));
    float2 centeredCoord = coord - halfSize;
    float radius = min(radiusAt(centeredCoord, cornerRadii), min(halfSize.x, halfSize.y));
    float sd = sdRoundedRect(centeredCoord, halfSize, radius);
    if (-sd >= refractionHeight || refractionHeight <= 0.001) {
        return content.eval(coord);
    }
    sd = min(sd, 0.0);
    float d = circleMap(1.0 - (-sd) / max(refractionHeight, 0.001));
    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 normal = normalize(gradSdRoundedRect(centeredCoord, halfSize, gradRadius) + float2(0.0001));
    float2 refracted = coord - d * refractionAmount * normal;

    if (dispersion <= 0.001) {
        return content.eval(clamp(refracted, float2(0.0), size - float2(1.0)));
    }

    float dispShift = dispersion * d * 18.0;
    float2 rCoord = clamp(refracted + normal * dispShift, float2(0.0), size - float2(1.0));
    float2 gCoord = clamp(refracted, float2(0.0), size - float2(1.0));
    float2 bCoord = clamp(refracted - normal * dispShift, float2(0.0), size - float2(1.0));

    half r = content.eval(rCoord).r;
    half g = content.eval(gCoord).g;
    half b = content.eval(bCoord).b;
    half a = content.eval(gCoord).a;
    return half4(r, g, b, a);
}
"""

@Composable
actual fun Modifier.snuggleLiquidGlass(
  backdrop: SnuggleBackdropState,
  shape: RoundedCornerShape,
  enabled: Boolean,
  blurRadiusDp: Float,
  tintColor: Color,
  refractionHeightDp: Float,
  refractionAmountDp: Float,
  chromaticAberration: Float,
  interactive: Boolean,
  pressedScale: Float,
): Modifier {
  if (!enabled) {
    return this
      .clip(shape)
      .background(tintColor.copy(alpha = 0.96f), shape)
      .border(0.75.dp, Color(0x1EFFFFFF), shape)
  }

  val interaction = rememberSnuggleGlassInteraction()
  val density = LocalDensity.current
  val sampledLayer = rememberGraphicsLayer()
  var surfaceRootOrigin by remember { mutableStateOf(Offset.Zero) }

  val pressProgress = if (interactive) interaction.pressProgress else 0f
  val scale = lerp(1f, pressedScale, pressProgress)

  val interactionMod =
    if (interactive) {
      Modifier.pointerInput(interaction) { interaction.detectPress(this) }
    } else {
      Modifier
    }

  return this
    .then(interactionMod)
    .onGloballyPositioned { coords ->
      val p = coords.positionInRoot()
      if (p != surfaceRootOrigin) {
        surfaceRootOrigin = p
      }
    }
    .graphicsLayer {
      scaleX = scale
      scaleY = scale
    }
    .clip(shape)
    .drawWithContent {
      val blurPx = with(density) { blurRadiusDp.dp.toPx() }.coerceAtLeast(1f)
      val refHeightPx = with(density) { refractionHeightDp.dp.toPx() }
      val refAmountPx = with(density) { refractionAmountDp.dp.toPx() }

      val topStart = shape.topStart.toPx(size, this)
      val topEnd = shape.topEnd.toPx(size, this)
      val bottomEnd = shape.bottomEnd.toPx(size, this)
      val bottomStart = shape.bottomStart.toPx(size, this)

      val renderEffect =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          val blur =
            AndroidRenderEffect.createBlurEffect(
              blurPx,
              blurPx,
              Shader.TileMode.CLAMP,
            )
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && refHeightPx > 1f) {
            runCatching {
              val shader = RuntimeShader(ANDROID_GLASS_REFRACTION_AGSL)
              shader.setFloatUniform("size", size.width, size.height)
              shader.setFloatUniform("cornerRadii", topStart, topEnd, bottomEnd, bottomStart)
              shader.setFloatUniform("refractionHeight", refHeightPx)
              shader.setFloatUniform("refractionAmount", refAmountPx * (1f + 0.18f * pressProgress))
              shader.setFloatUniform("dispersion", chromaticAberration.coerceIn(0f, 0.35f))
              val refracted = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
              AndroidRenderEffect.createChainEffect(refracted, blur)
            }.getOrDefault(blur)
          } else {
            blur
          }
        } else {
          null
        }

      // Sample live backdrop into an offscreen graphics layer
      val dx = backdrop.rootOrigin.x - surfaceRootOrigin.x
      val dy = backdrop.rootOrigin.y - surfaceRootOrigin.y
      sampledLayer.renderEffect = renderEffect?.asComposeRenderEffect()
      sampledLayer.record {
        translate(dx, dy) {
          drawLayer(backdrop.layer)
        }
      }
      drawLayer(sampledLayer)

      // Subtle contextual glass tint
      drawRect(tintColor.copy(alpha = (tintColor.alpha + 0.08f * pressProgress).coerceAtMost(0.85f)))

      // Interactive press radial glow
      if (interactive && pressProgress > 0.01f) {
        val touch = interaction.touchPosition
        drawRect(
          brush =
            Brush.radialGradient(
              colors = listOf(Color.White.copy(alpha = 0.18f * pressProgress), Color.Transparent),
              center = if (touch == Offset.Zero) center else touch,
              radius = size.maxDimension * 0.65f,
            ),
        )
      }

      // Foreground content
      drawContent()

      // Soft directional specular edge highlight
      val strokePx = with(density) { 1.dp.toPx() }
      val rimBrush =
        Brush.linearGradient(
          colors =
            listOf(
              Color.White.copy(alpha = 0.42f + 0.18f * pressProgress),
              Color.White.copy(alpha = 0.10f),
              Color.White.copy(alpha = 0.24f + 0.12f * pressProgress),
            ),
          start = Offset.Zero,
          end = Offset(size.width, size.height),
        )
      val outline = shape.createOutline(size, LayoutDirection.Ltr, this)
      if (outline is androidx.compose.ui.graphics.Outline.Rounded) {
        drawRoundRect(
          brush = rimBrush,
          cornerRadius = CornerRadius(topStart, topStart),
          style = Stroke(width = strokePx),
        )
      }
    }
}
