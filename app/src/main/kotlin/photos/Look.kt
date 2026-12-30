package com.cleancore.app.photos

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

/** Everything that looks at a photo sees it in this size. */
internal const val LOOK_PX = 224

/** The photo is measured in 8 x 8 parts. Soft skin and snow are near 9, so only less than this is really blurry. */
private const val PARTS = 8

internal fun Bitmap.dots() = IntArray(LOOK_PX * LOOK_PX).also { getPixels(it, 0, LOOK_PX, 0, 0, LOOK_PX, LOOK_PX) }

private fun gray(dots: IntArray) =
    IntArray(dots.size) { (Color.red(dots[it]) * 3 + Color.green(dots[it]) * 6 + Color.blue(dots[it])) / 10 }

/** How much each dot differs from those around it, in the sharpest part of the photo. */
internal fun sharpness(dots: IntArray): Float {
    val gray = gray(dots)
    val side = (LOOK_PX - 2) / PARTS
    val parts = IntArray(PARTS * PARTS)
    for (y in 0 until side * PARTS) {
        for (x in 0 until side * PARTS) {
            val i = (y + 1) * LOOK_PX + x + 1
            val around = gray[i - 1] + gray[i + 1] + gray[i - LOOK_PX] + gray[i + LOOK_PX]
            parts[y / side * PARTS + x / side] += abs(4 * gray[i] - around)
        }
    }
    return parts.max() / (side * side).toFloat()
}

private const val WIDE = 9
private const val HIGH = 8

/** A step that is smaller than this is only noise, as in a clear sky. */
private const val NOISE = 2

/** 64 answers to "is it brighter than its neighbor", for a rough look. Two photos of the same thing are nearly equal. */
internal fun shape(dots: IntArray): Long {
    val gray = gray(dots)
    val cells =
        Array(HIGH) { row ->
            IntArray(WIDE) { column ->
                val down = row * LOOK_PX / HIGH until (row + 1) * LOOK_PX / HIGH
                val along = column * LOOK_PX / WIDE until (column + 1) * LOOK_PX / WIDE
                down.sumOf { y -> along.sumOf { gray[y * LOOK_PX + it] } } / (down.count() * along.count())
            }
        }
    return (0 until HIGH * HIGH).fold(0L) { bits, i ->
        val row = cells[i / HIGH]
        bits shl 1 or (if (row[i % HIGH] > row[i % HIGH + 1] + NOISE) 1L else 0L)
    }
}
