package com.cleancore.app.planet

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.cleancore.app.storage.Part
import com.cleancore.app.ui.theme.Motion
import com.cleancore.app.ui.theme.PlanetColors
import com.cleancore.app.ui.theme.planetColors
import kotlinx.coroutines.launch

/** What flies around the planet. Grey ones are not looked at yet, orange ones can go. */
data class Junk(
    val orange: Int = 0,
    val grey: Int = 0,
    /** The orange ones burn up now, or did. */
    val isBurned: Boolean = false,
) {
    companion object {
        val unknown = Junk(grey = ROCKS.size)

        /** While the phone is looked through, a found group turns some of them orange. */
        fun searching(groups: Int) = Junk(orangeFor(groups), ROCKS.size - orangeFor(groups))

        fun found(groups: Int) = Junk(orangeFor(groups))

        private fun orangeFor(groups: Int) = if (groups == 0) 0 else (groups * 2).coerceIn(3, ROCKS.size)
    }
}

/**
 * The storage as a planet that is cut open. Its layers are the parts in their true size, and its rocks are the junk.
 * It moves by itself only while [isWorking].
 */
@Composable
fun Planet(
    parts: Map<Part, Long>,
    junk: Junk,
    about: String,
    modifier: Modifier = Modifier,
    isWorking: Boolean = false,
    chosen: Part? = null,
    onPart: ((Part?) -> Unit)? = null,
) {
    val colors = planetColors
    val ground = remember(colors) { Surface.of(colors) }
    val layers = remember(parts) { layers(parts) }
    val dragged = remember { Animatable(0f) }
    val around = remember { Animatable(0f) }
    val burned =
        animateFloatAsState(if (junk.isBurned) 1f else 0f, tween(Motion.BURN_MS, easing = LinearEasing), label = "burn")
    // Closed until the sizes are known. Then it opens
    val opened = animateFloatAsState(if (layers.isEmpty()) 0f else 1f, tween(Motion.LAYER_MS), label = "open")
    LaunchedEffect(isWorking) {
        if (isWorking) {
            around.animateTo(
                around.value + FULL_TURN,
                infiniteRepeatable(tween(Motion.ORBIT_MS, easing = LinearEasing)),
            )
        }
    }
    Canvas(
        modifier
            .semantics { contentDescription = about }
            .draggedAround(dragged)
            .pressedAt(layers, onPart),
    ) {
        val radius = radiusIn(size)
        val turned = dragged.value + around.value
        drawStars(colors)
        drawOrbits(colors, radius, isFront = false)
        drawJunk(junk, colors, radius, turned, burned.value, isFront = false)
        drawGround(ground, radius, dragged.value * GROUND_PART)
        drawLayers(colors, layers, radius, chosen, opened.value)
        drawOrbits(colors, radius, isFront = true)
        drawJunk(junk, colors, radius, turned, burned.value, isFront = true)
    }
}

private const val FULL_TURN = 360f

/** The rocks go with the finger. The heavy planet follows only a little. */
private const val GROUND_PART = 0.25f

/** The orbits lean out on both sides, and the planet itself is the highest. */
private fun radiusIn(size: Size) = minOf(size.width / 2.95f, size.height / 2.12f)

private fun DrawScope.drawJunk(
    junk: Junk,
    colors: PlanetColors,
    radius: Float,
    turned: Float,
    burned: Float,
    isFront: Boolean,
) = ROCKS.take(junk.orange + junk.grey).forEachIndexed { number, rock ->
    val (x, y, near) = placeOf(rock, turned)
    if (near >= 0 != isFront) return@forEachIndexed
    val at = center + Offset(x, y) * radius
    val isOrange = number < junk.orange
    val gone = if (isOrange) burnOf(number, burned) else 0f
    when {
        gone >= 1f -> Unit
        gone > 0f -> drawFlame(at, radius, gone, colors)
        isOrange -> drawRock(at, rock.size * radius, rock.angle + turned, colors.junk, colors.junkLight)
        else -> drawRock(at, rock.size * radius, rock.angle + turned, colors.stone, colors.stoneLight)
    }
}

@Composable
private fun Modifier.draggedAround(dragged: Animatable<Float, *>): Modifier {
    val scope = rememberCoroutineScope()
    return pointerInput(Unit) {
        fun letGo() {
            scope.launch { dragged.animateTo(0f, Motion.planet()) }
        }
        detectHorizontalDragGestures(onDragEnd = ::letGo, onDragCancel = ::letGo) { finger, step ->
            finger.consume()
            val asDegrees = -step / radiusIn(Size(size.width.toFloat(), size.height.toFloat())) * 40
            scope.launch { dragged.snapTo(dragged.value + asDegrees) }
        }
    }
}

@Composable
private fun Modifier.pressedAt(
    layers: List<Pair<Part, Float>>,
    onPart: ((Part?) -> Unit)?,
): Modifier {
    val tell by rememberUpdatedState(onPart)
    if (onPart == null) return this
    return pointerInput(layers) {
        detectTapGestures { finger ->
            val radius = radiusIn(Size(size.width.toFloat(), size.height.toFloat()))
            tell?.invoke(layerAt(layers, (finger.x - size.width / 2f) / radius, (finger.y - size.height / 2f) / radius))
        }
    }
}
