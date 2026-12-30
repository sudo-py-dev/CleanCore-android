package com.cleancore.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import com.cleancore.app.R
import com.cleancore.app.Storage.Companion.NOW
import com.cleancore.app.cache.VeilView
import com.cleancore.app.clean.CleaningScreen
import com.cleancore.app.clean.CleanupState
import com.cleancore.app.clean.DoneActions
import com.cleancore.app.clean.DoneScreen
import com.cleancore.app.clean.Looked
import com.cleancore.app.clean.Looking
import com.cleancore.app.clean.Problem
import com.cleancore.app.clean.Report
import com.cleancore.app.clean.Stage
import com.cleancore.app.result.AiLine
import com.cleancore.app.result.FileSheet
import com.cleancore.app.result.KindActions
import com.cleancore.app.result.KindScreen
import com.cleancore.app.result.ResultActions
import com.cleancore.app.result.ResultScreen
import com.cleancore.app.result.SheetActions
import com.cleancore.app.rocks.RockMemory
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Kind
import com.cleancore.app.scan.Progress
import com.cleancore.app.scan.ScanScreen
import com.cleancore.app.shrink.Shrink
import com.cleancore.app.shrink.ShrinkSheet
import com.cleancore.app.shrink.WhyNot
import com.cleancore.app.storage.StorageActions
import com.cleancore.app.storage.StorageScreen
import com.cleancore.app.storage.StorageState
import com.cleancore.app.storage.Used
import org.junit.Test

