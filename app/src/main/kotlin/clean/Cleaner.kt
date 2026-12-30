package com.cleancore.app.clean

import com.cleancore.app.bin.Bin
import com.cleancore.app.scan.FileSeen
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.FolderSeen
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Place
import com.cleancore.app.scan.Walk
import com.cleancore.app.scan.attributes
import com.cleancore.app.scan.isApp
import com.cleancore.app.scan.isIn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.file.Files

/** Why something is still there. */
enum class Problem {
    CHANGED,
    REFUSED,
    GONE,

    /** Android asked, and the person said no. */
    KEPT,

    /** The cache of an app did not get smaller. */
    CACHE,
}

/** What really happened. Nothing in here is a guess. */
data class Report(
    val done: List<Finding> = emptyList(),
    val problems: List<Pair<Finding, Problem>> = emptyList(),
    /** The batch in the bin, when something went there. */
    val batch: Long? = null,
) {
    val freedNow get() = done.filter { it.group.isGone }.sumOf { it.size }
    val freedLater get() = done.filterNot { it.group.isGone }.sumOf { it.size }
    val inBin get() = done.count { !it.group.isGone }
}

/** Files need nobody. Then come the questions of Android, and the cache last: its cover would hide them. */
private fun turnOf(finding: Finding) =
    when {
        !finding.place.isApp -> 0
        finding.group == Group.UNUSED -> 1
        else -> 2
    }

suspend fun seenNow(place: Place): FolderSeen? = Walk(listOf(place.path), { false }) { _, _ -> true }.top()

/**
 * Deletes, or moves to the bin. Right before each one it looks again: what is not exactly as the scan saw it stays.
 * One that fails does not stop the others.
 */
class Cleaner(
    private val bin: Bin,
    private val io: CoroutineDispatcher,
    private val apps: AppWork,
    /** A folder as it is now. Null when it is gone, or not all of it can be seen. */
    private val look: suspend (Place) -> FolderSeen? = ::seenNow,
) {
    /** [goOn] hears how many are done. False stops it before the next one. */
    suspend fun clean(
        findings: List<Finding>,
        goOn: (done: Int) -> Boolean,
    ): Report =
        withContext(io) {
            val batch = bin.newBatch()
            val done = ArrayList<Finding>()
            val problems = ArrayList<Pair<Finding, Problem>>()
            try {
                for ((number, finding) in findings.sortedBy(::turnOf).withIndex()) {
                    currentCoroutineContext().ensureActive()
                    if (!goOn(number)) break
                    if (finding.place.isApp) {
                        when (val end = apps.clean(finding)) {
                            is AppResult.Done -> done += finding.copy(size = end.size)
                            is AppResult.Stays -> problems += finding to end.problem
                            AppResult.Stop -> break
                        }
                        continue
                    }
                    val problem = cleanOne(finding, batch)
                    if (problem == null) done += finding else problems += finding to problem
                }
            } finally {
                apps.end()
            }
            Report(done, problems, batch.takeIf { done.any { !it.group.isGone } })
        }

    /** Brings back what one run moved to the bin, and gives what is back. The rest stays in the bin. */
    suspend fun undo(report: Report): List<Finding> =
        withContext(io) {
            val stuck =
                bin.files().filter { it.batch == report.batch }.filter { file ->
                    try {
                        bin.putBack(file)
                        false
                    } catch (_: IOException) {
                        true
                    }
                }
            bin.tidy()
            report.done.filter { one -> stuck.none { it.home == one.place || it.home.isIn(setOf(one.place.path)) } }
        }

    private suspend fun cleanOne(
        finding: Finding,
        batch: Long,
    ): Problem? =
        try {
            when {
                isGone(finding) -> Problem.GONE
                !isSame(finding) -> Problem.CHANGED
                !finding.group.isGone -> bin.put(finding.place, batch).let { null }
                finding.isFolder -> if (removeEmpty(File(finding.place.path))) null else Problem.REFUSED
                else -> Files.delete(File(finding.place.path).toPath()).let { null }
            }
        } catch (_: IOException) {
            Problem.REFUSED
        } catch (_: SecurityException) {
            Problem.REFUSED
        }

    private suspend fun isGone(finding: Finding) =
        // Of a folder that Android hides, only [look] knows
        attributes(File(finding.place.path)) == null && (!finding.isFolder || look(finding.place) == null)

    private suspend fun isSame(finding: Finding): Boolean {
        val stays = finding.stays
        return when {
            finding.isFolder -> isSameFolder(finding)
            stays != null && !isSame(stays) -> false // it would be the last one
            else -> isSame(FileSeen(finding.place, finding.size, finding.changed))
        }
    }

    private fun isSame(file: FileSeen): Boolean {
        val now = attributes(File(file.place.path)) ?: return false
        return now.isRegularFile && now.size() == file.size && now.lastModifiedTime().toMillis() == file.changed
    }

    private suspend fun isSameFolder(finding: Finding): Boolean {
        val now = look(finding.place) ?: return false
        return now.files == finding.files && now.size == finding.size && now.changed == finding.changed
    }

    /** `delete` refuses a folder that is not empty, so a file that came just now is safe. */
    private fun removeEmpty(folder: File): Boolean {
        folder.listFiles().orEmpty().forEach { if (it.isDirectory) removeEmpty(it) }
        return folder.delete()
    }
}
