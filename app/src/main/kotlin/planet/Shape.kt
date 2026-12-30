package com.cleancore.app.planet

import com.cleancore.app.storage.Part
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/** Where the planet is cut open, in degrees as a canvas counts them: 0 is right, and it goes on downward. */
internal const val CUT_START = -62f
internal const val CUT_SWEEP = 96f

/** The orbits lean like the ring in the icon. */
internal const val LEAN = -20f

/** The outside of each layer, as a part of the whole planet. The area is the true size, so the radius is its root. */
internal fun layers(parts: Map<Part, Long>): List<Pair<Part, Float>> {
    val sum = parts.values.sum().toFloat()
    if (sum <= 0) return emptyList()
    return Part.entries
        .runningFold(0L) { before, part -> before + (parts[part] ?: 0) }
        .drop(1)
        .mapIndexed { index, inside -> Part.entries[index] to sqrt(inside / sum) }
        .filter { (part, _) -> (parts[part] ?: 0) > 0 }
}

/** The layer under a finger. [x] and [y] are counted from the middle, and 1 is the edge of the planet. */
internal fun layerAt(
    layers: List<Pair<Part, Float>>,
    x: Float,
    y: Float,
): Part? {
    val turn = atan2(y, x) * 180 / PI.toFloat()
    if (turn !in CUT_START..CUT_START + CUT_SWEEP) return null
    val far = hypot(x, y)
    return layers.firstOrNull { far <= it.second }?.first
}

/** A piece of junk around the planet. Sizes are parts of the radius of the planet. */
internal class Rock(
    val orbit: Orbit,
    val angle: Float,
    val size: Float,
)

internal enum class Orbit(
    val wide: Float,
    val high: Float,
) {
    INNER(1.31f, 0.33f),
    OUTER(1.49f, 0.47f),
}

/** In the order in which they are found: big and small, and on both sides from the start. */
internal val ROCKS =
    listOf(
        Rock(Orbit.INNER, 146f, 0.088f),
        Rock(Orbit.INNER, 15f, 0.095f),
        Rock(Orbit.OUTER, 134f, 0.066f),
        Rock(Orbit.INNER, 68f, 0.066f),
        Rock(Orbit.OUTER, 42f, 0.074f),
        Rock(Orbit.INNER, 170f, 0.059f),
        Rock(Orbit.OUTER, 22f, 0.05f),
        Rock(Orbit.INNER, 110f, 0.052f),
        Rock(Orbit.OUTER, 157f, 0.055f),
        Rock(Orbit.OUTER, 92f, 0.045f),
    )

/** Where a rock is, counted from the middle of the planet. The third number is over 0 when it is in front. */
internal fun placeOf(
    rock: Rock,
    turned: Float,
): Triple<Float, Float, Float> {
    val angle = (rock.angle + turned) * PI.toFloat() / 180
    val x = cos(angle) * rock.orbit.wide
    val y = sin(angle) * rock.orbit.high
    val lean = LEAN * PI.toFloat() / 180
    return Triple(x * cos(lean) - y * sin(lean), x * sin(lean) + y * cos(lean), sin(angle))
}

/** How far one rock has burned, when all of them have burned to [all]. They go one after the other. */
internal fun burnOf(
    number: Int,
    all: Float,
): Float = (all * 2 - number.toFloat() / ROCKS.size).coerceIn(0f, 1f)
