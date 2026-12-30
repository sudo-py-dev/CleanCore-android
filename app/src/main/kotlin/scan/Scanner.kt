package com.cleancore.app.scan

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** How far the scan is. [now] is the folder it looks at, or null while it compares files. */
data class Progress(
    val files: Int = 0,
    val now: String? = null,
    val found: List<Finding> = emptyList(),
)

/** Nobody can read the names of folders faster. */
private const val TELL_MS = 100L

data class ScanResult(
    val found: List<Finding>,
    val isWhole: Boolean,
    /** For the AI, which needs more time than the scan. */
    val photos: Photos = Photos(),
)

/** What one scan needs to know about this phone and this person. It is read again for each scan. */
class ScanWishes(
    val roots: List<String>,
    val installed: Set<String>,
    val leaveAlone: Set<String>,
    val months: Int,
    val rules: Rules,
)

/** One scan for all kinds of junk: it looks through the storage once, and then each finder takes what it knows. */
class Scanner(
    private val io: CoroutineDispatcher,
    private val prints: Prints,
    private val now: () -> Long,
    private val readInstaller: (path: String) -> InstallerState,
    /** What is not in the files, such as apps. */
    private val more: (ScanWishes, Age) -> List<Finder> = { _, _ -> emptyList() },
    private val wishes: () -> ScanWishes,
) {
    suspend fun scan(
        isStopped: () -> Boolean,
        tell: (Progress) -> Unit,
    ): ScanResult =
        withContext(io) {
            val time = now()
            val asked = wishes()
            val seen = walk(asked, isStopped, tell)
            val guard = Guard(seen, time)
            val owners = Owners(asked.installed, asked.rules.folders)
            val age = Age(time, asked.months)
            // Whole folders first. After them, a folder that holds a finding is not offered whole
            val finders =
                listOf(
                    LeftFinder(owners),
                    OldFolderFinder(owners, age),
                    TempFinder(owners, time),
                    InstallerFinder(owners, readInstaller),
                    CopyFinder(owners, prints, io),
                    KnownFinder(asked.rules, owners, time),
                    OldFinder(owners, age),
                ) + more(asked, age)
            prints.load()
            val start = seen to emptyList<Finding>()
            val (rest, found) =
                finders.fold(start) { (rest, before), finder ->
                    // After a stop the big files are still worth a look, but reading all of them is not
                    if (isStopped() && finder is CopyFinder) return@fold rest to before
                    val more = finder.find(rest).filter(guard::mayOffer)
                    val all = before + more
                    tell(Progress(seen.files.size, found = all))
                    rest.without(more) to all
                }
            prints.save()
            ScanResult(found, !isStopped(), Photos(photosIn(rest, owners, time), guard::mayOffer))
        }

    private suspend fun walk(
        asked: ScanWishes,
        isStopped: () -> Boolean,
        tell: (Progress) -> Unit,
    ): Seen {
        val own = asked.roots.mapTo(HashSet()) { "$it/$OWN_FOLDER" }
        val leftOut = own + asked.leaveAlone
        var told = 0L // why: only so the screen is not drawn again for each folder
        return Walk(asked.roots, { it.path in leftOut }) { files, place ->
            val time = now()
            if (time - told !in 0 until TELL_MS) {
                tell(Progress(files, place.inside))
                told = time
            }
            !isStopped()
        }.look()
    }

    companion object {
        /** The bin is in here. */
        const val OWN_FOLDER = ".CleanCore"
    }
}
