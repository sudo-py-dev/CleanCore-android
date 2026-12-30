package com.cleancore.app.rocks

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.cleancore.app.planet.Noise
import com.cleancore.app.scan.Kind
import com.cleancore.app.ui.theme.stone
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val DOTS = 320

/** The picture is a little bigger than the rock, so its bumps are not cut. */
internal const val ROCK_ROOM = 1.05f

/** A stone with craters and a light from the upper left. Each type has its own, and it looks the same every time. */
internal object RockPicture {
    private val made = ConcurrentHashMap<Kind, ImageBitmap>()

    /** Made once. It takes some hundredths of a second, so a scan makes them all before they are needed. */
    fun of(kind: Kind): ImageBitmap = made.computeIfAbsent(kind) { draw(it) }

    fun makeAll() = Kind.entries.forEach(::of)

    private fun draw(kind: Kind): ImageBitmap {
        val seed = kind.ordinal + 1.3f
        val craters = List(CRATERS) { Crater.of(it, seed) }
        val high = FloatArray(DOTS * DOTS) { heightAt(placeOf(it % DOTS), placeOf(it / DOTS), seed, craters) }
        val dots = IntArray(DOTS * DOTS) { dotAt(it % DOTS, it / DOTS, seed, high, kind) }
        return Bitmap.createBitmap(dots, DOTS, DOTS, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    private fun dotAt(
        column: Int,
        row: Int,
        seed: Float,
        high: FloatArray,
        kind: Kind,
    ): Int {
        val x = placeOf(column)
        val y = placeOf(row)
        val edge = edgeAt(atan2(y, x), seed)
        val far = hypot(x, y) / edge
        if (far > 1) return 0
        val here = high[row * DOTS + column]
        // How steep it is to the next dots, so craters get a dark and a light side
        val right = high[row * DOTS + (column + STEP).coerceAtMost(DOTS - 1)] - here
        val below = high[(row + STEP).coerceAtMost(DOTS - 1) * DOTS + column] - here
        val outX = x / edge - right * BUMPS
        val outY = y / edge - below * BUMPS
        val outZ = sqrt(1 - far * far)
        val long = sqrt(outX * outX + outY * outY + outZ * outZ).coerceAtLeast(0.01f)
        val light = ((outX * -0.52f + outY * -0.6f + outZ * 0.62f) / long).coerceIn(0f, 1f)
        val tone = (0.13f + 1.1f * light) * (0.74f + 0.45f * (here - 0.5f))
        val shine = light.pow(14) * 0.08f
        val color = kind.stone

        fun part(value: Float) = ((value * tone + shine).coerceIn(0f, 1f) * 255).toInt()
        val seen = ((1 - far) * DOTS / 4).coerceIn(0f, 1f)
        return ((seen * 255).toInt() shl 24) or (part(color.red) shl 16) or (part(color.green) shl 8) or
            part(color.blue)
    }

    private fun placeOf(dot: Int) = ((dot + 0.5f) / DOTS * 2 - 1) * ROCK_ROOM

    /** How far the stone goes in this direction. It is not round. */
    private fun edgeAt(
        angle: Float,
        seed: Float,
    ) = 0.9f +
        0.2f * (Noise.at(cos(angle) * 1.3f + seed * 7, sin(angle) * 1.3f + seed * 3) - 0.5f) +
        0.1f * (Noise.at(cos(angle) * 3 + seed, sin(angle) * 3 + 9) - 0.5f)

    private fun heightAt(
        x: Float,
        y: Float,
        seed: Float,
        craters: List<Crater>,
    ): Float {
        val around = sqrt((1 - x * x - y * y).coerceAtLeast(0f))
        val a = x * 2.4f + seed
        val b = y * 2.4f + around * 1.3f
        val ground =
            Noise.at(a, b) * 0.5f +
                Noise.at(a * 2.1f, b * 2.1f) * 0.27f +
                Noise.at(a * 4.3f, b * 4.3f) * 0.15f +
                Noise.at(a * 9, b * 9) * 0.08f
        return ground + craters.sumOf { it.heightAt(x, y).toDouble() }.toFloat()
    }
}

private class Crater(
    private val x: Float,
    private val y: Float,
    private val radius: Float,
) {
    fun heightAt(
        x: Float,
        y: Float,
    ): Float {
        val far = hypot(x - this.x, y - this.y) / radius
        return when {
            far < 1 -> 0.29f * far * far - 0.22f
            far < 1.25f -> (1.25f - far) * 0.28f
            else -> 0f
        }
    }

    companion object {
        fun of(
            number: Int,
            seed: Float,
        ): Crater {
            fun chance(which: Int) = Noise.dot(number * 7 + which, (seed * 17).toInt() + which)
            return Crater(chance(1) * 1.4f - 0.7f, chance(2) * 1.4f - 0.7f, 0.1f + 0.13f * chance(3))
        }
    }
}

private const val CRATERS = 5

/** The next dot to compare the height with. */
private const val STEP = 4
private const val BUMPS = 7.5f
