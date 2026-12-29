package snuggle.musix.aberrant.utils

import java.io.OutputStream

/**
 * Small GIF89a writer for original, locally drawn cards. Uses a fixed RGB332
 * palette; bounded literal LZW groups avoid a large dictionary or retaining
 * animation frames. A caller supplies one reusable frame's pixels at a time.
 */
internal object MetadataGifEncoder {
  fun encode(
    output: OutputStream,
    width: Int,
    height: Int,
    frameCount: Int,
    delayHundredths: Int = 14,
    render: (frame: Int, pixels: IntArray) -> Unit,
  ) {
    require(width in 1..800 && height in 1..800 && frameCount in 2..24)
    require(delayHundredths in 1..65535)
    fun byte(value: Int) = output.write(value and 255)
    fun little(value: Int) { byte(value); byte(value shr 8) }
    fun ascii(value: String) { output.write(value.toByteArray(Charsets.US_ASCII)) }

    ascii("GIF89a")
    little(width); little(height)
    byte(0xF7) // 256-entry global color table, RGB components 8-bit
    byte(0); byte(0)
    for (index in 0..255) {
      byte(((index shr 5) and 7) * 255 / 7)
      byte(((index shr 2) and 7) * 255 / 7)
      byte((index and 3) * 255 / 3)
    }
    // Repeat indefinitely.
    byte(0x21); byte(0xFF); byte(11); ascii("NETSCAPE2.0")
    byte(3); byte(1); little(0); byte(0)

    val pixels = IntArray(width * height)
    repeat(frameCount) { frame ->
      render(frame, pixels)
      // Repaint the full frame, with no transparency.
      byte(0x21); byte(0xF9); byte(4); byte(0x04)
      little(delayHundredths); byte(0); byte(0)
      byte(0x2C); little(0); little(0); little(width); little(height); byte(0)
      byte(8) // LZW minimum code size
      val writer = LiteralBlocks(output)
      writer.code(256) // CLEAR
      pixels.forEachIndexed { index, argb ->
        // Reset before a decoder's dictionary can require 10-bit codes.
        if (index > 0 && index % 200 == 0) writer.code(256)
        val rgb332 = ((argb ushr 16) and 0xE0) or
          ((argb ushr 11) and 0x1C) or ((argb ushr 6) and 3)
        writer.code(rgb332)
      }
      writer.code(257) // END
      writer.finish()
    }
    byte(0x3B)
  }

  /** Packs 9-bit LZW codes, least-significant bit first, into GIF subblocks. */
  private class LiteralBlocks(private val output: OutputStream) {
    private val block = ByteArray(255)
    private var used = 0
    private var pending = 0
    private var bits = 0
    fun code(value: Int) {
      pending = pending or (value shl bits)
      bits += 9
      while (bits >= 8) {
        add(pending and 255)
        pending = pending ushr 8
        bits -= 8
      }
    }
    private fun add(value: Int) {
      block[used++] = value.toByte()
      if (used == block.size) flush()
    }
    private fun flush() {
      if (used == 0) return
      output.write(used)
      output.write(block, 0, used)
      used = 0
    }
    fun finish() {
      if (bits > 0) add(pending and 255)
      flush()
      output.write(0)
    }
  }
}
