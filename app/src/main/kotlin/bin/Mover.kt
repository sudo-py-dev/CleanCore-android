package com.cleancore.app.bin

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE

/**
 * Moves a file or a whole folder. Mostly that is only a new name. Android refuses it between the folders of apps in
 * `Android/media`, where chats keep their photos, and the rest of the storage. Then each file is copied, the copy is
 * looked at, and only then the first one goes. So every file is always whole in one of two places.
 */
open class Mover(
    private val rename: (from: File, to: File) -> Unit = { from, to ->
        Files.move(from.toPath(), to.toPath(), ATOMIC_MOVE)
    },
) {
    @Throws(IOException::class)
    open fun move(
        from: File,
        to: File,
    ) {
        if (to.exists()) throw IOException("Its place is taken")
        makeFolder(to.parentFile)
        try {
            rename(from, to)
        } catch (_: IOException) {
            copyAndDelete(from, to)
        } catch (_: SecurityException) {
            copyAndDelete(from, to)
        }
    }

    private fun copyAndDelete(
        from: File,
        to: File,
    ) {
        val all = from.walkTopDown().map { it to if (it == from) to else File(to, it.relativeTo(from).path) }.toList()
        val (folders, files) = all.partition { (old, _) -> old.isDirectory }
        try {
            folders.forEach { (_, new) -> makeFolder(new) }
            files.forEach { (old, new) -> copy(old, new) }
        } catch (e: IOException) {
            to.deleteRecursively() // nothing has left its place yet
            throw e
        }
        // What stays has no copy, so nothing is there twice
        val stuck = files.filterNot { (old, _) -> old.delete() }.onEach { (_, new) -> new.delete() }
        if (stuck.isNotEmpty()) throw IOException("${stuck.size} stay")
        folders.asReversed().forEach { (old, _) -> old.delete() }
    }

    /** Under another name until it is whole, so a half file is never taken for a real one. */
    private fun copy(
        from: File,
        to: File,
    ) {
        val half = File(to.parentFile, "$HALF${to.name}".take(LONGEST) + ".tmp")
        try {
            val changed = from.lastModified()
            FileOutputStream(half).use { out ->
                from.inputStream().use { it.copyTo(out) }
                out.fd.sync()
            }
            if (half.length() != from.length()) throw IOException("The copy is not whole")
            half.setLastModified(changed)
            rename(half, to)
        } finally {
            half.delete()
        }
    }

    companion object {
        const val HALF = ".half-"

        /** Letters of a name, so that it still fits when each one needs several bytes. */
        private const val LONGEST = 60
    }
}

@Throws(IOException::class)
private fun makeFolder(folder: File?) {
    if (folder != null && !folder.isDirectory && !folder.mkdirs()) throw IOException("No folder")
}
