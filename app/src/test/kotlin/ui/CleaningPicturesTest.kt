package com.cleancore.app.ui

import androidx.compose.ui.res.stringResource
import com.cleancore.app.R
import com.cleancore.app.Storage.Companion.NOW
import com.cleancore.app.clean.CleaningScreen
import com.cleancore.app.clean.CleanupState
import com.cleancore.app.clean.DoneActions
import com.cleancore.app.clean.DoneScreen
import com.cleancore.app.clean.Problem
import com.cleancore.app.clean.Report
import com.cleancore.app.clean.Stage
import com.cleancore.app.result.FileSheet
import com.cleancore.app.result.GroupActions
import com.cleancore.app.result.GroupScreen
import com.cleancore.app.result.ResultActions
import com.cleancore.app.result.ResultScreen
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Progress
import com.cleancore.app.scan.ScanScreen
import com.cleancore.app.storage.BinSum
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
    private val bin = BinSum(3_100_000_000, NOW + 400_000_000)

    private fun storage(
        name: String,
        state: StorageState,
    ) = draw(name) { StorageScreen(state, StorageActions()) }

    @Test fun storage() = storage("1-storage", StorageState(Samples.used, bin = bin))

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

    @Test fun result() = draw("3-result") { ResultScreen(Samples.result, Samples.used, true, ResultActions()) }

    @Test fun nothingFound() =
        draw("3-result-nothing") {
            ResultScreen(CleanupState(Stage.Found(true)), Samples.used, true, ResultActions())
        }

    @Test fun oneGroup() {
        val moved = Report(found.filter { it.group == Group.OLD }.take(2), batch = NOW)
        draw("4-group") {
            GroupScreen(Group.OLD, Samples.result.copy(moved = moved), GroupActions(), Samples.picture)
        }
    }

    @Test fun temp() = draw("4-group-temp") { GroupScreen(Group.TEMP, Samples.result, GroupActions(), Samples.picture) }

    @Test fun copies() =
        draw(
            "4-group-copies",
        ) { GroupScreen(Group.COPIES, Samples.result, GroupActions(), Samples.picture) }

    @Test fun oneFile() =
        draw("4-file") {
            FileSheet(found.first(), stringResource(R.string.why_big), Samples.picture, { false }, {}, {})
        }

    @Test fun cleaning() = draw("5-cleaning") { CleaningScreen(Samples.used, Stage.Cleaning(14, 52), groups = 4) {} }

    @Test fun done() =
        draw("6-done") {
            val report = Report(found.take(7), listOf(found[8] to Problem.CHANGED, found[9] to Problem.REFUSED), NOW)
            DoneScreen(report, Samples.used, hasRest = true, isEmptied = false, DoneActions())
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
