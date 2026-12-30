package com.cleancore.app.shrink

import android.content.Context
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Uses the video chip of the phone. H.264 and AAC, because everything can play them. */
@OptIn(UnstableApi::class)
class Media3Maker(
    private val context: Context,
) : VideoMaker {
    // why: Media3 must be used from a thread with a looper. It works on its own threads
    override suspend fun make(
        from: String,
        video: Video,
        to: File,
        tell: (percent: Int) -> Unit,
    ) = withContext(Dispatchers.Main) {
        val transformer = transformer(video.newBitrate)
        coroutineScope {
            val watcher =
                launch {
                    val holder = ProgressHolder()
                    while (isActive) {
                        delay(PROGRESS_MS)
                        val state = transformer.getProgress(holder)
                        if (state == Transformer.PROGRESS_STATE_AVAILABLE) tell(holder.progress)
                    }
                }
            transformer.export(composition(from, video), to)
            watcher.cancel()
        }
    }

    private fun transformer(bitrate: Int) =
        Transformer
            .Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .setEncoderFactory(
                DefaultEncoderFactory
                    .Builder(context)
                    // Asking for a bitrate also means that the video is never just copied
                    .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(bitrate).build())
                    .build(),
            ).build()

    private fun composition(
        from: String,
        video: Video,
    ): Composition {
        val item = MediaItem.fromUri(File(from).toUri())
        val scale =
            if (minOf(video.wide, video.high) == video.newShortSide) {
                emptyList()
            } else {
                listOf(Presentation.createForShortSide(video.newShortSide))
            }
        val edited = EditedMediaItem.Builder(item).setEffects(Effects(emptyList(), scale)).build()
        val sequence =
            if (video.hasSound) {
                EditedMediaItemSequence.withAudioAndVideoFrom(listOf(edited))
            } else {
                EditedMediaItemSequence.withVideoFrom(listOf(edited))
            }
        return Composition
            .Builder(sequence)
            .setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL)
            .build()
    }

    private suspend fun Transformer.export(
        composition: Composition,
        to: File,
    ) = suspendCancellableCoroutine { waiting ->
        addListener(
            object : Transformer.Listener {
                override fun onCompleted(
                    composition: Composition,
                    exportResult: ExportResult,
                ) = waiting.resume(Unit)

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException,
                ) = waiting.resumeWithException(IOException(exportException.errorCodeName))
            },
        )
        waiting.invokeOnCancellation { cancel() }
        start(composition, to.path)
    }

    private companion object {
        const val PROGRESS_MS = 300L
    }
}
