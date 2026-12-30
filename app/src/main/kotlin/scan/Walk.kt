package com.cleancore.app.scan

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.attribute.BasicFileAttributes

/** Deeper than any real folder. It ends a circle of links. */
private const val DEEPEST = 60

/**
 * Reads every folder once. A folder is read as one piece, so after a stop all that is known is still true.
 * [isLeftOut]: neither this folder nor anything in it is touched, and the folder above it is never offered whole.
 */
class Walk(
    private val roots: List<String>,
    private val isLeftOut: (Place) -> Boolean,
    private val goOn: (files: Int, now: Place) -> Boolean,
) {
    private val files = ArrayList<FileSeen>()
    private val folders = ArrayList<FolderSeen>()

    suspend fun look(): Seen {
        roots.forEach { look(Place(it, ""), File(it), 0) }
        return Seen(files, folders)
    }

    /** All that is in the first root, as one folder. Null when it is gone or not all of it can be seen. */
    suspend fun top(): FolderSeen? = look(Place(roots.first(), ""), File(roots.first()), 0)

    /** Null when not all of it was seen. */
    private suspend fun look(
        place: Place,
        folder: File,
        depth: Int,
    ): FolderSeen? {
        currentCoroutineContext().ensureActive()
        if (depth > DEEPEST || !goOn(files.size, place)) return null
        val names = folder.list() ?: return null
        val children = names.map { it to attributes(File(folder, it)) }
        val seen =
            children.filter { it.second?.isRegularFile == true }.map { (name, about) ->
                FileSeen(place.child(name), about?.size() ?: 0, about?.lastModifiedTime()?.toMillis() ?: 0)
            }
        files += seen
        val inner =
            children.filter { it.second?.isDirectory == true }.map { (name, _) ->
                val child = place.child(name)
                if (isLeftOut(child)) null else look(child, File(folder, name), depth + 1)
            }
        val isWhole = children.none { it.second == null } && inner.none { it == null }
        if (!isWhole) return null
        val below = inner.filterNotNull()
        return FolderSeen(
            place,
            seen.size + below.sumOf { it.files },
            seen.sumOf { it.size } + below.sumOf { it.size },
            maxOf(folder.lastModified(), seen.maxOfOrNull { it.changed } ?: 0, below.maxOfOrNull { it.changed } ?: 0),
        ).also { if (place.inside.isNotEmpty()) folders += it }
    }
}

fun Place.child(name: String) = Place(root, if (inside.isEmpty()) name else "$inside/$name")

/** Size, time and kind with one question to Android, because each question is slow. Null: it is gone or closed. */
fun attributes(file: File): BasicFileAttributes? =
    try {
        Files.readAttributes(file.toPath(), BasicFileAttributes::class.java, LinkOption.NOFOLLOW_LINKS)
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    }
