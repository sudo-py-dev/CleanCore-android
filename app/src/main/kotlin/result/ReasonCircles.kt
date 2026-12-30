package com.cleancore.app.result

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.cleancore.app.R
import com.cleancore.app.scan.Reason
import com.cleancore.app.ui.Picture
import com.cleancore.app.ui.PictureOf
import com.cleancore.app.ui.iconOf
import com.cleancore.app.ui.theme.Motion
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space

/** Each reason is one circle with its biggest picture, so none of them is far away. Only [open] is below. */
@Composable
internal fun ReasonCircles(
    reasons: List<Reason>,
    open: Reason,
    ticked: Set<String>,
    picture: PictureOf,
    onOpen: (Reason, Offset) -> Unit,
) {
    val scroll = rememberScrollState()
    // Bigger letters get more room beside each other, so no word is broken
    val room = Size.circleRoom * LocalDensity.current.fontScale.coerceAtLeast(1f)
    val step = with(LocalDensity.current) { (room + Space.xs).roundToPx() }
    val at = reasons.indexOfFirst { it.why == open.why }
    // The open one is always seen, with the one before it
    LaunchedEffect(at) { scroll.animateScrollTo(step * (at - 1).coerceAtLeast(0)) }
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .horizontalScroll(scroll)
            .selectableGroup()
            .padding(top = Space.l),
        Arrangement.spacedBy(Space.xs),
    ) {
        reasons.forEach { one ->
            Circle(one, one.why == open.why, one.ids.count { it in ticked }, picture, Modifier.width(room)) {
                onOpen(one, it)
            }
        }
    }
}

@Composable
private fun Circle(
    reason: Reason,
    isOpen: Boolean,
    ticked: Int,
    picture: PictureOf,
    modifier: Modifier,
    onOpen: (Offset) -> Unit,
) {
    var middle by remember { mutableStateOf(Offset.Zero) } // why: only the layout knows where it is
    val size by animateFloatAsState(if (isOpen) 1f else CLOSED, Motion.touch(), label = "circle")
    val colors = MaterialTheme.colorScheme
    val files = pluralStringResource(R.plurals.files, reason.found.size, reason.found.size)
    val chosen =
        when (ticked) {
            0 -> null
            reason.ids.size -> stringResource(R.string.all_ticked)
            else -> stringResource(R.string.some_ticked)
        }
    val name = listOfNotNull(stringResource(reason.why.label), files, chosen).joinToString()
    Column(
        modifier
            .selectable(isOpen, role = Role.Tab) { onOpen(middle) }
            .semantics { contentDescription = name },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(Size.circleRoom, Size.circle).onGloballyPositioned { middle = it.boundsInRoot().center },
            Alignment.Center,
        ) {
            val first = reason.found.first()
            Box(
                Modifier
                    .size(Size.circle)
                    .graphicsLayer {
                        scaleX = size
                        scaleY = size
                    }.border(
                        if (isOpen) Size.ring else Size.line,
                        if (isOpen) colors.primary else colors.outline,
                        CircleShape,
                    ).padding(Space.xs)
                    .clip(CircleShape),
            ) {
                Picture(first.id, iconOf(first.place, first.isFolder), Modifier.fillMaxSize()) {
                    picture(first.id, Size.circle)
                }
            }
            Count(reason.found.size, ticked, Modifier.align(Alignment.TopEnd).offset(y = -Space.s))
        }
        Text(
            stringResource(reason.why.short),
            Modifier.fillMaxWidth().padding(vertical = Space.xs).clearAndSetSemantics {},
            color = if (isOpen) colors.primary else colors.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
        )
    }
}

/** How many there are. With a check: so many of them are chosen, also when another reason is open. */
@Composable
private fun Count(
    all: Int,
    ticked: Int,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val back = if (ticked > 0) colors.primary else colors.inverseSurface
    val front = if (ticked > 0) colors.onPrimary else colors.inverseOnSurface
    Row(
        modifier
            .background(back, CircleShape)
            .padding(horizontal = Space.s, vertical = Space.hair)
            .clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ticked > 0) Icon(painterResource(R.drawable.ic_check), null, Modifier.size(Size.iconTiny), front)
        Text(
            "${if (ticked > 0) ticked else all}",
            color = front,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

private const val CLOSED = 0.9f
