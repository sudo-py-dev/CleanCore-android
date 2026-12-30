package com.cleancore.app.clean

import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Kind
import com.cleancore.app.scan.Progress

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

data class Looking(
    val done: Int,
    val total: Int,
)

data class CleanupState(
    val stage: Stage = Stage.Ready,
    val found: List<Finding> = emptyList(),
    val ticked: Set<String> = emptySet(),
    /** What just went to the bin from one type. It can be undone. */
    val moved: Report? = null,
    /** The AI looks at photos, after the scan and beside everything else. Null when it does not. */
    val looking: Looking? = null,
) {
    val chosen get() = found.filter { it.id in ticked }
}
