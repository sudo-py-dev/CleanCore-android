package com.cleancore.app.photos

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import com.cleancore.app.scan.FileSeen
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Photos
import com.cleancore.app.scan.Remembered
import com.cleancore.app.scan.Why
import com.cleancore.app.scan.asFinding
import com.cleancore.app.scan.keyFor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** So many photos are read side by side, which is the slow part. Then the model is asked one by one. */
private const val AT_A_TIME = 8

/** The number goes up with a new model, so each photo is looked at again. */
private const val KEY = "look2"
private const val FINE = "-"

private const val LISTED_EACH = 64

/** How far it is. [found] is all until now, or null when that was not sorted again. */
data class PhotoSteps(
    val done: Int,
    val total: Int,
    val found: List<Finding>?,
)

/** Looks at photos on the phone, each only once. Nothing is chosen or deleted here. */
class PhotoLook(
    private val io: CoroutineDispatcher,
    private val memory: Remembered,
    private val read: (path: String) -> Bitmap? = ::readSmall,
    private val eye: () -> Eye,
) {
    suspend fun look(
        photos: Photos,
        tell: (PhotoSteps) -> Unit,
    ) = withContext(io) {
        memory.load()
        val known = LinkedHashMap<FileSeen, Look>()
        photos.files.forEach { file -> memory[file.keyFor(KEY)]?.let(::lookOf)?.let { known[file] = it } }
        val new = photos.files.filter { it !in known }
        val total = photos.files.size
        val before = total - new.size
        val steps = { done: Int ->
            // Sorting all of them each time would take longer than looking
            val isTime = done % LISTED_EACH == 0 || done == new.size
            PhotoSteps(before + done, total, if (isTime) findings(photos, known) else null)
        }
        tell(steps(0))
        try {
            if (new.isNotEmpty()) eye().use { eye -> lookAt(new, eye, known) { done -> tell(steps(done)) } }
            memory.save()
        } catch (e: Throwable) {
            memory.save(isWhole = false) // why: also after a stop or an error, what was seen is seen
            throw e
        }
    }

    private suspend fun lookAt(
        new: List<FileSeen>,
        eye: Eye,
        known: MutableMap<FileSeen, Look>,
        tell: (done: Int) -> Unit,
    ) = new.chunked(AT_A_TIME).fold(0) { done, some ->
        val pictures = coroutineScope { some.map { async { read(it.place.path) } }.awaitAll() }
        // One that cannot be opened is never called junk, and is tried again next time
        some.zip(pictures).forEachIndexed { i, (file, picture) ->
            picture?.let(eye::look)?.let { look ->
                memory[file.keyFor(KEY)] = look.asText()
                known[file] = look
            }
            tell(done + i + 1)
        }
        done + some.size
    }

    /** Of photos that look alike the best one stays, whatever else is on it. */
    private fun findings(
        photos: Photos,
        known: Map<FileSeen, Look>,
    ): List<Finding> {
        val better = similar(known.toList())
        val best = better.values.toSet()
        return known
            .mapNotNull { (file, look) ->
                val why = if (file in better) Why.SIMILAR else look.why ?: screenshotOf(file)
                why?.takeIf { file !in best }?.let { file.asFinding(Group.PHOTOS, it, stays = better[file]) }
            }.filter(photos.mayOffer)
    }
}

/** Phones put them in a folder of their own, so nobody has to guess. */
private fun screenshotOf(file: FileSeen): Why? =
    Why.SCREENSHOT.takeIf { file.place.folders.any { it == "screenshots" } || file.place.name.startsWith("Screenshot") }

private fun Look.asText() = "${why?.name ?: FINE} $sharpness $shape"

/** Null when the line is broken. Then the photo is looked at again. */
internal fun lookOf(text: String): Look? {
    val parts = text.split(' ')
    val why = Why.entries.find { it.name == parts[0] }
    val sharpness = parts.getOrNull(1)?.toFloatOrNull()
    val shape = parts.getOrNull(2)?.toLongOrNull()
    return if (sharpness == null ||
        shape == null ||
        (why == null && parts[0] != FINE)
    ) {
        null
    } else {
        Look(why, sharpness, shape)
    }
}

/** Small, because the model wants it so and because a small one is read quickly. Null when it cannot be opened. */
private fun readSmall(path: String): Bitmap? =
    try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(File(path))) { decoder, _, _ ->
            decoder.setTargetSize(LOOK_PX, LOOK_PX)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } catch (_: IOException) {
        null
    } catch (_: RuntimeException) {
        null // Android's readers throw all kinds of it for a broken file
    }
