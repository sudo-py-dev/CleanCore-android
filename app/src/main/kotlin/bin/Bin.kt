package com.cleancore.app.bin

import com.cleancore.app.scan.Place
import com.cleancore.app.scan.Scanner
import com.cleancore.app.scan.attributes
import com.cleancore.app.scan.child
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.nio.file.Files
import java.util.concurrent.TimeUnit

/** A file in the bin. [batch] is the moment when it was moved there, together with others. */
data class BinFile(
    val home: Place,
    val batch: Long,
    val size: Long,
    val changed: Long,
) {
    /** Where it is now. */
    val path get() = "${home.root}/${Bin.FOLDER}/$batch/${home.inside}"
    val goesAt get() = batch + Bin.KEEP_MS

    fun daysLeft(now: Long) = (TimeUnit.MILLISECONDS.toDays(goesAt - now - 1) + 1).coerceIn(0, Bin.KEEP_DAYS)
}

/**
 * A folder in the same storage, so moving a file there needs no space and takes a moment.
 * Each file keeps its way in there: `.CleanCore/bin/1700000000000/Download/old.zip`. So there is no list beside it that
 * could be lost, the bin is found again after the app was removed, and a stop leaves every file in one of two places.
 */
class Bin(
    private val roots: () -> List<String>,
    private val now: () -> Long,
) {
    /** A new batch. Nothing is made before the first file goes in. */
    fun newBatch(): Long {
        val taken = roots().flatMap(::batches).toSet()
        return generateSequence(now()) { it + 1 }.first { it !in taken }
    }

    /** A file or a whole folder. */
    @Throws(IOException::class)
    fun put(
        place: Place,
        batch: Long,
    ) {
        val bin = File(place.root, FOLDER)
        makeFolder(bin)
        File(bin.parentFile, ".nomedia").createNewFile() // or its photos would show in the gallery
        val target = File(bin, "$batch/${place.inside}")
        makeFolder(target.parentFile)
        Files.move(File(place.path).toPath(), target.toPath())
    }

    fun files(): List<BinFile> =
        roots()
            .flatMap { root -> batches(root).flatMap { filesIn(root, it) } }
            .sortedWith(compareByDescending<BinFile> { it.batch }.thenByDescending { it.size })

    /** Back to where it was. When another file has its name by now, it gets a new one beside it. */
    @Throws(IOException::class)
    fun putBack(file: BinFile): Place {
        val home = freeHome(file.home)
        makeFolder(File(home.path).parentFile)
        Files.move(File(file.path).toPath(), File(home.path).toPath())
        return home
    }

    /** For good. */
    @Throws(IOException::class)
    fun delete(file: BinFile) = Files.delete(File(file.path).toPath())

    /** Folders without a file are left behind when files leave. A batch with any file stays. */
    fun tidy() = roots().forEach { root -> batches(root).forEach { removeEmpty(File(root, "$FOLDER/$it")) } }

    /** What waited for 7 days. A batch from the future means that the clock was changed. It stays. */
    fun removeOld() =
        roots().forEach { root ->
            batches(root).filter { now() - it >= KEEP_MS }.forEach { File(root, "$FOLDER/$it").deleteRecursively() }
        }

    private fun batches(root: String): List<Long> = File(root, FOLDER).list().orEmpty().mapNotNull { it.toLongOrNull() }

    private fun filesIn(
        root: String,
        batch: Long,
    ): List<BinFile> {
        fun look(place: Place): List<BinFile> {
            val file = File("$root/$FOLDER/$batch/${place.inside}")
            val about = attributes(file)
            return when {
                about == null -> emptyList()
                about.isDirectory -> file.list().orEmpty().flatMap { look(place.child(it)) }
                else -> listOf(BinFile(place, batch, about.size(), about.lastModifiedTime().toMillis()))
            }
        }
        return File(root, "$FOLDER/$batch").list().orEmpty().flatMap { look(Place(root, it)) }
    }

    private fun freeHome(home: Place): Place {
        if (!File(home.path).exists()) return home
        val name = home.name
        val end = name.lastIndexOf('.').takeIf { it > 0 } ?: name.length
        val folder = if (home.folder.isEmpty()) "" else "${home.folder}/"
        return generateSequence(1) { it + 1 }
            .map { home.copy(inside = "$folder${name.take(end)} ($it)${name.drop(end)}") }
            .first { !File(it.path).exists() }
    }

    private fun makeFolder(folder: File?) {
        if (folder != null && !folder.isDirectory && !folder.mkdirs()) throw FileNotFoundException("No folder")
    }

    /** `delete` refuses a folder that is not empty, so this can never take a file. */
    private fun removeEmpty(folder: File) {
        folder
            .listFiles()
            .orEmpty()
            .filter { it.isDirectory }
            .forEach(::removeEmpty)
        folder.delete()
    }

    companion object {
        const val FOLDER = "${Scanner.OWN_FOLDER}/bin"
        const val KEEP_DAYS = 7L
        const val KEEP_MS = KEEP_DAYS * 24 * 60 * 60 * 1_000
    }
}
