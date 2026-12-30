package com.cleancore.app.ui

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.ThumbnailUtils
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.cleancore.app.scan.Kinds
import com.cleancore.app.scan.appOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Small pictures of photos and videos, and the icons of apps. The last ones are kept, so scrolling back is quick. */
class Thumbs(
    io: CoroutineDispatcher,
    private val iconOf: (id: String, px: Int) -> Bitmap? = { _, _ -> null },
) {
    private val few = io.limitedParallelism(4)
    private val kept =
        object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
            override fun sizeOf(
                key: String,
                value: Bitmap,
            ) = value.allocationByteCount
        }

    /** Null when it has no picture, is broken or is gone. The screen shows an icon. */
    suspend fun load(
        path: String,
        px: Int,
    ): ImageBitmap? {
        val app = appOf(path)
        val ending = path.substringAfterLast('.').lowercase()
        if (app == null && ending !in Kinds.pictures && ending !in Kinds.videos) return null
        val key = "$px $path"
        val picture =
            kept[key] ?: withContext(few) {
                if (app == null) read(File(path), ending in Kinds.videos, px) else iconOf(app, px)
            }
        if (picture != null) kept.put(key, picture)
        return picture?.asImageBitmap()
    }

    private fun read(
        file: File,
        isVideo: Boolean,
        px: Int,
    ): Bitmap? =
        try {
            if (isVideo) {
                ThumbnailUtils.createVideoThumbnail(file, Size(px, px), null)
            } else {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
                    val size = fitInto(info.size, px)
                    decoder.setTargetSize(size.width, size.height)
                }
            }
        } catch (_: IOException) {
            null
        } catch (_: RuntimeException) {
            null // Android's readers throw all kinds of it for a broken file
        }
}

/** The short side becomes [px]. A smaller picture keeps its size, and a very long one does not fill the memory. */
internal fun fitInto(
    size: Size,
    px: Int,
): Size {
    val short = minOf(size.width, size.height)
    val long = maxOf(size.width, size.height)
    val scale = minOf(1.0, px / short.toDouble(), 3.0 * px / long)
    return Size((size.width * scale).toInt().coerceAtLeast(1), (size.height * scale).toInt().coerceAtLeast(1))
}
