package com.cleancore.app.result

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize
import com.cleancore.app.scan.Finding
import com.cleancore.app.ui.theme.Motion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/** What was in the list when the button was pressed. */
internal class Going(
    val found: List<Finding>,
    val chosen: List<Finding>,
) {
    val ids = chosen.mapTo(HashSet()) { it.id }
}

/** The files spring out of the broken rock at [from], and the chosen ones go into the button at [target]. */
internal class Flight(
    from: Offset?,
    hasArrived: Boolean,
) {
    var from by mutableStateOf(from) // why: a pressed circle is another start
        private set
    var came by mutableStateOf(Animatable(if (hasArrived || from == null) 1f else 0f)) // why: it starts again then
        private set
    val left = Animatable(0f)
    var target by mutableStateOf(Offset.Zero) // why: only the layout knows where the button is

    /** It is shown until the chosen ones are in the button, also when they are gone from the storage sooner. */
    var going by mutableStateOf<Going?>(null) // why: it changes what is drawn
        private set

    /** Other files are shown now, and they spring out of [place]. */
    fun startAgain(place: Offset): Animatable<Float, AnimationVector1D> {
        from = place
        came = Animatable(0f)
        return came
    }

    suspend fun leave(all: Going) {
        going = all
        try {
            left.snapTo(0f)
            left.animateTo(1f, tween(Motion.LEAVE_MS, easing = LinearEasing))
        } finally {
            going = null
        }
    }
}

@Composable
internal fun rememberFlight(from: Offset?): Flight {
    var hasArrived by rememberSaveable { mutableStateOf(false) } // why: a turned phone shows no flight again
    val flight = remember { Flight(from, hasArrived) }
    LaunchedEffect(Unit) {
        flight.came.animateTo(1f, tween(Motion.SPRING_OUT_MS, easing = LinearEasing))
        hasArrived = true
    }
    return flight
}

@Composable
internal fun Modifier.flying(
    flight: Flight,
    index: Int,
    isChosen: Boolean,
): Modifier {
    var place by remember { mutableStateOf(Rect.Zero) } // why: only the layout knows where it is
    return onPlaced { place = Rect(it.positionInRoot(), it.size.toSize()) }
        .graphicsLayer {
            val from = flight.from
            if (flight.came.value < 1f && from != null) comes(flight.came.value, from - place.center, index)
            if (isChosen && flight.going != null) leaves(flight.left.value, flight.target - place.center, index)
        }
}

/** Only the first ones wait for each other. What is below the screen comes with them. */
private const val IN_A_ROW = 9
private const val WAIT = 0.045f

private fun GraphicsLayerScope.comes(
    time: Float,
    way: Offset,
    index: Int,
) {
    val wait = index.coerceAtMost(IN_A_ROW) * WAIT
    val part = ((time - wait) / (1 - IN_A_ROW * WAIT)).coerceIn(0f, 1f)
    val sprung = 1 - exp(-6 * part) * cos(9 * part) * (1 - part)
    translationX = way.x * (1 - sprung)
    translationY = way.y * (1 - sprung)
    scaleX = 0.35f + 0.65f * sprung
    scaleY = scaleX
    rotationZ = (if (index % 2 == 0) 28f else -28f) * (1 - sprung)
    alpha = (part * 4).coerceIn(0f, 1f)
}

/** In a curve, smaller and smaller. It is gone right before the button. */
private fun GraphicsLayerScope.leaves(
    time: Float,
    way: Offset,
    index: Int,
) {
    val wait = index % IN_A_ROW * WAIT / 2
    val part = ((time - wait) / (1 - IN_A_ROW * WAIT / 2)).coerceIn(0f, 1f)
    val eased = part * part
    translationX = way.x * eased
    translationY = way.y * eased - sin(part * PI.toFloat()) * size.height / 2
    scaleX = 1 - 0.9f * eased
    scaleY = scaleX
    alpha = ((1 - part) * 5).coerceIn(0f, 1f)
}
