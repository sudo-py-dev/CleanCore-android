package com.cleancore.app.result

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import com.cleancore.app.R
import com.cleancore.app.rocks.RockPicture
import com.cleancore.app.rocks.drawRock
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Kind
import com.cleancore.app.scan.Reason
import com.cleancore.app.storage.BigNumber
import com.cleancore.app.ui.BIG_TEXT
import com.cleancore.app.ui.atEdge
import com.cleancore.app.ui.counted
import com.cleancore.app.ui.sizeText
import com.cleancore.app.ui.theme.Motion
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space
import com.cleancore.app.ui.together
import kotlin.math.sqrt

/** The size of the whole type, and what is left of its rock. The rock gets smaller with each chosen file. */
@Composable
internal fun KindSum(
    kind: Kind,
    reasons: List<Reason>,
    ticked: Set<String>,
) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.m), Alignment.CenterVertically) {
    val found = reasons.flatMap { it.found }
    val size = found.sumOf { it.size }
    Column(Modifier.weight(1f)) {
        BigNumber(sizeText(counted(size)), pluralStringResource(R.plurals.could_go, found.size, found.size))
        Text(
            stringResource(if (kind == Kind.JUNK) R.string.goes_now else R.string.goes_bin),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    if (LocalDensity.current.fontScale < BIG_TEXT) {
        val stays = found.filter { it.id !in ticked }.sumOf { it.size }
        val picture = remember(kind) { RockPicture.of(kind) }
        val part by animateFloatAsState(
            if (size >
                0
            ) {
                sqrt(stays / size.toFloat())
            } else {
                1f
            },
            Motion.touch(),
            label = "rock",
        )
        Canvas(Modifier.size(Size.rockInHeader)) {
            drawRock(picture, center, this.size.minDimension / 2 * part.coerceAtLeast(LEAST), TURNED * (1 - part))
        }
    }
}

/** Also when all is chosen, a small stone is left to see. */
private const val LEAST = 0.12f
private const val TURNED = 60f

/** Why these could go, how much they are, and one press for all of them. */
@Composable
internal fun ReasonHeader(
    reason: Reason,
    ticked: Set<String>,
    onTickAll: (Boolean) -> Unit,
) = Row(
    Modifier.fillMaxWidth().padding(top = Space.l, bottom = Space.s).atEdge(end = true),
    Arrangement.spacedBy(Space.s),
    Alignment.CenterVertically,
) {
    val name = stringResource(reason.why.label)
    val type = MaterialTheme.typography
    Column(Modifier.weight(1f)) {
        Text("$name  ${sizeText(reason.size)}", Modifier.semantics { heading() }, style = type.titleMedium)
        Text(
            stringResource(reason.why.about),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = type.bodyMedium,
        )
    }
    val count = reason.ids.count { it in ticked }
    val state =
        when (count) {
            0 -> ToggleableState.Off
            reason.ids.size -> ToggleableState.On
            else -> ToggleableState.Indeterminate
        }
    val about = stringResource(R.string.select_all_of, name)
    Box(
        Modifier
            .size(Size.touchMin)
            .triStateToggleable(state, role = Role.Checkbox) { onTickAll(state != ToggleableState.On) }
            .semantics { contentDescription = about },
        Alignment.Center,
    ) { TriStateCheckbox(state, onClick = null) }
}

/** Of a copy: where the other one is that stays. */
@Composable
internal fun staysText(one: Finding): String? {
    val stays = one.stays?.place ?: return null
    return stringResource(
        R.string.stays_in,
        stays.folder.ifEmpty { stringResource(R.string.main_folder) }.let(::together),
    )
}
