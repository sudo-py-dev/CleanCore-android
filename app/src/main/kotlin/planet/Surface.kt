package com.cleancore.app.planet

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.cleancore.app.ui.theme.PlanetColors
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.sqrt

private const val DOTS = 384
private const val TONES = 256

/** The ground of the planet with its clouds, as an even picture. The light is drawn over it, so it can be turned. */
internal object Surface {
    private val made = ConcurrentHashMap<PlanetColors, ImageBitmap>()

    /** Made once for each theme. It takes some hundredths of a second. */
    fun of(colors: PlanetColors): ImageBitmap = made.getOrPut(colors) { draw(colors) }

    private fun draw(colors: PlanetColors): ImageBitmap {
        val tones = IntArray(TONES) { tone(colors, it / (TONES - 1f)).toArgb() }
        val dots = IntArray(DOTS * DOTS)
        for (row in 0 until DOTS) {
            for (column in 0 until DOTS) {
                val x = (column + 0.5f) / DOTS * 2 - 1
                val y = (row + 0.5f) / DOTS * 2 - 1
                val flat = x * x + y * y
                // A little over the edge, so no empty dot shows where the circle is cut
                val z = sqrt((1 - flat).coerceAtLeast(0f))
                val high = asin(y.coerceIn(-1f, 1f))
                val around = atan2(x, z.coerceAtLeast(0.02f))
                val cloud = clouds(around * 1.6f + high * 0.5f, high * 7f)
                dots[row * DOTS + column] = tones[(cloud * (TONES - 1)).toInt().coerceIn(0, TONES - 1)]
            }
        }
        return Bitmap.createBitmap(dots, DOTS, DOTS, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    private fun tone(
        colors: PlanetColors,
        cloud: Float,
    ): Color =
        if (cloud < 0.5f) {
            lerp(lerp(colors.middle, colors.shade, 0.35f), colors.middle, cloud * 2)
        } else {
            lerp(colors.middle, lerp(colors.light, Color.White, 0.25f), (cloud - 0.5f) * 2)
        }

    /** Noise in five sizes. The big one bends the small ones, so they look like wind. */
    private fun clouds(
        x: Float,
        y: Float,
    ): Float {
        val bend = noise(x * 0.9f + 7f, y * 0.45f + 3f) * 2.2f
        val sum =
            noise(x + bend, y + bend * 0.6f) * 0.5f +
                noise(x * 2.1f + bend, y * 2.1f) * 0.26f +
                noise(x * 4.3f, y * 4.3f + bend) * 0.14f +
                noise(x * 9.1f, y * 9.1f) * 0.1f
        return ((sum - 0.5f) * 1.7f + 0.45f)
    }

    private fun noise(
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
    private fun dot(
        x: Int,
        y: Int,
    ): Float {
        val mixed = (x * 374_761_393 + y * 668_265_263).let { (it xor (it ushr 13)) * 1_274_126_177 }
        return ((mixed xor (mixed ushr 16)) and 0xFFFF) / 65_535f
    }
}
