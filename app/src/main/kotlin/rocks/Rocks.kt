package com.cleancore.app.rocks

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cleancore.app.planet.drawStars
import com.cleancore.app.scan.Kind
import com.cleancore.app.ui.theme.Motion
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space
import com.cleancore.app.ui.theme.planetColors
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

/**
 * What was found as rocks in space, one for each type. The bigger the rock, the more space it gives back. A pressed one
 * breaks while the others fly away, and then its files are shown. Coming back, it all runs the other way.
 */
@Composable
fun Rocks(
    rocks: List<Rock>,
    memory: RockMemory,
    onOpen: (Kind) -> Unit,
    modifier: Modifier = Modifier,
) {
    var place by remember { mutableStateOf(Offset.Zero) } // why: only the layout knows where it is
    var open by remember { mutableStateOf(memory.opened) } // why: Compose keeps the pressed rock
    val away = remember { Animatable(if (open == null) 0f else 1f) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val colors = planetColors
    LaunchedEffect(Unit) {
        away.animateTo(0f, tween(Motion.BREAK_MS))
        memory.opened = null
        open = null
    }
    BoxWithConstraints(modifier.onGloballyPositioned { place = it.positionInRoot() }, AbsoluteAlignment.TopLeft) {
        val least = Size.rockLeast.value * density.fontScale
        val field = Field(maxWidth.value, maxHeight.value, Space.s.value, least, Size.rockMost.value)
        val sizes = rocks.associate { it.kind to it.size }
        val spots = remember(sizes, field) { spotsOf(sizes, field) }
        val before = remember(sizes, field) { spotsOf(memory.sizes, field) }
        val grown = remember(sizes) { Animatable(0f) }
        LaunchedEffect(sizes) {
            memory.sizes = sizes
            grown.animateTo(1f, Motion.planet())
        }
        val turn = floating()
        Canvas(Modifier.fillMaxSize()) { drawStars(colors) }

        fun press(kind: Kind) {
            if (away.targetValue == 1f) return
            scope.launch {
                open = kind
                away.animateTo(1f, tween(Motion.BREAK_MS, easing = FastOutLinearInEasing))
                memory.opened = kind
                memory.brokeAt = spots[kind]?.let { place + Offset(it.x, it.y) * density.density }
                onOpen(kind)
            }
        }
        val center = open?.let { spots[it] } ?: Spot(field.width / 2, field.height / 2, 0f)
        rocks.forEachIndexed { index, rock ->
            val spot = spots[rock.kind] ?: return@forEachIndexed
            key(rock.kind) {
                val isOpen = rock.kind == open
                OneRock(
                    rock,
                    spot.radius.dp,
                    Modifier
                        .absoluteOffset((spot.x - spot.radius).dp, (spot.y - spot.radius).dp)
                        .size(spot.radius.dp * 2)
                        .graphicsLayer {
                            comesFrom(before[rock.kind], spot, grown.value, index)
                            translationY += sin(turn.value + index * 1.7f) * FLOAT.toPx()
                            if (isOpen) breaks(away.value) else flies(spot, center, away.value, field)
                        },
                    turn = { sin(turn.value + index) * TILT },
                ) { press(rock.kind) }
            }
        }
        val broken = open
        if (broken != null) Sparks(broken, center, away::value)
    }
}

private val FLOAT = 3.dp
private const val TILT = 4f

/** Slowly up and down. It stands still when the phone has motion turned off. */
@Composable
private fun floating() =
    rememberInfiniteTransition(label = "float").animateFloat(
        0f,
        2 * PI.toFloat(),
        infiniteRepeatable(tween(Motion.FLOAT_MS, easing = LinearEasing)),
        label = "float",
    )

private fun spotsOf(
    sizes: Map<Kind, Long>,
    field: Field,
): Map<Kind, Spot> = sizes.keys.zip(pack(sizes.values.toList(), field)).toMap()

/** From where it was to where it is. A new one falls in from above, each a little later than the last. */
private fun GraphicsLayerScope.comesFrom(
    before: Spot?,
    now: Spot,
    grown: Float,
    index: Int,
) {
    if (before == null) {
        translationY = -(NEW_FROM + NEW_FROM / 2 * index).toPx() * (1 - grown)
        alpha = grown.coerceIn(0f, 1f)
    } else {
        translationX = (before.x - now.x).dp.toPx() * (1 - grown)
        translationY = (before.y - now.y).dp.toPx() * (1 - grown)
        val size = before.radius / now.radius
        scaleX = size + (1 - size) * grown
        scaleY = scaleX
    }
}

private val NEW_FROM: Dp = 120.dp

/** Gives way a little, then it is gone. */
private fun GraphicsLayerScope.breaks(away: Float) {
    scaleX *= 1 - 0.12f * away
    scaleY *= 1 - 0.12f * away
    alpha *= (2 - 2 * away).coerceIn(0f, 1f)
}

private fun GraphicsLayerScope.flies(
    from: Spot,
    center: Spot,
    away: Float,
    field: Field,
) {
    val far = hypot(from.x - center.x, from.y - center.y).coerceAtLeast(1f)
    val way = maxOf(field.width, field.height).dp.toPx() * away
    translationX += (from.x - center.x) / far * way
    translationY += (from.y - center.y) / far * way
    alpha *= 1 - away
}
