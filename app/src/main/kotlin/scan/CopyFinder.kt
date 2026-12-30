package com.cleancore.app.scan

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** Smaller ones are signs and small parts of apps. They free nothing. */
private const val SMALLEST = 10_000L

/**
 * Files that are the same, byte for byte. Only files of the same size are read, and only those with the same start
 * are read to the end. One of each stays, and it is written into the finding, so it is looked at again before a copy goes.
 */
class CopyFinder(
    private val owners: Owners,
    private val prints: Prints,
    private val io: CoroutineDispatcher,
) : Finder {
    override suspend fun find(seen: Seen): List<Finding> {
        val sameSize =
            seen.files
                .filter(::isLookedAt)
                .groupBy { it.size }
                .values
                .filter { it.size > 1 }
        val sameStart = sameSize.flatten().sameBy(prints::start)
        return sameStart.flatten().sameBy(prints::whole).flatMap(::copies)
    }

    private fun isLookedAt(file: FileSeen) =
        file.size >= SMALLEST &&
            !isHidden(file.place) &&
            !Chats.isBackup(file.place) &&
            (Chats.isMedia(file.place) || !owners.isInstalled(file.place))

    /** Several at a time, as many as [io] allows. A file that cannot be read is never a copy. */
    private suspend fun List<FileSeen>.sameBy(print: suspend (FileSeen) -> String?): List<List<FileSeen>> =
        coroutineScope {
            map { file -> async(io) { print(file)?.let { "${file.size} $it" to file } } }
                .awaitAll()
                .filterNotNull()
                .groupBy({ it.first }, { it.second })
                .values
                .filter { it.size > 1 }
        }

    private fun copies(same: List<FileSeen>): List<Finding> {
        val sorted =
            same.sortedWith(
                compareBy({
                    rank(it.place)
                }, { it.changed }, { it.place.inside.length }, { it.place.path }),
            )
        val stays = sorted.first()
        return sorted.drop(1).map {
            it.asFinding(Group.COPIES, if (Chats.isMedia(it.place)) Why.CHAT_COPY else Why.COPY, stays)
        }
    }

    /** The lower, the more it is at home there: the gallery first, then the person's folders, a chat last. */
    private fun rank(place: Place): Int =
        when {
            Chats.isMedia(place) -> if ("sent" in place.folders) 6 else 5
            place.key.startsWith("dcim/camera/") -> 0
            place.folders.firstOrNull() in setOf("dcim", "pictures", "movies", "music", "recordings") -> 1
            place.folders.firstOrNull() == "documents" -> 2
            place.folders.firstOrNull() == "download" -> 4
            else -> 3
        }
}
