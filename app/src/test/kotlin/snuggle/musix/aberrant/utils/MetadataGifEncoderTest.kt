package snuggle.musix.aberrant.utils

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetadataGifEncoderTest {
  @Test fun decodesAllFramesAcrossLzwResets() {
    val output = ByteArrayOutputStream()
    val width = 37
    val height = 31
    MetadataGifEncoder.encode(output, width, height, 3) { frame, pixels ->
      pixels.indices.forEach { i ->
        pixels[i] = if ((i + frame) % 2 == 0) 0xFFFF0000.toInt() else 0xFF00FF00.toInt()
      }
    }
    val bytes = output.toByteArray()
    assertTrue(bytes.copyOfRange(0, 6).contentEquals("GIF89a".toByteArray()))
    val readers = ImageIO.getImageReadersByFormatName("gif")
    assertTrue(readers.hasNext())
    val reader = readers.next()
    try {
      ImageIO.createImageInputStream(ByteArrayInputStream(bytes)).use { stream ->
        reader.input = stream
        assertEquals(3, reader.getNumImages(true))
        repeat(3) { frame ->
          val image = reader.read(frame)
          assertEquals(width, image.width)
          assertEquals(height, image.height)
          repeat(height) { y ->
            repeat(width) { x ->
              assertEquals(
                if ((y * width + x + frame) % 2 == 0) 0xFFFF0000.toInt() else 0xFF00FF00.toInt(),
                image.getRGB(x, y),
              )
            }
          }
        }
      }
    } finally {
      reader.dispose()
    }
  }
}
