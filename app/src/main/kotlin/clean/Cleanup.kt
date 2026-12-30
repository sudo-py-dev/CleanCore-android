package com.cleancore.app.clean

import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Kind
import com.cleancore.app.scan.Progress
import com.cleancore.app.scan.ScanResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the app does now. It is one thing at a time, so nothing can be scanned and cleaned together. */
sealed interface Stage {
    data object Ready : Stage

    data class Scanning(
        val progress: Progress = Progress(),
        val isStopping: Boolean = false,
    ) : Stage

    /** [isWhole] is false when the person stopped the scan. */
    data class Found(
        val isWhole: Boolean,
    ) : Stage

    data class Cleaning(
        val done: Int,
        val total: Int,
        val isStopping: Boolean = false,
        /** Only this type goes, and its list stays open. */
        val kind: Kind? = null,
    ) : Stage

    data class Done(
        val report: Report,
    ) : Stage

    /** Something went wrong that nobody thought of. Nothing was deleted by it. */
    data object Failed : Stage
}

data class CleanupState(
    val stage: Stage = Stage.Ready,
    val found: List<Finding> = emptyList(),
    val ticked: Set<String> = emptySet(),
    /** What just went to the bin from one type. It can be undone. */
    val moved: Report? = null,
) {
    val chosen get() = found.filter { it.id in ticked }
}

/** Pressing again can help with these. */
private val STAYS_IN_LIST = setOf(Problem.KEPT, Problem.CACHE)

/** A scan and what comes after it. It belongs to the app, not to a screen, so it goes on when a screen is gone. */
class Cleanup(
    private val scope: CoroutineScope,
    private val scan: suspend (isStopped: () -> Boolean, tell: (Progress) -> Unit) -> ScanResult,
    private val cleaner: Cleaner,
    /** False for what cannot go now, because a switch is off. It is shown and not ticked. */
    private val isReady: (Group) -> Boolean = { true },
    private val onError: (action: String, error: Throwable) -> Unit = { _, _ -> },
) {
    private val now = MutableStateFlow(CleanupState())
    val state = now.asStateFlow()

    fun startScan() {
        if (isBusy()) return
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
            now.value = CleanupState(Stage.Found(result.isWhole), result.found.sortedByDescending { it.size }, safe)
        }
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
        now.value = before.copy(stage = Stage.Cleaning(0, chosen.size, kind = kind), moved = null)
        launch("clean") {
            val report =
                cleaner.clean(chosen) { done ->
                    val stage = now.value.stage as? Stage.Cleaning
                    now.update { it.copy(stage = Stage.Cleaning(done, chosen.size, stage?.isStopping ?: false, kind)) }
                    stage?.isStopping == false
                }
            now.update { it.after(report, if (kind == null) Stage.Done(report) else found) }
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
        return CleanupState(next, left, ticked - tried, report.takeIf { next is Stage.Found })
    }

    /** Brings back what just went to the bin. */
    fun undo() {
        val report = now.value.moved ?: return
        now.update { it.copy(moved = null) }
        launch("undo") {
            val back = cleaner.undo(report)
            now.update { it.copy(found = (it.found + back).sortedByDescending { one -> one.size }) }
        }
    }

    fun forgetMoved() = now.update { it.copy(moved = null) }

    /** Never offered again: this folder and all in it. */
    fun leaveOut(isIn: (Finding) -> Boolean) =
        now.update { state ->
            val left = state.found.filterNot(isIn)
            state.copy(found = left, ticked = state.ticked intersect left.mapTo(HashSet()) { it.id })
        }

    /** Back to the first screen. Work that runs goes on. */
    fun close() {
        if (!isBusy()) now.value = CleanupState()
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
