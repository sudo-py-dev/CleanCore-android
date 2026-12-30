package com.cleancore.app.scan

import java.util.concurrent.TimeUnit

private val ONE_DAY = TimeUnit.DAYS.toMillis(1)

/**
 * What no rule may ever offer: keys and passwords, the newest chat backup, and what was changed in the last day.
 * Every finding goes through here, whoever found it.
 */
class Guard(
    seen: Seen,
    private val now: Long,
) {
    private val kept: List<String> = (keys(seen) + newestBackups(seen)).map { it.place.path }
    private val keptFiles = kept.toSet()

    fun mayOffer(finding: Finding): Boolean =
        finding.changed < now - ONE_DAY &&
            finding.place.path !in keptFiles &&
            (!finding.isFolder || kept.none { it.startsWith("${finding.place.path}/") })

    private fun keys(seen: Seen) =
        seen.files.filter { it.place.ending in Kinds.keys || it.place.name.lowercase() in Kinds.keyNames }

    /** All but the dated ones, and of those the newest in each folder. */
    private fun newestBackups(seen: Seen): List<FileSeen> {
        val (dated, others) = seen.files.filter { Chats.isBackup(it.place) }.partition { Chats.isDated(it.place) }
        return others + dated.groupBy { it.place.root to it.place.folder }.map { (_, all) -> all.maxBy { it.changed } }
    }
}
