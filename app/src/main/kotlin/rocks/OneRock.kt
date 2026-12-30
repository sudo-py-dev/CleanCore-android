package com.cleancore.app.rocks

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.cleancore.app.R
import com.cleancore.app.scan.Kind
import com.cleancore.app.ui.sizeText
import com.cleancore.app.ui.theme.OnPicture
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.planetColors
import com.cleancore.app.ui.theme.stone
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.ui.geometry.Size as Area

/** For the tests: a rock stands where it has room, not on the lines of the page. */
const val ROCK_TAG = "rock"

/** A rock with its name and size on it. The orange ring around it is the part that Clean takes. */
@Composable
internal fun OneRock(
    rock: Rock,
    radius: Dp,
    modifier: Modifier,
    turn: () -> Float,
    onClick: () -> Unit,
) {
    val picture = remember(rock.kind) { RockPicture.of(rock.kind) }
    val ring = MaterialTheme.colorScheme.primary
    val about = stringResource(R.string.rock_about, stringResource(rock.kind.label), sizeText(rock.size))
    val ticked = tickedText(rock.ticked)
    Box(
        modifier
            .testTag(ROCK_TAG)
            .drawBehind {
                drawRock(picture, center, size.minDimension / 2, turn())
                drawShade()
                drawRing(ring, rock.ticked)
            }.clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = about
                if (ticked != null) stateDescription = ticked
            },
        Alignment.Center,
    ) { Words(rock, radius) }
}

@Composable
internal fun tickedText(part: Float): String? =
    when {
        part <= 0f -> null
        part < 1f -> stringResource(R.string.some_ticked)
        else -> stringResource(R.string.all_ticked)
    }

@Composable
private fun Words(
    rock: Rock,
    radius: Dp,
) = Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
    val type = MaterialTheme.typography
    val (name, size) =
        when {
            radius >= Size.rockHuge -> type.titleLarge to type.headlineMedium
            radius >= Size.rockBig -> type.titleMedium to type.titleLarge
            else -> type.labelMedium to type.labelLarge
        }
    val icon = if (radius >= Size.rockBig) Size.icon else Size.iconSmall
    Icon(painterResource(rock.kind.icon), null, Modifier.size(icon), OnPicture.text)
    Text(stringResource(rock.kind.label), color = OnPicture.text, softWrap = false, maxLines = 1, style = name)
    Text(sizeText(rock.size), color = OnPicture.text, softWrap = false, maxLines = 1, style = size)
}

internal fun DrawScope.drawRock(
    picture: ImageBitmap,
    at: Offset,
    radius: Float,
    turned: Float,
) = rotate(turned, at) {
    val side = (radius * 2 * ROCK_ROOM).roundToInt()
    val corner = IntOffset((at.x - side / 2f).roundToInt(), (at.y - side / 2f).roundToInt())
    drawImage(picture, dstOffset = corner, dstSize = IntSize(side, side))
}

/** Behind the words, so they are readable on a bright rock too. */
private fun DrawScope.drawShade() {
    val far = size.minDimension * 0.46f
    val shade = OnPicture.shade
    drawCircle(
        Brush.radialGradient(
            0f to shade.copy(alpha = 0.5f),
            0.55f to shade.copy(alpha = 0.36f),
            1f to Color.Transparent,
            radius = far,
        ),
        far,
    )
}

private fun DrawScope.drawRing(
    color: Color,
    part: Float,
) {
    if (part <= 0f) return
    val wide = Size.ring.toPx()
    // Never so short that nobody sees it
    val sweep = (part * 360).coerceIn(12f, 360f)
    val corner = Offset(wide / 2, wide / 2)
    val area = Area(size.width - wide, size.height - wide)
    drawArc(color, -90f, sweep, useCenter = false, corner, area, style = Stroke(wide, cap = StrokeCap.Round))
}

/** What flies off a rock that breaks. */
@Composable
internal fun Sparks(
    kind: Kind,
    center: Spot,
    away: () -> Float,
) {
    val colors = planetColors
    Canvas(Modifier.fillMaxSize()) {
        val burst = away()
        if (burst <= 0f || burst >= 1f) return@Canvas
        repeat(SPARKS) { number ->
            val angle = number * 2.4f
            val far = center.radius * (0.4f + burst * (0.5f + number % 5 * 0.25f)) * density
            val at = Offset(center.x, center.y) * density + Offset(cos(angle), sin(angle)) * far
            val color = if (number % 3 == 0) colors.spark else kind.stone
            drawCircle(color, (number % 4 + 2) * density * (1 - burst * 0.7f), at, 1 - burst)
        }
    }
}

private const val SPARKS = 28
