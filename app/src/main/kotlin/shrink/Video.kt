package com.cleancore.app.shrink

import android.media.MediaMetadataRetriever
import java.io.File
import java.io.IOException

/** What Android says about a video. */
data class Video(
    val size: Long,
    val lengthMs: Long,
    val wide: Int,
    val high: Int,
    val hasSound: Boolean,
) {
    private val shortSide get() = minOf(wide, high)

    /** Full HD is enough to look good on a phone and a television. */
    val newShortSide get() = minOf(shortSide, FULL_HD)

    /** Bits in a second for the picture. */
    val newBitrate: Int
        get() {
            val part = newShortSide.toDouble() / shortSide.coerceAtLeast(1)
            return (wide * part * high * part * BITS_EACH_DOT).toInt().coerceAtLeast(LEAST_BITRATE)
        }

    /** Only a guess, because a quiet picture needs less. */
    val newSize get() = (newBitrate + if (hasSound) SOUND_BITRATE else 0).toLong() * lengthMs / 8_000

    /** Little to win is not worth a worse picture. */
    val isWorthIt get() = lengthMs > 0 && shortSide > 0 && newSize < size * MOST_LEFT

    companion object {
        /** It has to be at least 20% smaller. */
        const val MOST_LEFT = 0.8
        private const val FULL_HD = 1_080
        private const val BITS_EACH_DOT = 2.2
        private const val LEAST_BITRATE = 600_000
        private const val SOUND_BITRATE = 160_000
    }
}

/** Null when it is not a video, or a broken one. */
fun readVideo(path: String): Video? =
    try {
        MediaMetadataRetriever().use { about ->
            about.setDataSource(path)

            fun number(key: Int) = about.extractMetadata(key)?.toLongOrNull() ?: 0
            val wide = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH).toInt()
            val high = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT).toInt()
            val length = number(MediaMetadataRetriever.METADATA_KEY_DURATION)
            // A picture near the end proves that all of it can be read
            val end = about.getFrameAtTime(length * 900, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            val hasSound = about.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
            if (end == null) null else Video(File(path).length(), length, wide, high, hasSound)
        }
    } catch (_: IOException) {
        null
    } catch (_: RuntimeException) {
        null // Android's reader throws all kinds of it for a broken file
    }
