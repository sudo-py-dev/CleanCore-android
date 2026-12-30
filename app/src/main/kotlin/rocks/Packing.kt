package com.cleancore.app.rocks

import kotlin.math.hypot
import kotlin.math.sqrt

/** Where a rock is: its middle, and how far it goes from there. */
internal data class Spot(
    val x: Float,
    val y: Float,
    val radius: Float,
)

/** The place that rocks have, with a [gap] between two of them. No rock is over [most], or under [least] if it can be. */
internal data class Field(
    val width: Float,
    val height: Float,
    val gap: Float,
    val least: Float,
    val most: Float = Float.MAX_VALUE,
)

/**
 * A spot for each of [sizes], in their order. The area of a rock is its size, so twice the space looks twice as big.
 * Small ones are drawn bigger than they are, because a finger has to find them and their name has to fit.
 */
internal fun pack(
    sizes: List<Long>,
    field: Field,
): List<Spot> {
    if (sizes.isEmpty() || field.width <= 0 || field.height <= 0) return emptyList()
    val most = sizes.max().coerceAtLeast(1)
    val biggest = minOf(field.width / 2, field.height / 2, field.most)
    val order = sizes.indices.sortedByDescending { sizes[it] }
    val placed =
        STEPS.firstNotNullOf { part ->
            val radii =
                order.map {
                    (
                        biggest * part *
                            sqrt(
                                sizes[it] / most.toFloat(),
                            )
                    ).coerceAtLeast(leastAt(part, field))
                }
            place(radii, field)
        }
    val middle = inMiddle(placed, field)
    return sizes.indices.map { middle[order.indexOf(it)] }
}

/** From as big as it can be to very small, in small steps. The last one always fits. */
private val STEPS = generateSequence(1f) { it * 0.96f }

/** Only when nothing else helps, the smallest ones get smaller too. */
private fun leastAt(
    part: Float,
    field: Field,
) = if (part > 0.25f) field.least else field.least * part * 4

private fun place(
    radii: List<Float>,
    field: Field,
): List<Spot>? =
    radii.fold<Float, List<Spot>?>(emptyList()) { placed, radius ->
        placed?.let { others -> freeSpot(others, radius, field)?.let { others + it } }
    }

/** The highest free spot that touches two others, or an edge. */
private fun freeSpot(
    placed: List<Spot>,
    radius: Float,
    field: Field,
): Spot? {
    val edges = listOf(radius, field.width - radius)
    val atEdges = placed.flatMap { one -> edges.flatMap { x -> besideAt(one, radius + one.radius + field.gap, x) } }
    val atTop = placed.flatMap { one -> sidesOf(one, radius + one.radius + field.gap, radius) }
    val between = placed.flatMap { a -> placed.filter { it !== a }.flatMap { b -> touching(a, b, radius, field.gap) } }
    return (edges.map { it to radius } + atEdges + atTop + between)
        .filter { (x, y) -> isFree(x, y, radius, placed, field) }
        .minByOrNull { (x, y) -> y * 2 + x }
        ?.let { (x, y) -> Spot(x, y, radius) }
}

private fun isFree(
    x: Float,
    y: Float,
    radius: Float,
    placed: List<Spot>,
    field: Field,
) = x >= radius - NEARLY &&
    y >= radius - NEARLY &&
    x <= field.width - radius + NEARLY &&
    y <= field.height - radius + NEARLY &&
    placed.all { hypot(it.x - x, it.y - y) >= it.radius + radius + field.gap - NEARLY }

/** On the line at [x], so [far] from [one] below or above it. */
private fun besideAt(
    one: Spot,
    far: Float,
    x: Float,
): List<Pair<Float, Float>> {
    val high = far * far - (x - one.x) * (x - one.x)
    return if (high < 0) emptyList() else listOf(x to one.y + sqrt(high), x to one.y - sqrt(high))
}

private fun sidesOf(
    one: Spot,
    far: Float,
    y: Float,
): List<Pair<Float, Float>> = besideAt(Spot(one.y, one.x, one.radius), far, y).map { (down, side) -> side to down }

/** The two spots that touch both. */
private fun touching(
    a: Spot,
    b: Spot,
    radius: Float,
    gap: Float,
): List<Pair<Float, Float>> {
    val fromA = a.radius + radius + gap
    val fromB = b.radius + radius + gap
    val between = hypot(b.x - a.x, b.y - a.y)
    if (between > fromA + fromB || between == 0f) return emptyList()
    val along = (fromA * fromA - fromB * fromB + between * between) / (2 * between)
    val aside = sqrt((fromA * fromA - along * along).coerceAtLeast(0f))
    val right = (b.x - a.x) / between
    val down = (b.y - a.y) / between
    val x = a.x + right * along
    val y = a.y + down * along
    return listOf(x - down * aside to y + right * aside, x + down * aside to y - right * aside)
}

/** All of them together stand in the middle of the field. */
private fun inMiddle(
    placed: List<Spot>,
    field: Field,
): List<Spot> {
    val left = placed.minOf { it.x - it.radius }
    val right = placed.maxOf { it.x + it.radius }
    val bottom = placed.maxOf { it.y + it.radius }
    val aside = (field.width - right - left) / 2
    val down = (field.height - bottom) / 2
    return placed.map { it.copy(x = it.x + aside, y = it.y + down) }
}

/** Numbers with a point are never quite equal. */
private const val NEARLY = 0.01f
