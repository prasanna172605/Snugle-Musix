@file:OptIn(ExperimentalCoilApi::class)

package com.snuggle.desktop.utils

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.annotation.ExperimentalCoilApi
import coil3.map.Mapper
import coil3.memory.MemoryCache
import coil3.network.DeDupeConcurrentRequestStrategy
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.CachePolicy
import com.snuggle.shared.network.ArtworkResponseSizeLimitInterceptor
import com.snuggle.shared.network.PublicArtworkDns
import com.snuggle.shared.network.sharedOkHttpClient
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.storage.ResizableImageDiskCache
import com.snuggle.shared.utils.ArtworkSizingInterceptor
import com.snuggle.shared.utils.PortableMode
import com.snuggle.shared.utils.XdgUtils
import com.snuggle.shared.utils.evictArtworkCache
import okio.Path.Companion.toPath
import java.io.File

private const val MEMORY_CACHE_BYTES = 16L * 1024 * 1024

object DesktopImageLoader {
    private var imageLoader: ImageLoader? = null

    @Synchronized
    fun create(context: PlatformContext): ImageLoader {
        imageLoader?.let { return it }
        val cacheDir = File(XdgUtils.getXdgCacheHome(), "metrolist/image_cache").also { check(it.mkdirs() || it.isDirectory) }

        return build(context, cacheDir).also { imageLoader = it }
    }

    internal fun build(
        context: PlatformContext,
        cacheDir: File,
    ): ImageLoader {
        lateinit var loader: ImageLoader
        loader =
            ImageLoader
                .Builder(context)
                .components {
                    // Custom covers keep absolute paths; follow a moved portable directory.
                    add(Mapper<String, String> { data, _ -> PortableMode.rebase(data).takeIf { it != data } })
                    add(ArtworkSizingInterceptor { loader })
                    add(
                        OkHttpNetworkFetcherFactory(
                            concurrentRequestStrategy = { DeDupeConcurrentRequestStrategy() },
                            callFactory = {
                                sharedOkHttpClient
                                    .newBuilder()
                                    .dns(PublicArtworkDns)
                                    .addNetworkInterceptor(ArtworkResponseSizeLimitInterceptor)
                                    .build()
                            },
                        ),
                    )
                }.memoryCache {
                    MemoryCache
                        .Builder()
                        .maxSizeBytes(MEMORY_CACHE_BYTES)
                        .build()
                }.diskCache {
                    ResizableImageDiskCache(cacheDir.absolutePath.toPath(), Settings.shared.maxImageCacheSize * 1024L * 1024L)
                }.memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .build()
        return loader
    }

    @Synchronized
    fun evictArtwork(url: String?) {
        imageLoader?.evictArtworkCache(url)
    }

    @Synchronized
    fun clearCache() {
        imageLoader?.memoryCache?.clear()
        imageLoader?.diskCache?.clear()
    }

    @Synchronized
    fun release() {
        imageLoader?.shutdown()
        imageLoader?.diskCache?.shutdown()
        imageLoader = null
    }
}
