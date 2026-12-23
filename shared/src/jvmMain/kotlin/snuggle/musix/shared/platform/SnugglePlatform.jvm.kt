package snuggle.musix.shared.platform

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Color as SkiaColor
import org.jetbrains.skia.Image
import snuggle.musix.shared.model.SnuggleIconVariant
import snuggle.musix.shared.model.SnuggleSharePayload
import java.awt.Desktop
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.Collections
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private val imageHttpClient: HttpClient by lazy {
  HttpClient.newBuilder()
    .followRedirects(HttpClient.Redirect.NORMAL)
    .connectTimeout(Duration.ofSeconds(6))
    .build()
}

private val imageCache: MutableMap<String, ImageBitmap> =
  Collections.synchronizedMap(
    object : LinkedHashMap<String, ImageBitmap>(120, 0.75f, true) {
      override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>): Boolean =
        size > 160
    },
  )

private val rawImageCache: MutableMap<String, ByteArray> =
  Collections.synchronizedMap(
    object : LinkedHashMap<String, ByteArray>(40, 0.75f, true) {
      override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ByteArray>): Boolean =
        size > 48
    },
  )

private val iconBitmapCache: MutableMap<SnuggleIconVariant, ImageBitmap> =
  Collections.synchronizedMap(mutableMapOf())

object JvmDesktopPlatformHooks {
  var onApplyIconVariant: ((SnuggleIconVariant) -> Unit)? = null
}

fun clearDesktopImageCache() {
  imageCache.clear()
  rawImageCache.clear()
}

actual fun platformName(): String =
  "Desktop (${System.getProperty("os.name")} ${System.getProperty("os.arch")})"

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun openExternalUrl(url: String) {
  runCatching {
    if (Desktop.isDesktopSupported()) {
      Desktop.getDesktop().browse(URI(url))
    }
  }
}

actual fun copyTextToSystemClipboard(text: String): Boolean {
  if (text.isBlank()) return false
  return runCatching {
    val sel = java.awt.datatransfer.StringSelection(text)
    java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(sel, sel)
    true
  }.getOrDefault(false)
}

actual fun shareSnuggleContent(payload: SnuggleSharePayload): Boolean {
  val shareText = payload.url?.takeIf { it.isNotBlank() } ?: payload.fallbackText
  if (shareText.isBlank()) return false
  copyTextToSystemClipboard(shareText)
  return runCatching {
    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.MAIL)) {
      val encSubject = java.net.URLEncoder.encode("${payload.kind}: ${payload.title}", "UTF-8").replace("+", "%20")
      val encBody = java.net.URLEncoder.encode(payload.fallbackText, "UTF-8").replace("+", "%20")
      Desktop.getDesktop().mail(URI("mailto:?subject=$encSubject&body=$encBody"))
      true
    } else {
      false
    }
  }.getOrDefault(false)
}

actual fun createDefaultAudioEngine(): SnuggleAudioEngine = VlcjAudioEngine()

actual fun createDefaultBackend(): SnuggleBackend = JvmSnuggleBackend()

actual fun createDefaultLocalStore(): SnuggleLocalStore = JvmSnuggleLocalStore()

actual fun createDefaultConnectBridge(): SnuggleConnectBridge = JvmSnuggleConnectClient()

actual fun createDefaultListenTogetherBridge(): SnuggleListenTogetherBridge = JvmListenTogetherBridge()

actual fun createDefaultSpotifyBridge(): SnuggleSpotifyBridge = JvmSpotifyBridge()

actual fun applyAppIconVariant(variant: SnuggleIconVariant) {
  JvmDesktopPlatformHooks.onApplyIconVariant?.invoke(variant)
}

actual fun loadAppIconBitmap(variant: SnuggleIconVariant): ImageBitmap? {
  iconBitmapCache[variant]?.let { return it }
  val loaded = runCatching {
    val cl = Thread.currentThread().contextClassLoader ?: JvmDesktopPlatformHooks::class.java.classLoader
    val stream = cl.getResourceAsStream(variant.resourceName)
      ?: if (variant == SnuggleIconVariant.DEFAULT) cl.getResourceAsStream("snuggle_icon.png") else null
    stream?.use { Image.makeFromEncoded(it.readBytes()).toComposeImageBitmap() }
  }.getOrNull()
  if (loaded != null) {
    iconBitmapCache[variant] = loaded
  }
  return loaded
}

private val googleThumbSizeRegex = Regex("""=w(\d+)-h(\d+)([^?\s]*)""")

private fun upgradeThumbnailUrl(url: String, targetPx: Int = 720): String {
  val match = googleThumbSizeRegex.find(url) ?: return url
  val w = match.groupValues[1].toIntOrNull() ?: return url
  val h = match.groupValues[2].toIntOrNull() ?: return url
  if (max(w, h) >= targetPx) return url
  val suffix = match.groupValues[3]
  return url.replaceRange(match.range, "=w$targetPx-h$targetPx$suffix")
}

