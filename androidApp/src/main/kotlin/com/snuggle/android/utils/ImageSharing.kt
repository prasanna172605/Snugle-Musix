package com.snuggle.android.utils

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

suspend fun shareImage(
    context: Context,
    image: ImageBitmap,
    chooserTitle: String,
): Boolean {
    val uri = saveImageToCacheUri(context, image)
    launchSystemImageShare(context, uri, chooserTitle)
    return true
}

suspend fun shareImageToInstagramStory(
    context: Context,
    image: ImageBitmap,
    chooserTitle: String,
): Boolean {
    val uri = saveImageToCacheUri(context, image)
    val storyIntent =
        Intent("com.instagram.share.ADD_TO_STORY").apply {
            setDataAndType(uri, "image/png")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    runCatching {
        context.grantUriPermission("com.instagram.android", uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(storyIntent)
    } catch (_: ActivityNotFoundException) {
        launchSystemImageShare(context, uri, chooserTitle)
    }
    return true
}

private suspend fun saveImageToCacheUri(
    context: Context,
    image: ImageBitmap,
): Uri =
    withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "images").apply { mkdirs() }
        val file = File.createTempFile("image_", ".png", directory)
        try {
            file.outputStream().use { check(image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (e: Exception) {
            file.delete()
            throw e
        }
    }

private fun launchSystemImageShare(
    context: Context,
    uri: Uri,
    chooserTitle: String,
) {
    val intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, chooserTitle, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    context.startActivity(Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
