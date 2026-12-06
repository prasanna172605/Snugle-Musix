package com.snuggle.desktop.utils

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toAwtImage
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.openFileSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import javax.imageio.ImageIO

suspend fun saveImage(
    image: ImageBitmap,
    title: String,
    filename: String,
): Boolean {
    val destination =
        FileKit
            .openFileSaver(
                suggestedName = filename.substringBeforeLast('.', filename),
                defaultExtension = "png",
                allowedExtensions = setOf("png"),
                dialogSettings = FileKitDialogSettings(title = title),
            )?.file ?: return false
    withContext(Dispatchers.IO) {
        val temporary = Files.createTempFile(destination.absoluteFile.parentFile.toPath(), ".image-", ".png")
        try {
            check(ImageIO.write(image.toAwtImage(), "png", temporary.toFile()))
            Files.move(temporary, destination.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temporary)
        }
    }
    return true
}

suspend fun shareStoryImageOnDesktop(
    image: ImageBitmap,
    filename: String,
): Boolean =
    withContext(Dispatchers.IO) {
        val outDir = File(System.getProperty("user.home"), "Pictures/Snuggle-Musix")
        outDir.mkdirs()
        val outFile = File(outDir, filename)
        val awtImage = image.toAwtImage()
        val copy = BufferedImage(awtImage.width, awtImage.height, BufferedImage.TYPE_INT_ARGB)
        val g2d = copy.createGraphics()
        g2d.drawImage(awtImage, 0, 0, null)
        g2d.dispose()
        check(ImageIO.write(copy, "png", outFile))
        val transferable =
            object : Transferable {
                override fun getTransferDataFlavors() = arrayOf(DataFlavor.imageFlavor)

                override fun isDataFlavorSupported(flavor: DataFlavor?) = flavor == DataFlavor.imageFlavor

                override fun getTransferData(flavor: DataFlavor?): Any {
                    if (flavor == DataFlavor.imageFlavor) return copy
                    throw UnsupportedFlavorException(flavor)
                }
            }
        Toolkit.getDefaultToolkit().systemClipboard.setContents(transferable, null)
        true
    }