/** The way from the first screen to the end. */
class CleaningPicturesTest(
    look: Look,
) : Pictures(look) {
    private val found = Samples.found
    private val bin = 3_100_000_000L

    private fun storage(
        name: String,
        state: StorageState,
    ) = draw(name) { StorageScreen(state, StorageActions()) }

    @Test fun storage() = storage("1-storage", StorageState(Samples.used, hasAll = false, bin = bin))

    @Test fun storageWithBoth() =
        storage("1-storage-both", StorageState(Samples.used, bin = bin, toFree = 7_800_000_000, groups = 6))

    @Test fun storageAtFirst() = storage("1-storage-first", StorageState(Samples.used))

    @Test fun storageWithResult() =
        storage(
            "1-storage-result",
            StorageState(Samples.used.copy(knowsApps = false), toFree = 7_800_000_000, groups = 6),
        )

    @Test fun storageWithoutAccess() {
        val closed = Used(Samples.used.total, Samples.used.free, emptyMap(), knowsApps = false)
        storage("1-storage-no-access", StorageState(closed, hasAccess = false))
    }

    @Test fun scan() =
        draw("2-scan") {
            val now = Progress(12_840, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/Sent", found.take(4))
            ScanScreen(Samples.used, now, isStopping = false) {}
        }

    @Test fun compare() = draw("2-scan-compare") { ScanScreen(Samples.used, Progress(1, null, found), true) {} }

    @Test fun result() = draw("3-result") { ResultScreen(Samples.result, true, RockMemory(), ResultActions()) }

    @Test fun resultWithAi() {
        val state = Samples.result.copy(looking = Looking(1_240, 3_612))
        draw("3-result-ai") { ResultScreen(state, true, RockMemory(), ResultActions()) }
    }

    @Test fun nothingYet() {
        val state = Samples.result.copy(found = emptyList(), ticked = emptySet(), looking = Looking(40, 3_612))
        draw("3-result-nothing-yet") { ResultScreen(state, true, RockMemory(), ResultActions()) }
    }

    @Test fun resultAfterAi() {
        val state = Samples.result.copy(looked = Looked(3_612, 48))
        draw("3-result-ai-done") { ResultScreen(state, true, RockMemory(), ResultActions()) }
    }

    @Test fun resultWithoutAi() {
        val state = Samples.result.copy(looked = Looked(hasFailed = true))
        draw("3-result-ai-failed") { ResultScreen(state, true, RockMemory(), ResultActions()) }
    }

    /** Stopped, and only small finds of two types. */
    @Test fun fewFound() {
        val few = found.filter { it.kind == Kind.JUNK || it.kind == Kind.DOCUMENTS }
        val state = CleanupState(Stage.Found(false), few, moved = Report(found.take(2), batch = NOW))
        draw("3-result-few") { ResultScreen(state, false, RockMemory(), ResultActions()) }
    }

    @Test fun nothingFound() =
        draw("3-result-nothing") { ResultScreen(CleanupState(Stage.Found(true)), true, RockMemory(), ResultActions()) }

    private fun kind(
        name: String,
        kind: Kind,
        state: CleanupState = Samples.result,
        actions: KindActions = KindActions(),
    ) = draw(name) { KindScreen(kind, state, from = null, actions, Samples.picture) }

    @Test fun videos() = kind("4-videos", Kind.VIDEOS)

    @Test fun videosMoved() {
        val moved = Report(found.filter { it.kind == Kind.VIDEOS }.take(2), batch = NOW)
        kind("4-videos-moved", Kind.VIDEOS, CleanupState(Stage.Found(true), found - moved.done.toSet(), moved = moved))
    }

    @Test fun videosGoing() =
        kind("4-videos-going", Kind.VIDEOS, Samples.result.copy(stage = Stage.Cleaning(14, 52, kind = Kind.VIDEOS)))

    @Test fun junk() = kind("4-junk", Kind.JUNK)

    @Test fun apps() = kind("4-apps", Kind.APPS)

    @Test fun cache() = kind("4-cache", Kind.CACHE)

    @Test fun cacheIsOff() =
        kind("4-cache-off", Kind.CACHE, Samples.result.copy(ticked = emptySet()), KindActions(onAllow = {}))

    @Test fun cacheStayed() {
        val stayed = Samples.found.filter { it.kind == Kind.CACHE }.map { it to Problem.CACHE }
        kind(
            "4-cache-stayed",
            Kind.CACHE,
            CleanupState(Stage.Found(true), Samples.found, moved = Report(emptyList(), stayed)),
        )
    }

    @Test fun unused() = kind("4-unused", Kind.UNUSED)

    @Test fun otherFiles() = kind("4-other", Kind.OTHER)

    @Test fun oneFile() = draw("4-file") { FileSheet(found.first(), Samples.picture, SheetActions({ false }, {}, {})) }

    private fun shrink(
        name: String,
        state: Shrink,
    ) = draw(name) { ShrinkSheet(state, {}, {}) }

    @Test fun shrinkAsks() = shrink("4-shrink-ask", Shrink.Ask(958_000_000, 310_000_000))

    @Test fun shrinkWorks() = shrink("4-shrink-works", Shrink.Working(43))

    @Test fun shrinkIsDone() = shrink("4-shrink-done", Shrink.Done(958_000_000, 298_000_000))

    @Test fun shrinkHasNoSpace() = shrink("4-shrink-no", Shrink.No(WhyNot.NO_SPACE, 420_000_000))

    @Test fun oneCopy() =
        draw(
            "4-file-copy",
        ) { FileSheet(found.first { it.stays != null }, Samples.picture, SheetActions({ false }, {})) }

    @Test fun oneApp() =
        draw("4-file-app") {
            FileSheet(found.first { it.group == Group.UNUSED }, Samples.picture, SheetActions(onArchive = {}))
        }

    @Test fun veil() =
        draw("5-veil") {
            AndroidView({ VeilView(it) {} }, Modifier.fillMaxSize()) { it.show("Films and series") }
        }

    @Test fun cleaning() = draw("5-cleaning") { CleaningScreen(Samples.used, Stage.Cleaning(14, 52), groups = 4) {} }

    @Test fun done() =
        draw("6-done") {
            val report = Report(found.take(7), listOf(found[8] to Problem.CHANGED, found[9] to Problem.REFUSED), NOW)
            DoneScreen(report, Samples.used, hasRest = true, isEmptied = false, DoneActions()) {
                AiLine(Samples.result.copy(looking = Looking(1_240, 3_612)))
            }
        }

    @Test fun nothingWent() =
        draw("6-done-nothing") {
            val report = Report(problems = listOf(found[8] to Problem.REFUSED))
            DoneScreen(report, Samples.used, hasRest = true, isEmptied = false, DoneActions())
        }

    @Test fun failed() =
        draw("6-failed") {
            Page("CleanCore", onBack = {
            }, bottom = { MainButton(R.drawable.ic_refresh, stringResource(R.string.scan_again), {}) }) {
                Message(R.drawable.ic_error, stringResource(R.string.scan_failed), it)
            }
        }
}
