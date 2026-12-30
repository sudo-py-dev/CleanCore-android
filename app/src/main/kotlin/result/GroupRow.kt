package com.cleancore.app.result

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import com.cleancore.app.R
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import com.cleancore.app.ui.BIG_TEXT
import com.cleancore.app.ui.sizeText
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space
import com.cleancore.app.ui.theme.planetColors

/** The box ticks the whole group, and the rest of the row opens it. [most] is the size of the biggest group. */
@Composable
internal fun GroupRow(
    group: Group,
    found: List<Finding>,
    ticked: Set<String>,
    most: Long,
    actions: ResultActions,
) = Row(Modifier.padding(start = Space.xs), verticalAlignment = Alignment.CenterVertically) {
    val count = found.count { it.id in ticked }
    val name = stringResource(group.label)
    GroupBox(name, count, found.size) { actions.onTickAll(group, it) }
    Surface(
        { actions.onOpen(group) },
        Modifier.weight(1f),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            Modifier.heightIn(min = Size.row).padding(start = Space.xs, end = Space.l, top = Space.s, bottom = Space.s),
            Arrangement.spacedBy(Space.s),
            Alignment.CenterVertically,
        ) {
            val size = found.sumOf { it.size }
            Column(Modifier.weight(1f), Arrangement.spacedBy(Space.s)) {
                NameAndSize(name, sizeText(size))
                SizeBar(size / most.toFloat(), isStrong = count > 0)
            }
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                null,
                Modifier.size(Size.iconSmall),
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GroupBox(
    name: String,
    count: Int,
    all: Int,
    onTick: (Boolean) -> Unit,
) {
    val state =
        when (count) {
            0 -> ToggleableState.Off
            all -> ToggleableState.On
            else -> ToggleableState.Indeterminate
        }
    Box(
        Modifier
            .size(Size.touchMin)
            .triStateToggleable(state, role = Role.Checkbox) { onTick(count < all) }
            .semantics { contentDescription = name },
        Alignment.Center,
    ) { TriStateCheckbox(state, onClick = null) }
}

/** With big text the size stands below the name, so no word is broken. */
@Composable
private fun NameAndSize(
    name: String,
    size: String,
) {
    val type = MaterialTheme.typography
    if (LocalDensity.current.fontScale >= BIG_TEXT) {
        Column {
            Text(name, style = type.bodyLarge)
            Text(size, style = type.titleMedium)
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            Text(name, Modifier.weight(1f), style = type.bodyLarge)
            Text(size, style = type.titleMedium)
        }
    }
}

/** How big it is beside the biggest group. */
@Composable
private fun SizeBar(
    part: Float,
    isStrong: Boolean,
) = Box(
    Modifier
        .fillMaxWidth()
        .height(Size.bar)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.outlineVariant),
) {
    val color = planetColors.junk.copy(alpha = if (isStrong) 1f else 0.5f)
    Box(Modifier.fillMaxWidth(part.coerceIn(0.01f, 1f)).height(Size.bar).background(color, CircleShape))
}
