package snuggle.musix.aberrant.utils

import android.graphics.Bitmap
import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SongShareCardsTest {
  @Test fun sharesPngAndGifWithMimeTypeAndUriGrant() {
    for (animated in listOf(false, true)) {
      val uri = Uri.parse("content://com.snuggle.music.FileProvider/cache/song_share_cards/test." + if (animated) "gif" else "png")
      val intent = SongShareCards.createImageShareIntent(uri, animated)
      assertEquals(Intent.ACTION_SEND, intent.action)
      assertEquals(if (animated) "image/gif" else "image/png", intent.type)
      assertEquals(uri, intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
      assertEquals(uri, intent.clipData?.getItemAt(0)?.uri)
      assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
    }
  }

  @Test fun rendersLoopingMetadataAnimation() {
    val output = ByteArrayOutputStream()
    SongShareCards.writeAnimation(output, "தமிழ் பாடல்", "கலைஞர்")
    val readers = ImageIO.getImageReadersByFormatName("gif")
    val reader = readers.next()
    try {
      ImageIO.createImageInputStream(ByteArrayInputStream(output.toByteArray())).use { stream ->
        reader.input = stream
        assertEquals(10, reader.getNumImages(true))
        val first = reader.read(0)
        val later = reader.read(2)
        assertEquals(480, first.width)
        assertEquals(480, first.height)
        assertTrue((50 until 200).any { y -> (38 until 170).any { x -> first.getRGB(x, y) != later.getRGB(x, y) } })
      }
    } finally {
      reader.dispose()
    }
  }

  @Test fun rendersBoundedOriginalPngWithLongTamilMetadata() {
    val card = SongShareCards.render("தமிழ் பாடல் ".repeat(100), "கலைஞர்")
    try {
      assertEquals(800, card.width)
      assertEquals(800, card.height)
      val output = ByteArrayOutputStream()
      assertTrue(card.compress(Bitmap.CompressFormat.PNG, 100, output))
      assertTrue(output.size() > 1000)
      assertTrue(output.toByteArray().take(4) == listOf(137.toByte(), 80.toByte(), 78.toByte(), 71.toByte()))
    } finally {
      card.recycle()
    }
  }
}
