package com.cleancore.app.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.cleancore.app.R
import com.cleancore.app.clean.CleanupState
import com.cleancore.app.planet.Junk
import com.cleancore.app.planet.Planet
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import com.cleancore.app.storage.BigNumber
import com.cleancore.app.storage.Used
import com.cleancore.app.storage.planetAbout
import com.cleancore.app.ui.BIG_TEXT
import com.cleancore.app.ui.MainButton
import com.cleancore.app.ui.Message
import com.cleancore.app.ui.Page
import com.cleancore.app.ui.RowLine
import com.cleancore.app.ui.RowsCard
import com.cleancore.app.ui.sizeText
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space

class ResultActions(
    val onOpen: (Group) -> Unit = {},
    val onTickAll: (Group, Boolean) -> Unit = { _, _ -> },
    val onClean: () -> Unit = {},
    val onScan: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onBack: () -> Unit = {},
)

@Composable
fun ResultScreen(
    state: CleanupState,
    used: Used?,
    isWhole: Boolean,
    actions: ResultActions,
) {
    val ticked = state.chosen.sumOf { it.size }
    Page(
        stringResource(R.string.result),
        onBack = actions.onBack,
        bottom = {
            Moved(state.moved, actions.onUndo)
            if (state.found.isEmpty()) {
                MainButton(R.drawable.ic_refresh, stringResource(R.string.scan_again), actions.onScan)
            } else {
                val text =
                    if (state.ticked.isEmpty()) {
                        stringResource(R.string.nothing_ticked)
                    } else {
                        stringResource(R.string.clean_size, sizeText(ticked))
                    }
                MainButton(R.drawable.ic_mop, text, actions.onClean, enabled = state.ticked.isNotEmpty())
            }
        },
    ) { modifier ->
        if (state.found.isEmpty()) {
            Message(R.drawable.ic_check, stringResource(R.string.nothing_found), modifier)
        } else {
            Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = Space.s)) {
                Sum(state.found, used)
                if (!isWhole) {
                    Text(stringResource(R.string.stopped_scan), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val groups = state.found.groupBy { it.group }
                val (safe, others) = Group.entries.filter { it in groups }.partition { it.isSafe }
                Groups(stringResource(R.string.safe_to_clean), safe, groups, state.ticked, actions)
                Groups(stringResource(R.string.you_check), others, groups, state.ticked, actions)
            }
        }
    }
}

/** The total, with the small planet beside it. With big text the planet leaves its place to the words. */
@Composable
private fun Sum(
    found: List<Finding>,
    used: Used?,
) = Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    BigNumber(sizeText(found.sumOf { it.size }), stringResource(R.string.to_free), Modifier.weight(1f))
    if (LocalDensity.current.fontScale < BIG_TEXT) {
        val groups = found.distinctBy { it.group }.size
        Planet(
            used?.parts.orEmpty(),
            Junk.found(groups),
            planetAbout(used),
            Modifier.weight(1f).height(Size.planetSmall),
        )
    }
}

@Composable
private fun Groups(
    title: String,
    shown: List<Group>,
    all: Map<Group, List<Finding>>,
    ticked: Set<String>,
    actions: ResultActions,
) {
    if (shown.isEmpty()) return
    val most = all.values.maxOf { group -> group.sumOf { it.size } }.coerceAtLeast(1)
    val sum = shown.sumOf { group -> all.getValue(group).sumOf { it.size } }
    Row(
        Modifier.fillMaxWidth().padding(start = Space.xs, end = Space.xs, top = Space.l, bottom = Space.s),
        Arrangement.spacedBy(Space.m),
    ) {
        val style = MaterialTheme.typography.titleMedium
        Text(title, Modifier.weight(1f).semantics { heading() }, style = style)
        Text(sizeText(sum), style = style)
    }
    RowsCard {
        shown.sortedByDescending { group -> all.getValue(group).sumOf { it.size } }.forEachIndexed { index, group ->
            if (index > 0) RowLine()
            GroupRow(group, all.getValue(group), ticked, most, actions)
        }
    }
}
