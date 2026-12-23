/*
 * Uses optical Liquid Glass SDF refraction, 7-band chromatic dispersion, and
 * directional highlight shaders vendored from Kyant0/backdrop v2.0.0
 * (https://github.com/Kyant0/backdrop — Copyright 2025 Kyant, Apache License 2.0),
 * adapted for Compose Multiplatform Desktop / Skiko 0.9.37.4 (`org.jetbrains.skia`).
 *
 * Root-cause fix for Desktop Liquid Glass on Skiko 0.9.37.4:
 *   1. On Compose Multiplatform Desktop 1.10.1 / Skiko 0.9.37.4, drawing a nested
 *      `GraphicsLayer` with a RuntimeShader `renderEffect` (or inside plain `saveLayer`)
 *      produced transparent pixels (leaving only the tint + rim over unblurred artwork).
 *   2. Using Skia's native `Canvas.SaveLayerRec(bounds, paint, backdrop = finalFilter)`
 *      samples the EXACT live pixels already composited behind every glass surface
 *      directly from the backing surface — zero GraphicsLayer dropout, zero coordinate
 *      drift, zero feedback loops — and runs the full Kyant vibrancy -> Gaussian blur ->
 *      rounded-rect SDF lens refraction -> 7-band chromatic dispersion pipeline cleanly.
 */
package snuggle.musix.shared.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import org.jetbrains.skia.Canvas as SkiaCanvas
import org.jetbrains.skia.ColorFilter
import org.jetbrains.skia.ColorMatrix
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.RRect
import org.jetbrains.skia.Rect
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder
import java.io.File
import kotlin.math.PI

// Copyright 2025 Kyant — Apache License 2.0 (vendored from Kyant0/backdrop v2.0.0)
private const val KYANT_ROUNDED_RECT_SDF = """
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
"""

private const val KYANT_REFRACTION_SKSL = """
uniform shader content;

uniform float2 size;
uniform float2 offset;
uniform float4 cornerRadii;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float depthEffect;

$KYANT_ROUNDED_RECT_SDF

float circleMap(float x) {
    return 1.0 - sqrt(clamp(1.0 - x * x, 0.0, 1.0));
}

half4 main(float2 coord) {
    float2 halfSize = max(size * 0.5, float2(1.0));
    float2 centeredCoord = (coord + offset) - halfSize;
    float radius = min(radiusAt(centeredCoord, cornerRadii), min(halfSize.x, halfSize.y));

    float sd = sdRoundedRect(centeredCoord, halfSize, radius);
    if (-sd >= refractionHeight) {
        return content.eval(coord);
    }
    sd = min(sd, 0.0);

    float d = circleMap(1.0 - (-sd / max(refractionHeight, 0.001))) * refractionAmount;
    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 g0 = gradSdRoundedRect(centeredCoord, halfSize, gradRadius);
    float cLen = max(length(centeredCoord), 0.0001);
    float2 gCombined = g0 + depthEffect * (centeredCoord / cLen);
    float gLen = max(length(gCombined), 0.0001);
    float2 grad = gCombined / gLen;

    return content.eval(coord + d * grad);
}
"""

