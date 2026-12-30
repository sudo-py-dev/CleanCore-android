package com.cleancore.app.scan

import java.util.Locale

/** A file or folder in the storage. [root] is the inner storage or a memory card, [inside] the way from there. */
data class Place(
    val root: String,
    val inside: String,
) {
    val path get() = "$root/$inside"
    val name get() = inside.substringAfterLast('/')

    /** Where it is, without its own name. Empty at the top. */
    val folder get() = inside.substringBeforeLast('/', "")

    /** Android's storage does not care about capital letters, so every comparison uses this one. */
    val key = inside.lowercase(Locale.ROOT)
    val ending get() = key.substringAfterLast('/').substringAfterLast('.', "")

    /** The names of all folders above it. */
    val folders get() = key.split('/').dropLast(1)
}

private const val APPS = "app"
private const val CACHES = "cache"

/** An app is not a file, but it can be chosen and go like one. */
fun appPlace(id: String) = Place(APPS, id)

/** The cache of an app can go alone, so it has a place of its own. */
fun cachePlace(id: String) = Place(CACHES, id)

val Place.isApp get() = root == APPS || root == CACHES

/** The app of a finding's id. Null when it is a file: those start with a slash. */
fun appOf(id: String): String? = id.substringAfter('/').takeIf { id.startsWith("$APPS/") || id.startsWith("$CACHES/") }

/** A file as it was when the scan saw it. */
data class FileSeen(
    val place: Place,
    val size: Long,
    val changed: Long,
)

/** A folder that was looked through to its end. A part that was left out: then it is not here. */
data class FolderSeen(
    val place: Place,
    val files: Int,
    val size: Long,
    /** The newest change of anything in it. */
    val changed: Long,
)

/** All that the scan saw and that nobody has claimed yet. */
class Seen(
    val files: List<FileSeen> = emptyList(),
    val folders: List<FolderSeen> = emptyList(),
) {
    /**
     * One file is in one group only. The copy that stays is out too, so no other group can take it. And a folder that
     * holds any of these is not offered whole any more.
     */
    fun without(found: List<Finding>): Seen {
        if (found.isEmpty()) return this
        val taken = found.filter { !it.isFolder }.mapTo(HashSet()) { it.place }
        found.mapNotNullTo(taken) { it.stays?.place }
        val takenFolders = found.filter { it.isFolder }.mapTo(HashSet()) { it.place.path }
        val isTaken = { place: Place -> place in taken || place.isIn(takenFolders) }
        val holders = (taken.map { it.path } + takenFolders).flatMapTo(HashSet()) { above(it) }
        return Seen(
            files.filterNot { isTaken(it.place) },
            folders.filterNot { isTaken(it.place) || it.place.path in holders },
        )
    }
}

/** True when it is one of these folders, or anywhere in one. */
fun Place.isIn(folders: Set<String>): Boolean =
    folders.isNotEmpty() && (path in folders || above(path).any { it in folders })

/** All folders above it, up to the top. */
private fun above(path: String): Sequence<String> =
    generateSequence(path) { it.substringBeforeLast('/', "").ifEmpty { null } }.drop(1)