private suspend fun fetchImageBytes(url: String, targetPx: Int = 720): ByteArray? = withContext(Dispatchers.IO) {
  val upgraded = upgradeThumbnailUrl(url, targetPx)
  rawImageCache[upgraded]?.let { return@withContext it }
  if (upgraded != url) rawImageCache[url]?.let { return@withContext it }

  suspend fun tryGet(candidate: String): ByteArray? = runCatching {
    val req = HttpRequest.newBuilder(URI(candidate))
      .timeout(Duration.ofSeconds(10))
      .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
      .GET()
      .build()
    val resp = imageHttpClient.send(req, HttpResponse.BodyHandlers.ofByteArray())
    if (resp.statusCode() in 200..299 && resp.body().isNotEmpty()) resp.body() else null
  }.getOrNull()

  val bytes = tryGet(upgraded) ?: if (upgraded != url) tryGet(url) else null
  if (bytes != null) {
    rawImageCache[upgraded] = bytes
  }
  bytes
}

actual suspend fun extractArtworkSeedColor(url: String?): Color? {
  if (url.isNullOrBlank()) return null
  return withContext(Dispatchers.IO) {
    runCatching {
      val bytes = fetchImageBytes(url) ?: return@runCatching null
      val skiaImage = Image.makeFromEncoded(bytes)
      val bitmap = Bitmap.makeFromImage(skiaImage)
      val stepX = max(1, bitmap.width / 20)
      val stepY = max(1, bitmap.height / 20)

      // 12 hue buckets weighted by saturation and pleasant mid-luminance
      val bucketWeights = DoubleArray(12)
      val bucketR = DoubleArray(12)
      val bucketG = DoubleArray(12)
      val bucketB = DoubleArray(12)

      var y = 0
      while (y < bitmap.height) {
        var x = 0
        while (x < bitmap.width) {
          val argb = bitmap.getColor(x, y)
          val r = SkiaColor.getR(argb) / 255.0
          val g = SkiaColor.getG(argb) / 255.0
          val b = SkiaColor.getB(argb) / 255.0
          val mx = max(r, max(g, b))
          val mn = min(r, min(g, b))
          val delta = mx - mn
          val lum = (mx + mn) / 2.0
          val sat = if (delta < 0.001) 0.0 else delta / (1.0 - abs(2.0 * lum - 1.0)).coerceAtLeast(0.01)

          if (sat > 0.22 && lum in 0.16..0.82) {
            val hue = when {
              delta < 0.001 -> 0.0
              mx == r -> ((g - b) / delta + (if (g < b) 6.0 else 0.0)) * 60.0
              mx == g -> ((b - r) / delta + 2.0) * 60.0
              else -> ((r - g) / delta + 4.0) * 60.0
            }
            val bucket = ((hue / 30.0).toInt()).coerceIn(0, 11)
            val weight = sat * sat * (1.0 - abs(lum - 0.52))
            bucketWeights[bucket] += weight
            bucketR[bucket] += r * weight
            bucketG[bucket] += g * weight
            bucketB[bucket] += b * weight
          }
          x += stepX
        }
        y += stepY
      }

      val bestIdx = bucketWeights.indices.maxByOrNull { bucketWeights[it] } ?: return@runCatching null
      val totalW = bucketWeights[bestIdx]
      if (totalW < 0.5) return@runCatching null
      val avgR = (bucketR[bestIdx] / totalW).toFloat().coerceIn(0f, 1f)
      val avgG = (bucketG[bestIdx] / totalW).toFloat().coerceIn(0f, 1f)
      val avgB = (bucketB[bestIdx] / totalW).toFloat().coerceIn(0f, 1f)
      Color(red = avgR, green = avgG, blue = avgB, alpha = 1f)
    }.getOrNull()
  }
}

@Composable
actual fun SnuggleRemoteImage(
  url: String?,
  contentDescription: String?,
  modifier: Modifier,
  contentScale: ContentScale,
  fallbackIcon: ImageVector,
  alignment: Alignment,
) {
  val resolvedUrl = url?.let { upgradeThumbnailUrl(it, 720) }
  var bitmap by remember(resolvedUrl) { mutableStateOf(resolvedUrl?.let { imageCache[it] }) }

  LaunchedEffect(resolvedUrl) {
    if (resolvedUrl.isNullOrBlank() || bitmap != null) return@LaunchedEffect
    val loaded = withContext(Dispatchers.IO) {
      runCatching {
        val bytes = fetchImageBytes(resolvedUrl, 720) ?: return@runCatching null
        Image.makeFromEncoded(bytes).toComposeImageBitmap()
      }.getOrNull()
    }
    if (loaded != null) {
      imageCache[resolvedUrl] = loaded
      bitmap = loaded
    }
  }

  Box(
    modifier = modifier.background(Color(0xFF1A1A22)),
    contentAlignment = Alignment.Center,
  ) {
    val bmp = bitmap
    if (bmp != null) {
      androidx.compose.foundation.Image(
        bitmap = bmp,
        contentDescription = contentDescription,
        contentScale = contentScale,
        alignment = alignment,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Icon(
        imageVector = fallbackIcon,
        contentDescription = contentDescription,
        tint = Color(0xFF6B6B7A),
        modifier = Modifier.size(26.dp),
      )
    }
  }
}
