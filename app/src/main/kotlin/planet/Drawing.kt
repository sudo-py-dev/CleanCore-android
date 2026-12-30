package com.cleancore.app.planet

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.cleancore.app.storage.Part
import com.cleancore.app.ui.theme.PlanetColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val STARS = 44

internal fun DrawScope.drawStars(colors: PlanetColors) {
    val random = Random(5)
    repeat(STARS) {
        val at = Offset(random.nextFloat() * size.width, random.nextFloat() * size.height)
        drawCircle(colors.star, density * (0.6f + random.nextFloat() * 0.8f), at, 0.4f + random.nextFloat() * 0.6f)
    }
}

/** The half of the orbits behind the planet, or the one in front of it. */
internal fun DrawScope.drawOrbits(
    colors: PlanetColors,
    radius: Float,
    isFront: Boolean,
) = rotate(LEAN) {
    Orbit.entries.forEach {
        val half = Size(it.wide * radius, it.high * radius)
        drawArc(
            colors.orbit,
            if (isFront) 0f else 180f,
            180f,
            useCenter = false,
            topLeft = center - Offset(half.width, half.height),
            size = half * 2f,
            alpha = if (isFront) 1f else 0.6f,
            style = Stroke(density * if (isFront) 1.2f else 0.9f),
        )
    }
}

/** The ground turns a little under the finger, and the light stays where it is. */
internal fun DrawScope.drawGround(
    ground: ImageBitmap,
    radius: Float,
    turned: Float,
) {
    val circle = Path().apply { addOval(Rect(center, radius)) }
    clipPath(circle) {
        val side = (radius * 2.02f).roundToInt()
        rotate(LEAN + turned) {
            drawImage(
                ground,
                dstOffset = IntOffset((center.x - side / 2f).roundToInt(), (center.y - side / 2f).roundToInt()),
                dstSize = IntSize(side, side),
            )
        }
        val sun = center - Offset(radius * 0.42f, radius * 0.5f)
        drawCircle(
            Brush.radialGradient(
                0f to Color.White.copy(alpha = 0.22f),
                0.45f to Color.Transparent,
                center = sun,
                radius = radius * 1.7f,
            ),
            radius,
        )
        drawCircle(
            Brush.radialGradient(
                0.35f to Color.Transparent,
                0.75f to Color.Black.copy(alpha = 0.42f),
                1f to Color.Black.copy(alpha = 0.72f),
                center = sun,
                radius = radius * 1.85f,
            ),
            radius,
        )
    }
}

/** The open side, with each layer in its true size. [chosen] stays bright, and the others step back. */
internal fun DrawScope.drawLayers(
    colors: PlanetColors,
    layers: List<Pair<Part, Float>>,
    radius: Float,
    chosen: Part?,
    opened: Float,
) {
    if (layers.isEmpty() || opened == 0f) return
    val sweep = CUT_SWEEP * opened
    val first = CUT_START + (CUT_SWEEP - sweep) / 2

    fun slice(
        brush: Brush,
        far: Float,
        wide: Float = sweep,
    ) = drawArc(brush, first, wide, useCenter = true, center - Offset(far, far), Size(far * 2, far * 2))

    layers.asReversed().forEach { (part, outside) ->
        val full = colors.of(part)
        val color = if (chosen == null || chosen == part) full else lerp(full, colors.shade, 0.6f)
        val far = radius * outside
        slice(
            Brush.radialGradient(
                0f to lerp(color, Color.White, 0.10f),
                0.7f to color,
                1f to lerp(color, Color.Black, 0.14f),
                center = center,
                radius = far,
            ),
            far,
        )
    }
    slice(SolidColor(Color.Black.copy(alpha = 0.18f)), radius, 8f * opened)
    val edge = first * PI.toFloat() / 180
    drawLine(
        Color.White.copy(alpha = 0.45f),
        center,
        center + Offset(cos(edge), sin(edge)) * radius,
        density * 1.2f,
    )
    drawCircle(colors.spark, radius * 0.045f)
}

internal fun PlanetColors.of(part: Part) =
    when (part) {
        Part.SYSTEM -> core
        Part.APPS -> apps
        Part.PHOTOS -> photos
        Part.OTHER -> other
    }

/** A stone with a light and a dark side. */
internal fun DrawScope.drawRock(
    at: Offset,
    size: Float,
    turned: Float,
    color: Color,
    light: Color,
) {
    val points =
        CORNERS.mapIndexed { index, far ->
            val angle = (turned + index * 360f / CORNERS.size) * PI.toFloat() / 180
            at + Offset(cos(angle), sin(angle)) * (size * far)
        }

    fun side(corners: List<Offset>) =
        Path().apply {
            moveTo(corners.first().x, corners.first().y)
            corners.drop(1).forEach { lineTo(it.x, it.y) }
            close()
        }
    drawPath(side(points), color)
    // The two corners that look at the sun
    val sunny = points.indices.minBy { points[it].x + points[it].y }
    val next = (sunny + 1) % points.size
    val before = (sunny + points.size - 1) % points.size
    drawPath(side(listOf(points[before], points[sunny], points[next], at)), light)
}

/** Junk burns up like a shooting star. [burned] goes from 0 to 1. */
internal fun DrawScope.drawFlame(
    from: Offset,
    radius: Float,
    burned: Float,
    colors: PlanetColors,
) {
    val way = Offset(-1f, 0.62f)
    val head = from + way * (radius * 0.55f * burned)
    val tail = head - way * (radius * 0.5f * burned)
    val left = 1 - burned * burned
    drawLine(
        Brush.linearGradient(listOf(colors.junk.copy(alpha = left), colors.junk.copy(alpha = 0f)), head, tail),
        head,
        tail,
        radius * 0.03f,
        StrokeCap.Round,
    )
    drawCircle(colors.spark, radius * 0.03f, head, left)
}

private val CORNERS = listOf(1f, 0.8f, 1.05f, 0.78f, 0.95f, 0.85f, 1f)
