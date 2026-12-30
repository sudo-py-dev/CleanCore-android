package com.cleancore.app.planet

import kotlin.math.floor

/** Soft chance: near places have near numbers, from 0 to 1. The ground of the planet and the rocks are made of it. */
internal object Noise {
    fun at(
        x: Float,
        y: Float,
    ): Float {
        val column = floor(x).toInt()
        val row = floor(y).toInt()
        val right = smooth(x - column)
        val down = smooth(y - row)
        val top = dot(column, row) * (1 - right) + dot(column + 1, row) * right
        val bottom = dot(column, row + 1) * (1 - right) + dot(column + 1, row + 1) * right
        return top * (1 - down) + bottom * down
    }

    private fun smooth(part: Float) = part * part * (3 - 2 * part)

    /** Always the same number for the same place, so the planet looks the same each day. */
    fun dot(
        x: Int,
        y: Int,
    ): Float {
        val mixed = (x * 374_761_393 + y * 668_265_263).let { (it xor (it ushr 13)) * 1_274_126_177 }
        return ((mixed xor (mixed ushr 16)) and 0xFFFF) / 65_535f
    }
}
