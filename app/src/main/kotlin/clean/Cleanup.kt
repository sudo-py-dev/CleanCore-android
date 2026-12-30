package com.cleancore.app.clean

import com.cleancore.app.photos.PhotoSteps
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Kind
import com.cleancore.app.scan.Photos
import com.cleancore.app.scan.Progress
import com.cleancore.app.scan.ScanResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.CopyOnWriteArrayList

private fun List<Finding>.bySize() = sortedByDescending { it.size }

/** Pressing again can help with these. */
private val STAYS_IN_LIST = setOf(Problem.KEPT, Problem.CACHE)

/** A scan and what comes after it. It belongs to the app, not to a screen, so it goes on when a screen is gone. */
class Cleanup(
    private val scope: CoroutineScope,
    private val scan: suspend (isStopped: () -> Boolean, tell: (Progress) -> Unit) -> ScanResult,
    private val cleaner: Cleaner,
    /** False for what cannot go now, because a switch is off. It is shown and not ticked. */
    private val isReady: (Group) -> Boolean = { true },
    private val photos: suspend (Photos, tell: (PhotoSteps) -> Unit) -> Unit = { _, _ -> },
    /** Files went, or came back. */
    private val onChange: () -> Unit = {},
    private val onError: (action: String, error: Throwable) -> Unit = { _, _ -> },
) {
    private val now = MutableStateFlow(CleanupState())
    val state = now.asStateFlow()
    private var look: Job? = null // why: a new scan ends the old look

    /** Folders that the person left out while the look goes on. */
    private val leftOut = CopyOnWriteArrayList<(Finding) -> Boolean>()

    fun startScan() {
        if (isBusy()) return
        look?.cancel()
        leftOut.clear()
        now.value = CleanupState(Stage.Scanning())
        launch("scan") {
            val result =
                scan({ (now.value.stage as? Stage.Scanning)?.isStopping ?: true }) { progress ->
                    now.update { state ->
                        val stage = state.stage as? Stage.Scanning ?: return@update state
                        state.copy(stage = stage.copy(progress = progress))
                    }
                }
            val safe = result.found.filter { it.group.isSafe && isReady(it.group) }.mapTo(HashSet()) { it.id }
            val found = CleanupState(Stage.Found(result.isWhole), result.found.bySize(), safe)
            val photos = result.photos.files.size
            // From the first moment, so nothing says "in order" while the AI still looks
            now.value =
                if (photos == 0) found.copy(looked = Looked()) else found.copy(looking = Looking(0, photos))
            if (photos > 0) look(result.photos)
        }
    }

    /** What it finds comes to the others, and is never ticked. What is there already keeps its tick. */
    private fun look(all: Photos) {
        look =
            scope.launch {
                val shown = HashSet<String>()
                try {
                    photos(all) { steps ->
                        val new = steps.found?.filter { one -> shown.add(one.id) && leftOut.none { it(one) } }.orEmpty()
                        now.update { state ->
                            val found = if (new.isEmpty()) state.found else (state.found + new).bySize()
                            state.copy(found = found, looking = Looking(steps.done, steps.total))
                        }
                    }
                    now.update { it.copy(looked = Looked(all.files.size, it.found.count { one -> one.id in shown })) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    onError("photos", e) // why: without the AI everything else is still true
                    now.update { it.copy(looked = Looked(hasFailed = true)) }
                } finally {
                    now.update { it.copy(looking = null) }
                }
            }
    }

    fun stopLook() {
        look?.cancel()
    }

    /** What is found so far is shown, and what is done stays done. */
    fun stop() =
        now.update { state ->
            when (val stage = state.stage) {
                is Stage.Scanning -> state.copy(stage = stage.copy(isStopping = true))
                is Stage.Cleaning -> state.copy(stage = stage.copy(isStopping = true))
                else -> state
            }
        }

    fun tick(
        ids: Set<String>,
        isOn: Boolean,
    ) = now.update { it.copy(ticked = if (isOn) it.ticked + ids else it.ticked - ids) }

    /** All that is ticked, or only that of one [kind]. After one type its list is still open. */
    fun clean(kind: Kind? = null) {
        val before = now.value
        val found = before.stage as? Stage.Found ?: return
        val chosen = before.chosen.filter { kind == null || it.kind == kind }
        if (chosen.isEmpty()) return
        now.update { it.copy(stage = Stage.Cleaning(0, chosen.size, kind = kind), moved = null) }
        launch("clean") {
            val report =
                cleaner.clean(chosen) { done ->
                    val stage = now.value.stage as? Stage.Cleaning
                    now.update { it.copy(stage = Stage.Cleaning(done, chosen.size, stage?.isStopping ?: false, kind)) }
                    stage?.isStopping == false
                }
            now.update { it.after(report, if (kind == null) Stage.Done(report) else found) }
            onChange()
        }
    }

    /**
     * What went is gone from the list. What could not go is too, because pressing again would not help: it changed, it
     * was gone already, or Android keeps it. The report says so, and the next scan looks at it again.
     */
    private fun CleanupState.after(
        report: Report,
        next: Stage,
    ): CleanupState {
        val tried = (report.done + report.problems.map { it.first }).mapTo(HashSet()) { it.id }
        val kept = report.problems.filter { it.second in STAYS_IN_LIST }.mapTo(HashSet()) { it.first.id }
        val left = found.filter { it.id !in tried || it.id in kept }
        return copy(stage = next, found = left, ticked = ticked - tried, moved = report.takeIf { next is Stage.Found })
    }

    /** Brings back what just went to the bin. */
    fun undo() {
        val report = now.value.moved ?: return
        now.update { it.copy(moved = null) }
        launch("undo") {
            val back = cleaner.undo(report)
            now.update { it.copy(found = (it.found + back).bySize()) }
            onChange()
        }
    }

    fun forgetMoved() = now.update { it.copy(moved = null) }

    /** Never offered again: this folder and all in it. */
    fun leaveOut(isIn: (Finding) -> Boolean) {
        leftOut += isIn
        forgetGone(isIn)
    }

    /** The person can remove an app or a file somewhere else too. */
    fun forgetGone(isGone: (Finding) -> Boolean) {
        val gone =
            now.value.found
                .filter(isGone)
                .mapTo(HashSet()) { it.id }
        now.update { it.without(gone) }
    }

    /** Back to the first screen. Work that runs goes on. */
    fun close() {
        if (isBusy()) return
        look?.cancel()
        now.value = CleanupState()
    }

    /** Back from "done" to what is still there. */
    fun showRest() = now.update { if (it.stage is Stage.Done) it.copy(stage = Stage.Found(isWhole = true)) else it }

    private fun isBusy() = now.value.stage.let { it is Stage.Scanning || it is Stage.Cleaning }

    private fun launch(
        action: String,
        work: suspend () -> Unit,
    ) = scope.launch {
        try {
            work()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            // why: whatever it is, the app must not close, and no list may be shown as empty
            onError(action, e)
            now.value = CleanupState(Stage.Failed)
        }
    }
}