private const val KYANT_REFRACTION_DISPERSION_SKSL = """
uniform shader content;

uniform float2 size;
uniform float2 offset;
uniform float4 cornerRadii;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float depthEffect;
uniform float chromaticAberration;

$KYANT_ROUNDED_RECT_SDF

float circleMap(float x) {
    return 1.0 - sqrt(clamp(1.0 - x * x, 0.0, 1.0));
}

half4 main(float2 coord) {
    float2 halfSize = max(size * 0.5, float2(1.0));
    float2 centeredCoord = (coord + offset) - halfSize;
    float radius = min(radiusAt(centeredCoord, cornerRadii), min(halfSize.x, halfSize.y));

    float sd = sdRoundedRect(centeredCoord, halfSize, radius);
    if (-sd >= refractionHeight) {
        return content.eval(coord);
    }
    sd = min(sd, 0.0);

    float d = circleMap(1.0 - (-sd / max(refractionHeight, 0.001))) * refractionAmount;
    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 g0 = gradSdRoundedRect(centeredCoord, halfSize, gradRadius);
    float cLen = max(length(centeredCoord), 0.0001);
    float2 gCombined = g0 + depthEffect * (centeredCoord / cLen);
    float gLen = max(length(gCombined), 0.0001);
    float2 grad = gCombined / gLen;

    float2 refractedCoord = coord + d * grad;
    float dispersionIntensity = chromaticAberration * ((centeredCoord.x * centeredCoord.y) / max(halfSize.x * halfSize.y, 1.0));
    float2 dispersedCoord = d * grad * dispersionIntensity;

    half4 color = half4(0.0);

    half4 red = content.eval(refractedCoord + dispersedCoord);
    color.r += red.r / 3.5;
    color.a += red.a / 7.0;

    half4 orange = content.eval(refractedCoord + dispersedCoord * (2.0 / 3.0));
    color.r += orange.r / 3.5;
    color.g += orange.g / 7.0;
    color.a += orange.a / 7.0;

    half4 yellow = content.eval(refractedCoord + dispersedCoord * (1.0 / 3.0));
    color.r += yellow.r / 3.5;
    color.g += yellow.g / 3.5;
    color.a += yellow.a / 7.0;

    half4 green = content.eval(refractedCoord);
    color.g += green.g / 3.5;
    color.a += green.a / 7.0;

    half4 cyan = content.eval(refractedCoord - dispersedCoord * (1.0 / 3.0));
    color.g += cyan.g / 3.5;
    color.b += cyan.b / 3.0;
    color.a += cyan.a / 7.0;

    half4 blue = content.eval(refractedCoord - dispersedCoord * (2.0 / 3.0));
    color.b += blue.b / 3.0;
    color.a += blue.a / 7.0;

    half4 purple = content.eval(refractedCoord - dispersedCoord);
    color.r += purple.r / 7.0;
    color.b += purple.b / 3.0;
    color.a += purple.a / 7.0;

    return color;
}
"""

private const val KYANT_DEFAULT_HIGHLIGHT_SKSL = """
uniform float2 size;
uniform float4 cornerRadii;
uniform float4 color;
uniform float angle;
uniform float falloff;

$KYANT_ROUNDED_RECT_SDF

half4 main(float2 coord) {
    float2 halfSize = max(size * 0.5, float2(1.0));
    float2 centeredCoord = coord - halfSize;
    float radius = min(radiusAt(centeredCoord, cornerRadii), min(halfSize.x, halfSize.y));

    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 grad = gradSdRoundedRect(centeredCoord, halfSize, gradRadius);
    float2 normal = float2(cos(angle), sin(angle));
    float d = dot(grad, normal);
    float intensity = pow(abs(d), falloff);
    return half4(color) * intensity;
}
"""

private fun writeDiag(line: String) {
  runCatching {
    val dir = File(System.getenv("LOCALAPPDATA") ?: System.getProperty("user.home"), "SnuggleMusix")
    dir.mkdirs()
    File(dir, "glass_diag.log").appendText("$line\n")
  }
}

private val kyantRefractionEffect: RuntimeEffect? by lazy {
  runCatching { RuntimeEffect.makeForShader(KYANT_REFRACTION_SKSL) }
    .onFailure { writeDiag("ERR KYANT_REFRACTION_SKSL: ${it.message}") }
    .getOrNull()
}

private val kyantDispersionEffect: RuntimeEffect? by lazy {
  runCatching { RuntimeEffect.makeForShader(KYANT_REFRACTION_DISPERSION_SKSL) }
    .onFailure { writeDiag("ERR KYANT_REFRACTION_DISPERSION_SKSL: ${it.message}") }
    .getOrNull()
}

private val kyantHighlightEffect: RuntimeEffect? by lazy {
  runCatching { RuntimeEffect.makeForShader(KYANT_DEFAULT_HIGHLIGHT_SKSL) }
    .onFailure { writeDiag("ERR KYANT_DEFAULT_HIGHLIGHT_SKSL: ${it.message}") }
    .getOrNull()
}

