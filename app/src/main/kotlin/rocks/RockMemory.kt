package com.cleancore.app.rocks

import androidx.compose.ui.geometry.Offset
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Kind

/** One type on the result. [ticked] is the part of it that Clean takes, from 0 to 1. */
data class Rock(
    val kind: Kind,
    val size: Long,
    val ticked: Float,
)

/** The biggest is first. */
fun rocksOf(
    found: List<Finding>,
    ticked: Set<String>,
): List<Rock> =
    found
        .groupBy { it.kind }
        .map { (kind, all) ->
            val size = all.sumOf { it.size }
            val chosen = all.filter { it.id in ticked }
            // Empty files have no size, and are chosen all the same
            val part = if (size > 0) chosen.sumOf { it.size } / size.toFloat() else chosen.size / all.size.toFloat()
            Rock(kind, size, part)
        }.sortedByDescending { it.size }

/** What the rocks looked like last, so the next screen goes on from there. It is only for motion: losing it is fine. */
class RockMemory {
    var sizes: Map<Kind, Long> = emptyMap() // why: written after drawing, and nothing has to be drawn again for it

    /** The rock that is open now, and where in the window it broke. */
    var opened: Kind? = null // why: the same
    var brokeAt: Offset? = null // why: the same

    fun forget() {
        sizes = emptyMap()
        opened = null
        brokeAt = null
    }
}
