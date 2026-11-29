package com.iptvplayer.shared.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Image as SkiaImage
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.dataTaskWithURL
import platform.posix.memcpy
import kotlin.coroutines.resume

/*
 * Posters, episode pictures and channel logos on iOS, like the image loader of the Android app:
 * loaded once, scaled down to what is shown, and kept in memory (the newest ~200).
 */

private const val CACHE_SIZE = 200
// Insertion order: a used entry is put back at the end, the oldest at the front goes first.
private val cache = LinkedHashMap<String, ImageBitmap>()
private val cacheLock = platform.Foundation.NSRecursiveLock()

private fun cached(key: String): ImageBitmap? {
    cacheLock.lock()
    try {
        val image = cache.remove(key) ?: return null
        cache[key] = image
        return image
    } finally { cacheLock.unlock() }
}

private fun storeImage(key: String, image: ImageBitmap) {
    cacheLock.lock()
    try {
        cache.remove(key)
        cache[key] = image
        while (cache.size > CACHE_SIZE) cache.remove(cache.keys.first())
    } finally { cacheLock.unlock() }
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    val bytes = ByteArray(size)
    if (size > 0) bytes.usePinned { memcpy(it.addressOf(0), this.bytes, length) }
    return bytes
}

private suspend fun download(address: String): ByteArray? {
    val url = NSURL.URLWithString(address) ?: return null
    if (url.scheme != "http" && url.scheme != "https") return null
    return suspendCancellableCoroutine { continuation ->
        val task = NSURLSession.sharedSession.dataTaskWithURL(url) { data, _, error ->
            if (continuation.isActive) continuation.resume(if (error == null) data?.toByteArray() else null)
        }
        continuation.invokeOnCancellation { task.cancel() }
        task.resume()
    }
}

/** Decodes [bytes] and scales the picture down so its longer side is at most [maxPixels]. */
private fun decode(bytes: ByteArray, maxPixels: Int): ImageBitmap? {
    val image = runCatching { SkiaImage.makeFromEncoded(bytes) }.getOrNull() ?: return null
    val longer = maxOf(image.width, image.height)
    if (maxPixels <= 0 || longer <= maxPixels) return image.toComposeImageBitmap()
    val scale = maxPixels.toFloat() / longer
    val width = (image.width * scale).toInt().coerceAtLeast(1)
    val height = (image.height * scale).toInt().coerceAtLeast(1)
    val surface = Surface.makeRasterN32Premul(width, height)
    surface.canvas.drawImageRect(image, Rect.makeWH(width.toFloat(), height.toFloat()))
    return surface.makeImageSnapshot().toComposeImageBitmap()
}

@Composable
fun IosPortalImage(address: String?, modifier: Modifier, contentScale: ContentScale = ContentScale.Crop, maxPixels: Int = 384) {
    if (address.isNullOrBlank()) return
    val key = "$maxPixels:$address"
    val image by produceState(cached(key), key) {
        if (value == null) value = withContext(Dispatchers.IO) {
            runCatching { download(address)?.let { decode(it, maxPixels) } }.getOrNull()?.also { storeImage(key, it) }
        }
    }
    image?.let { Image(it, contentDescription = null, modifier = modifier, contentScale = contentScale) }
}

/** A channel logo, the same size as in the Android app. */
@Composable
fun IosChannelLogo(address: String?, modifier: Modifier) =
    IosPortalImage(address, modifier.size(32.dp), ContentScale.Fit, maxPixels = 128)
