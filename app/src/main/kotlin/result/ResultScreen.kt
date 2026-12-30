package com.cleancore.app.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.cleancore.app.R
import com.cleancore.app.clean.CleanupState
import com.cleancore.app.clean.Looking
import com.cleancore.app.rocks.Rock
import com.cleancore.app.rocks.RockMemory
import com.cleancore.app.rocks.Rocks
import com.cleancore.app.rocks.rocksOf
import com.cleancore.app.scan.Kind
import com.cleancore.app.storage.BigNumber
import com.cleancore.app.ui.BIG_TEXT
import com.cleancore.app.ui.IconAction
import com.cleancore.app.ui.MainButton
import com.cleancore.app.ui.Message
import com.cleancore.app.ui.Page
import com.cleancore.app.ui.RowLine
import com.cleancore.app.ui.RowsCard
import com.cleancore.app.ui.atEdge
import com.cleancore.app.ui.counted
import com.cleancore.app.ui.isWide
import com.cleancore.app.ui.sizeText
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space

class ResultActions(
    val onOpen: (Kind) -> Unit = {},
    val onClean: () -> Unit = {},
    val onScan: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onStopLook: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** What was found, by type. Each type is a rock, and a rock opens into its files. */
@Composable
fun ResultScreen(
    state: CleanupState,
    isWhole: Boolean,
    memory: RockMemory,
    actions: ResultActions,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val rocks = remember(state.found, state.ticked) { rocksOf(state.found, state.ticked) }
    val isBigText = LocalDensity.current.fontScale >= BIG_TEXT
    val isBeside = isWide && !isBigText && rocks.isNotEmpty()
    Row {
        if (isBeside) {
            val room = Modifier.weight(1f).fillMaxHeight().windowInsetsPadding(WindowInsets.safeDrawing)
            Rocks(rocks, memory, actions.onOpen, room.padding(Space.s))
        }
        Page(
            stringResource(R.string.result),
            Modifier.weight(1f),
            onBack = actions.onBack,
            bottom = { Bottom(state, actions) },
        ) { inside ->
            when {
                rocks.isEmpty() -> Message(R.drawable.ic_check, stringResource(R.string.nothing_found), inside)
                isBeside -> Column(inside.verticalScroll(rememberScrollState())) { Sum(rocks, memory, isWhole) }
                isBigText ->
                    Column(inside.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m)) {
                        Sum(rocks, memory, isWhole)
                        KindRows(rocks, actions.onOpen)
                    }
                else -> SumAndRocks(rocks, memory, isWhole, actions.onOpen, inside)
            }
        }
    }
}

/** So many rocks are still easy to read in a low place. */
private const val FEW = 3

/** The rocks have all the room that the words leave. On a low screen the page scrolls. */
@Composable
private fun SumAndRocks(
    rocks: List<Rock>,
    memory: RockMemory,
    isWhole: Boolean,
    onOpen: (Kind) -> Unit,
    modifier: Modifier,
) = BoxWithConstraints(modifier) {
    val high = maxHeight
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Column(Modifier.heightIn(min = high), Arrangement.SpaceBetween) {
            Sum(rocks, memory, isWhole)
            val least = if (rocks.size <= FEW) Size.rockFieldOfFew else Size.rockField
            val room = (high - Size.aboveRocks).coerceIn(least, Size.rockFieldMost)
            Rocks(rocks, memory, onOpen, Modifier.fillMaxWidth().padding(top = Space.m).height(room))
            Box(Modifier)
        }
    }
}

@Composable
private fun Sum(
    rocks: List<Rock>,
    memory: RockMemory,
    isWhole: Boolean,
) = Column {
    val size = rocks.sumOf { it.size }
    val before = remember { memory.sizes.values.sum() }
    val about = stringResource(R.string.by_type)
    val spoken = "${sizeText(size)} $about"
    // Read once, and not at each step while it counts
    BigNumber(
        sizeText(counted(size, before)),
        about,
        Modifier.clearAndSetSemantics { contentDescription = spoken },
    )
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    if (!isWhole) Text(stringResource(R.string.stopped_scan), color = quiet)
    // With big text there are rows and no rocks
    if (LocalDensity.current.fontScale < BIG_TEXT) {
        Text(stringResource(R.string.rocks_about), color = quiet, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun KindRows(
    rocks: List<Rock>,
    onOpen: (Kind) -> Unit,
) = RowsCard {
    rocks.forEachIndexed { index, rock ->
        if (index > 0) RowLine()
        KindRow(rock) { onOpen(rock.kind) }
    }
}

/** The AI is slower than the scan, and nobody has to wait for it. */
@Composable
private fun LookingLine(
    looking: Looking,
    onStop: () -> Unit,
) = Row(verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f), Arrangement.spacedBy(Space.xs)) {
        Text(
            stringResource(R.string.looking_at_photos, looking.done, looking.total),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        LinearProgressIndicator({ looking.done.toFloat() / looking.total.coerceAtLeast(1) }, Modifier.fillMaxWidth())
    }
    IconAction(R.drawable.ic_close, stringResource(R.string.stop), Modifier.atEdge(end = true), onStop)
}

@Composable
private fun Bottom(
    state: CleanupState,
    actions: ResultActions,
) {
    Moved(state.moved, actions.onUndo)
    state.looking?.let { LookingLine(it, actions.onStopLook) }
    if (state.found.isEmpty()) {
        MainButton(R.drawable.ic_refresh, stringResource(R.string.scan_again), actions.onScan)
    } else {
        val isOn = state.ticked.isNotEmpty()
        val size = sizeText(state.chosen.sumOf { it.size })
        val text = if (isOn) stringResource(R.string.clean_size, size) else stringResource(R.string.nothing_ticked)
        MainButton(R.drawable.ic_mop, text, actions.onClean, enabled = isOn)
    }
}
