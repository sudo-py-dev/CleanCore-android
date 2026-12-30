package com.cleancore.app.scan

import java.util.concurrent.TimeUnit

private const val MB = 1_000_000L

/** Before this, a time is not true: the clock of the phone or camera was not set. */
private const val FIRST_TRUE_TIME = 1_199_145_600_000 // 2008

/** What "old" means: not changed since the time that the person chose. */
class Age(
    val now: Long,
    months: Int,
) {
    private val longAgo = now - TimeUnit.DAYS.toMillis(months * 30L)

    fun isOld(changed: Long) = changed in FIRST_TRUE_TIME..<longAgo
}

/** A folder at the top that no app and no phone needs, and where nothing was changed for long. */
class OldFolderFinder(
    private val owners: Owners,
    private val age: Age,
) : Finder {
    override suspend fun find(seen: Seen): List<Finding> =
        seen.folders.filter(::isForgotten).map { it.asFinding(Group.OLD, Why.OLD_FOLDER) }

    private fun isForgotten(folder: FolderSeen) =
        folder.place.folder.isEmpty() &&
            folder.size >= MB &&
            age.isOld(folder.changed) &&
            !isHidden(folder.place) &&
            folder.place.key !in Kinds.standard &&
            owners.of(folder.place) == Owner.Unknown
}

/** What is big, or was not changed for long. Only the person knows if it can go. */
class OldFinder(
    private val owners: Owners,
    private val age: Age,
) : Finder {
    private val monthAgo = age.now - TimeUnit.DAYS.toMillis(30)

    override suspend fun find(seen: Seen): List<Finding> {
        val sizes = seen.folders.associate { it.place.copy(inside = it.place.key).path to it.size }
        return seen.files.mapNotNull { file -> why(file, sizes)?.let { file.asFinding(Group.OLD, it) } }
    }

    private fun why(
        file: FileSeen,
        folders: Map<String, Long>,
    ): Why? {
        val place = file.place
        val isChat = Chats.isMedia(place)
        return when {
            isTrash(place) -> Why.TRASH
            Chats.isBackup(place) -> Why.OLD_BACKUP.takeIf { Chats.isDated(place) }
            isHidden(place) || (!isChat && owners.isInstalled(place)) -> null
            isUnpacked(file, folders) -> Why.UNPACKED
            isChat && age.isOld(file.changed) && file.size >= MB / 10 -> Why.CHAT_MEDIA
            place.folders.firstOrNull() == "download" && age.isOld(file.changed) && file.size >= MB -> Why.OLD_DOWNLOAD
            file.size >= 100 * MB && file.changed < monthAgo -> Why.BIG
            else -> null
        }
    }

    private fun isTrash(place: Place) =
        place.key.substringAfterLast('/').startsWith(".trashed-") || place.folders.any { it in TRASH }

    /** `trip.zip` beside a folder `trip` that holds as much as it. */
    private fun isUnpacked(
        file: FileSeen,
        folders: Map<String, Long>,
    ): Boolean {
        if (file.place.ending !in Kinds.packed || file.size < MB) return false
        val folder = file.place.copy(inside = file.place.key.substringBeforeLast('.')).path
        return (folders[folder] ?: 0) >= file.size
    }

    private companion object {
        val TRASH =
            setOf(
                ".trash",
                ".trashes",
                ".trashbin",
                ".recycle",
                ".recyclebin",
                "\$recycle.bin",
                ".globaltrash",
                "lost.dir",
            )
    }
}
