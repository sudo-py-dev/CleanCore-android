package com.cleancore.app.shrink

import android.os.StatFs
import com.cleancore.app.bin.Bin
import com.cleancore.app.bin.Mover
import com.cleancore.app.scan.FileSeen
import com.cleancore.app.scan.Place
import com.cleancore.app.scan.Scanner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** The way of one video to a smaller one. */
sealed interface Shrink {
    data object Reading : Shrink

    data class Ask(
        val before: Long,
        val after: Long,
    ) : Shrink

    data class Working(
        val percent: Int,
    ) : Shrink

    data class Done(
        val before: Long,
        val after: Long,
    ) : Shrink

    /** The original stays as it is. [needs] is the free space that is missing, if that is the reason. */
    data class No(
        val why: WhyNot,
        val needs: Long = 0,
    ) : Shrink
}

enum class WhyNot { NOT_WORTH_IT, NO_SPACE, FAILED }

/** Writes a smaller copy of a video. It throws when it cannot. */
fun interface VideoMaker {
    @Throws(IOException::class)
    suspend fun make(
        from: String,
        video: Video,
        to: File,
        tell: (percent: Int) -> Unit,
    )
}

/**
 * Makes one video smaller. The new one is written beside the bin and checked there. Only when it is good and at least
 * 20% smaller does the original go to the bin, and the new one takes its place.
 */
class Shrinker(
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    private val bin: Bin,
    private val maker: VideoMaker,
    private val read: (path: String) -> Video? = ::readVideo,
    private val freeIn: (root: String) -> Long = { StatFs(it).availableBytes },
    private val onDone: (old: Place, new: Place) -> Unit = { _, _ -> },
    private val onError: (Throwable) -> Unit = {},
) {
    private val now = MutableStateFlow<Shrink?>(null)
    val state = now.asStateFlow()
    private var job: Job? = null // why: Stop ends it
    private var asked: FileSeen? = null // why: the video of the open question

    /** Looks how much it would save, and changes nothing. */
    fun ask(file: FileSeen) {
        asked = file
        run {
            now.value = Shrink.Reading
            val video = withContext(io) { read(file.place.path) }
            now.value =
                when {
                    video == null -> Shrink.No(WhyNot.FAILED)
                    !video.isWorthIt -> Shrink.No(WhyNot.NOT_WORTH_IT)
                    else -> Shrink.Ask(video.size, video.newSize)
                }
        }
    }

    fun start() {
        val file = asked ?: return
        run {
            now.value = Shrink.Working(0)
            now.value = withContext(io) { shrink(file) }
        }
    }

    fun close() {
        job?.cancel()
        now.value = null
    }

    private suspend fun shrink(file: FileSeen): Shrink {
        val place = file.place
        val old = read(place.path) ?: return Shrink.No(WhyNot.FAILED)
        val missing = old.newSize * 5 / 4 + SPARE - freeIn(place.root)
        if (missing > 0) return Shrink.No(WhyNot.NO_SPACE, missing)
        val half = File(place.root, "${Scanner.OWN_FOLDER}/smaller.mp4")
        try {
            half.parentFile?.mkdirs()
            maker.make(place.path, old, half) { percent ->
                if (now.value is Shrink.Working) {
                    now.value =
                        Shrink.Working(percent)
                }
            }
            val new = read(half.path)
            return when {
                new == null || !isWhole(old, new) -> Shrink.No(WhyNot.FAILED)
                new.size > old.size * Video.MOST_LEFT -> Shrink.No(WhyNot.NOT_WORTH_IT)
                !isSame(file) -> Shrink.No(WhyNot.FAILED)
                else -> change(file, half).let { Shrink.Done(old.size, new.size) }
            }
        } finally {
            half.delete()
        }
    }

    private fun isWhole(
        old: Video,
        new: Video,
    ) = new.lengthMs >= old.lengthMs - MISSING_MS && (new.hasSound || !old.hasSound)

    private fun isSame(file: FileSeen) =
        File(file.place.path).let { it.length() == file.size && it.lastModified() == file.changed }

    /** The original is in the bin before the new one has its name. If that fails, the original comes back. */
    private fun change(
        file: FileSeen,
        half: File,
    ) {
        val batch = bin.newBatch()
        bin.put(file.place, batch)
        val mp4 = file.place.copy(inside = file.place.inside.substringBeforeLast('.') + ".mp4")
        try {
            val home = bin.freeHome(mp4)
            Mover().move(half, File(home.path))
            File(home.path).setLastModified(file.changed) // so it stays at its day in the gallery
            onDone(file.place, home)
        } catch (e: IOException) {
            bin.files().filter { it.batch == batch }.forEach(bin::putBack)
            throw e
        }
    }

    private fun run(work: suspend () -> Unit) {
        job?.cancel()
        job =
            scope.launch {
                try {
                    work()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    onError(e) // why: whatever a video does to Android, the original is still there
                    now.value = Shrink.No(WhyNot.FAILED)
                }
            }
    }

    private companion object {
        const val SPARE = 100_000_000L
        const val MISSING_MS = 1_000L
    }
}