private fun buildColorControlsFilter(
  brightness: Float = 0.05f,
  contrast: Float = 1f,
  saturation: Float = 1.5f,
): ColorFilter {
  val invSat = 1f - saturation
  val r = 0.213f * invSat
  val g = 0.715f * invSat
  val b = 0.072f * invSat
  val c = contrast
  val t = 0.5f - c * 0.5f + brightness
  val s = saturation
  val cr = c * r
  val cg = c * g
  val cb = c * b
  val cs = c * s
  return ColorFilter.makeMatrix(
    ColorMatrix(
      cr + cs, cg, cb, 0f, t,
      cr, cg + cs, cb, 0f, t,
      cr, cg, cb + cs, 0f, t,
      0f, 0f, 0f, 1f, 0f,
    ),
  )
}

private val kyantVibrancyColorFilter: ColorFilter = buildColorControlsFilter(
  brightness = 0.05f,
  contrast = 1f,
  saturation = 1.5f,
)

private var diagMiniPlayerLogged = false
private var loggedShaderErrorOnce = false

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
  // When Glass is OFF, render clean flat surface with identical geometry.
  // Never turn Color.Transparent into opaque black!
  if (!enabled) {
    if (tintColor.alpha <= 0.004f) {
      return this.clip(shape)
    }
    return this
      .clip(shape)
      .background(tintColor.copy(alpha = 0.96f), shape)
      .border(0.75.dp, Color(0x1FFFFFFF), shape)
  }

  val interaction = if (interactive) rememberSnuggleGlassInteraction() else null

  return this
    .graphicsLayer {
      if (interaction != null) {
        val scale = lerp(1f, pressedScale, interaction.pressProgress)
        scaleX = scale
        scaleY = scale
      }
    }
    .shadow(
      elevation = 14.dp,
      shape = shape,
      ambientColor = Color(0x55000000),
      spotColor = Color(0x88000000),
    )
    .clip(shape)
    .then(
      if (interaction != null) {
        Modifier.pointerInput(interaction) { interaction.detectPress(this) }
      } else {
        Modifier
      },
    )
    .drawWithContent {
      val press = interaction?.pressProgress ?: 0f
      val touch = interaction?.touchPosition ?: Offset(size.width * 0.5f, size.height * 0.5f)
      val minDim = minOf(size.width, size.height)

      if (size.width <= 4f || size.height <= 4f) {
        drawContent()
        return@drawWithContent
      }

      // Exact Kyant0/SimpMusic optical pipeline:
      //   1. vibrancy + colorControls (brightness=0.05, contrast=1.0, saturation=1.5)
      //   2. balanced Gaussian blur (preserves distinct color regions & natural contrast)
      //   3. rounded-rect SDF lens refraction + 7-band chromatic dispersion (depthEffect=false)
      val sigmaPx = ((blurRadiusDp * 0.50f + 2f * press) * density).coerceIn(3.2f, 12f)

      val maxRadius = minDim * 0.5f
      val isLtr = layoutDirection == LayoutDirection.Ltr
      val tl = (if (isLtr) shape.topStart else shape.topEnd).toPx(size, this).coerceAtMost(maxRadius)
      val tr = (if (isLtr) shape.topEnd else shape.topStart).toPx(size, this).coerceAtMost(maxRadius)
      val br = (if (isLtr) shape.bottomEnd else shape.bottomStart).toPx(size, this).coerceAtMost(maxRadius)
      val bl = (if (isLtr) shape.bottomStart else shape.bottomEnd).toPx(size, this).coerceAtMost(maxRadius)

      val colorBoosted = ImageFilter.makeColorFilter(kyantVibrancyColorFilter, null, null)
      val blurred = ImageFilter.makeBlur(sigmaPx, sigmaPx, FilterTileMode.CLAMP, colorBoosted, null)

      val useDispersion = chromaticAberration > 0.005f
      val lensEffect = if (useDispersion) kyantDispersionEffect else kyantRefractionEffect
      val finalFilter = if (lensEffect != null) {
        try {
          val safeHeight = minOf((refractionHeightDp + 2f * press) * density, minDim * 0.45f).coerceAtLeast(6f)
          val safeAmount = minOf((refractionAmountDp + 8f * press) * density, minDim * 0.65f).coerceAtLeast(8f)
          val builder = RuntimeShaderBuilder(lensEffect).apply {
            uniform("size", size.width, size.height)
            uniform("offset", 0f, 0f)
            uniform("cornerRadii", floatArrayOf(tl, tr, br, bl))
            uniform("refractionHeight", safeHeight)
            uniform("refractionAmount", -safeAmount)
            uniform("depthEffect", 0f)
            if (useDispersion) {
              uniform("chromaticAberration", (chromaticAberration * 10f).coerceIn(0.80f, 1.35f))
            }
          }
          ImageFilter.makeRuntimeShader(builder, "content", blurred)
        } catch (t: Throwable) {
          if (!loggedShaderErrorOnce) {
            loggedShaderErrorOnce = true
            writeDiag("RUNTIME_SHADER_ERR: ${t.message}")
          }
          blurred
        }
      } else {
        blurred
      }

      if (!diagMiniPlayerLogged && size.width > 500f) {
        diagMiniPlayerLogged = true
        writeDiag(
          "MINI_PLAYER_BACKDROP_REC w=${size.width} h=${size.height} sigma=$sigmaPx " +
            "disp=${kyantDispersionEffect != null} hl=${kyantHighlightEffect != null} mode=SaveLayerRec.backdrop",
        )
      }

      // Native Skia SaveLayerRec(backdrop = finalFilter):
      // Samples LIVE composited pixels directly behind this surface (no GraphicsLayer dropout!).
      drawIntoCanvas { canvas ->
        val nc = canvas.nativeCanvas
        val rrect = RRect.makeComplexXYWH(
          0f,
          0f,
          size.width,
          size.height,
          floatArrayOf(tl, tl, tr, tr, br, br, bl, bl),
        )
        nc.save()
        nc.clipRRect(rrect, true)
        nc.saveLayer(
          SkiaCanvas.SaveLayerRec(
            Rect.makeXYWH(0f, 0f, size.width, size.height),
            null,
            finalFilter,
            null,
            SkiaCanvas.SaveLayerFlags(),
          ),
        )
        nc.restore()
        nc.restore()
      }

      // Subtle translucent veil (lets refracted artwork colors shine through cleanly!)
      drawRect(tintColor)

      // Subtle upper specular sheen for glass depth (kept ultra-light so dark/blue/warm contrast stays crisp)
      drawRect(
        brush = Brush.verticalGradient(
          0f to Color.White.copy(alpha = 0.04f),
          0.32f to Color.Transparent,
          1f to Color.White.copy(alpha = 0.01f),
        ),
      )

      // Localized pointer press radial glow (Plus blend — exact SimpMusic/Android feel)
      if (press > 0.005f) {
        drawRect(
          brush = Brush.radialGradient(
            colors = listOf(
              Color.White.copy(alpha = 0.22f * press),
              Color.Transparent,
            ),
            center = touch,
            radius = maxOf(minDim * 1.4f, 64f),
          ),
          blendMode = BlendMode.Plus,
        )
      }

      // Exact Kyant 45 deg directional highlight shader rim (BlendMode.Plus)
      val hl = kyantHighlightEffect
      val cr = tl
      if (hl != null) {
        runCatching {
          val hlBuilder = RuntimeShaderBuilder(hl).apply {
            uniform("size", size.width, size.height)
            uniform("cornerRadii", floatArrayOf(tl, tr, br, bl))
            uniform("color", floatArrayOf(1f, 1f, 1f, (0.42f + 0.14f * press).coerceAtMost(0.68f)))
            uniform("angle", (PI / 4.0).toFloat())
            uniform("falloff", 1.2f)
          }
          drawRoundRect(
            brush = ShaderBrush(hlBuilder.makeShader()),
            cornerRadius = CornerRadius(cr, cr),
            style = Stroke(width = 0.75.dp.toPx()),
            blendMode = BlendMode.Plus,
          )
        }.onFailure {
          drawRoundRect(
            brush = Brush.linearGradient(
              colors = listOf(Color.White.copy(alpha = 0.44f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.26f)),
              start = Offset.Zero,
              end = Offset(size.width, size.height),
            ),
            cornerRadius = CornerRadius(cr, cr),
            style = Stroke(width = 0.9.dp.toPx()),
          )
        }
      } else {
        drawRoundRect(
          brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.44f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.26f)),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
          ),
          cornerRadius = CornerRadius(cr, cr),
          style = Stroke(width = 0.9.dp.toPx()),
        )
      }

      // Crisp foreground content drawn completely un-distorted above the optical glass
      drawContent()
    }
}
