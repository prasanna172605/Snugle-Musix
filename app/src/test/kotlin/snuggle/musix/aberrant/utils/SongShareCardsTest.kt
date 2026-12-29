package snuggle.musix.aberrant.utils

import android.graphics.Bitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SongShareCardsTest {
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
