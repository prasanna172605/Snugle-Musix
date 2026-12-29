package snuggle.musix.aberrant.utils

import android.app.AlertDialog
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.OutputStream
import kotlin.math.sin
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import snuggle.musix.aberrant.R

/**
 * Shares an original, locally rendered metadata card. No media URL, audio, network
 * lookup or borrowed artwork is used. The existing link/file action remains available.
 */
internal object SongShareCards {
  fun show(
    context: Context,
    title: String,
    artist: String,
    originalActionLabel: Int,
    shareOriginal: () -> Unit,
  ) {
    AlertDialog.Builder(context)
      .setTitle(R.string.share)
      .setItems(
        arrayOf(
          context.getString(originalActionLabel),
          context.getString(R.string.share_song_card),
          context.getString(R.string.share_song_card_animated),
        ),
      ) { _, index ->
        if (index == 0) shareOriginal()
        else CoroutineScope(Dispatchers.Main).launch {
          val animated = index == 2
          try {
            val uri = withContext(Dispatchers.IO) {
              val folder = File(context.cacheDir, "song_share_cards").apply { mkdirs() }
              val cutoff = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
              folder.listFiles()?.filter { it.isFile && it.lastModified() < cutoff }
                ?.forEach { it.delete() }
              val suffix = if (animated) "gif" else "png"
              val file = File(folder, "${UUID.randomUUID()}.$suffix")
              try {
                file.outputStream().buffered().use { stream ->
                  if (animated) {
                    writeAnimation(stream, title, artist)
                  } else {
                    val card = render(title, artist)
                    try {
                      check(card.compress(Bitmap.CompressFormat.PNG, 100, stream))
                    } finally {
                      card.recycle()
                    }
                  }
                }
              } catch (error: Exception) {
                file.delete()
                throw error
              }
              FileProvider.getUriForFile(context, "${context.packageName}.FileProvider", file)
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
              type = if (animated) "image/gif" else "image/png"
              putExtra(Intent.EXTRA_STREAM, uri)
              clipData = ClipData.newRawUri("Song card", uri)
              addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, context.getString(if (animated) R.string.share_song_card_animated else R.string.share_song_card)))
          } catch (_: Exception) {
            Toast.makeText(context, R.string.share_song_card_failed, Toast.LENGTH_SHORT).show()
          }
        }
      }
      .show()
  }

  /** Bitmap-only renderer: bounded dimensions and bidi-aware wrapping for Tamil / long titles. */
  internal fun render(title: String, artist: String): Bitmap =
    renderFrame(title, artist, 800, null)

  internal fun writeAnimation(output: OutputStream, title: String, artist: String) {
    val size = 480
    val frames = 10
    MetadataGifEncoder.encode(output, size, size, frames) { frame, pixels ->
      val card = renderFrame(title, artist, size, frame * 2.0 * Math.PI / frames)
      try {
        card.getPixels(pixels, 0, size, 0, 0, size, size)
      } finally {
        card.recycle()
      }
    }
  }

  private fun renderFrame(title: String, artist: String, size: Int, phase: Double?): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.scale(size / 800f, size / 800f)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = LinearGradient(0f, 0f, 800f, 800f,
      intArrayOf(Color.rgb(11, 17, 33), Color.rgb(16, 67, 105), Color.rgb(12, 20, 38)),
      null, Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, 800f, 800f, paint)
    paint.shader = null
    paint.color = Color.argb(34, 175, 230, 255)
    canvas.drawCircle(665f, 163f, 200f, paint)
    canvas.drawCircle(690f, 170f, 145f, paint)
    paint.color = Color.rgb(122, 221, 255)
    val bars = listOf(46f, 94f, 145f, 92f, 60f, 116f, 170f, 118f, 74f)
    bars.forEachIndexed { i, h ->
      // Decorative procedural motion, unrelated to the actual track waveform.
      val height = if (phase == null) h else h * (0.72 + 0.28 * sin(phase + i * 0.8)).toFloat()
      val x = 64f + i * 24f
      canvas.drawRoundRect(RectF(x, 235f - height / 2, x + 12f, 235f + height / 2), 6f, 6f, paint)
    }
    drawText(canvas, "SNUGGLE MUSIX", 64f, 56f, 680, 30f, Color.rgb(122, 221, 255), true, 1)
    drawText(canvas, title.take(800), 64f, 370f, 672, 54f, Color.WHITE, true, 3)
    drawText(canvas, artist.take(800), 64f, 595f, 672, 32f, Color.rgb(190, 220, 238), false, 2)
    paint.color = Color.rgb(122, 221, 255)
    canvas.drawRoundRect(RectF(64f, 735f, 736f, 741f), 3f, 3f, paint)
    return bitmap
  }

  private fun drawText(
    canvas: Canvas, text: String, x: Float, y: Float, width: Int, fontSize: Float,
    color: Int, bold: Boolean, lines: Int,
  ) {
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      this.color = color
      textSize = fontSize
      typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
    }
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
      .setAlignment(Layout.Alignment.ALIGN_NORMAL)
      .setMaxLines(lines)
      .setEllipsize(TextUtils.TruncateAt.END)
      .setIncludePad(false)
      .build()
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
  }
}
