package com.cleancore.app.scan

import java.util.concurrent.TimeUnit

/**
 * Only what no person made. These go without the bin, so every rule is narrow: a doubt means that it is not here.
 */
class TempFinder(
    private val owners: Owners,
    private val now: Long,
) : Finder {
    private val weekAgo = now - TimeUnit.DAYS.toMillis(7)

    override suspend fun find(seen: Seen): List<Finding> {
        val names = seen.files.mapTo(HashSet()) { "${it.place.root}/${it.place.key}" }
        val files = seen.files.mapNotNull { file -> why(file, names)?.let { file.asFinding(Group.TEMP, it) } }
        return files + emptyFolders(seen.folders)
    }

    private fun why(
        file: FileSeen,
        names: Set<String>,
    ): Why? {
        val place = file.place
        val name = place.key.substringAfterLast('/')
        val isQuiet = file.changed < weekAgo // nobody goes on with it
        return when {
            name == ".nomedia" -> null
            isOver(PENDING, name) || (isQuiet && place.ending in HALF) -> Why.BROKEN_DOWNLOAD
            isOver(TRASHED, name) -> Why.TEMP
            name in FROM_COMPUTERS || isShadow(place, name, names) || place.folders.any { it in COMPUTER_FOLDERS } ->
                Why.COMPUTER
            place.ending in TEMP || name.startsWith("~$") -> Why.TEMP
            place.folders.any { it in CACHES } -> Why.CACHE
            isCrash(place, name) -> Why.CRASH
            isQuiet && LOG.matches(name) && place.folders.none { it == "documents" } -> Why.LOG
            isQuiet && file.size == 0L && name.first() != '.' && place.folders.firstOrNull() == "download" ->
                Why.EMPTY_FILE
            else -> null
        }
    }

    /** `.pending-1700000000-photo.jpg`: Android writes in the name until when it may stay. */
    private fun isOver(
        kind: Regex,
        name: String,
    ) = kind
        .find(name)
        ?.groupValues
        ?.get(1)
        ?.toLongOrNull()
        ?.let { TimeUnit.SECONDS.toMillis(it) < now } ?: false

    /** A Mac puts `._photo.jpg` beside `photo.jpg`. Without that other file, it could be something else. */
    private fun isShadow(
        place: Place,
        name: String,
        names: Set<String>,
    ) = name.startsWith("._") && "${place.root}/${place.key.dropLast(name.length)}${name.drop(2)}" in names

    private fun isCrash(
        place: Place,
        name: String,
    ) = place.ending in CRASHES ||
        (CRASH_NAMES.any(name::startsWith) && (place.ending.isEmpty() || place.ending in CRASH_TEXTS)) ||
        (place.folders.any { it in CRASH_FOLDERS } && place.ending in CRASH_TEXTS)

    /** Only the highest one of several in each other. */
    private fun emptyFolders(folders: List<FolderSeen>): List<Finding> {
        val empty = folders.filter { it.files == 0 && it.changed < weekAgo && mayGo(it.place) }
        val paths = empty.mapTo(HashSet()) { it.place.path }
        return empty
            .filter { it.place.path.substringBeforeLast('/') !in paths }
            .map { it.asFinding(Group.TEMP, Why.EMPTY_FOLDER) }
    }

    private fun mayGo(folder: Place): Boolean {
        val top = folder.key.substringBefore('/')
        return !isHidden(folder) &&
            folder.key !in KEPT_EMPTY &&
            top != "android" &&
            top != "documents" &&
            !(folder.folder.isEmpty() && top in Kinds.standard) &&
            !owners.isInstalled(folder)
    }

    private companion object {
        val PENDING = Regex("^\\.pending-(\\d+)-")
        val TRASHED = Regex("^\\.trashed-(\\d+)-")
        val LOG = Regex(".*\\.log(\\.\\d+)?")
        val TEMP = setOf("tmp", "temp")
        val HALF = setOf("crdownload", "partial", "part", "opdownload", "!ut", "!qb", "ytdl", "aria2")
        val CACHES = setOf(".thumbnails", ".thumbs", ".thumb", ".cache", ".tmp", ".temp")
        val FROM_COMPUTERS = setOf("thumbs.db", "ehthumbs.db", "desktop.ini", ".ds_store")
        val COMPUTER_FOLDERS = setOf("__macosx", ".spotlight-v100", ".fseventsd", ".temporaryitems")
        val CRASHES = setOf("dmp", "mdmp", "stacktrace")
        val CRASH_NAMES = setOf("hs_err_pid", "tombstone_")
        val CRASH_FOLDERS = setOf("crash", "crashes", "crashlog", "crashlogs", "crash_log", "crash_logs", "tombstones")
        val CRASH_TEXTS = setOf("txt", "log", "trace", "json")

        /** The camera looks for these. */
        val KEPT_EMPTY = setOf("dcim/camera", "dcim/screenshots", "pictures/screenshots")
    }
}
