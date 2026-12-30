package com.cleancore.app.storage

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.cleancore.app.R
import com.cleancore.app.planet.Junk
import com.cleancore.app.planet.Planet
import com.cleancore.app.planet.of
import com.cleancore.app.ui.BIG_TEXT
import com.cleancore.app.ui.Beside
import com.cleancore.app.ui.IconAction
import com.cleancore.app.ui.MainButton
import com.cleancore.app.ui.SideButton
import com.cleancore.app.ui.atEdge
import com.cleancore.app.ui.sizeText
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space
import com.cleancore.app.ui.theme.planetColors

/** Null means: not known yet. */
data class StorageState(
    val used: Used? = null,
    val hasAccess: Boolean = true,
    /** False: with one more switch it would find more. */
    val hasAll: Boolean = true,
    /** How much waits in the bin. Null: it is empty. */
    val bin: Long? = null,
    /** What the last scan found and is still there. */
    val toFree: Long? = null,
    val groups: Int = 0,
)

class StorageActions(
    val onFind: () -> Unit = {},
    val onResult: () -> Unit = {},
    val onAccess: () -> Unit = {},
    val onMore: () -> Unit = {},
    val onBin: () -> Unit = {},
    val onSettings: () -> Unit = {},
)

@Composable
fun StorageScreen(
    state: StorageState,
    actions: StorageActions,
) {
    var chosen by rememberSaveable { mutableStateOf<Part?>(null) } // why: Compose keeps the touched layer in here
    PlanetPage(
        stringResource(R.string.app_name),
        planet = { modifier ->
            Planet(
                state.used?.parts.orEmpty(),
                if (state.toFree == null) Junk.unknown else Junk.found(state.groups),
                planetAbout(state.used),
                modifier,
                chosen = chosen,
                onPart = { chosen = if (it == chosen) null else it },
            )
        },
        action = {
            IconAction(
                R.drawable.ic_settings,
                stringResource(R.string.settings),
                Modifier.atEdge(end = true),
                actions.onSettings,
            )
        },
        buttons = {
            if (state.hasAccess) {
                // Here and not in the words: those can be longer than the screen, and the bin has to be in sight
                val bin: @Composable (Modifier) -> Unit = {
                    SideButton(R.drawable.ic_delete, binText(state.bin), actions.onBin, it)
                }
                val again: @Composable (Modifier) -> Unit = {
                    SideButton(R.drawable.ic_refresh, stringResource(R.string.scan_again), actions.onFind, it)
                }
                val more: @Composable (Modifier) -> Unit = {
                    SideButton(R.drawable.ic_cached, stringResource(R.string.find_more), actions.onMore, it)
                }
                when {
                    state.toFree != null -> Beside(bin, again)
                    state.hasAll -> bin(Modifier)
                    else -> Beside(bin, more)
                }
            }
            when {
                !state.hasAccess ->
                    MainButton(R.drawable.ic_shield, stringResource(R.string.give_access), actions.onAccess)
                state.toFree == null ->
                    MainButton(R.drawable.ic_search, stringResource(R.string.find_junk), actions.onFind)
                else ->
                    MainButton(
                        R.drawable.ic_mop,
                        stringResource(R.string.see_result, sizeText(state.toFree)),
                        actions.onResult,
                    )
            }
        },
    ) {
        state.used?.let { used ->
            BigNumber(sizeText(used.free), stringResource(R.string.free_of, sizeText(used.total)))
            if (used.parts.isNotEmpty()) Legend(used, chosen)
        }
        if (!state.hasAccess) {
            Text(stringResource(R.string.access_needed), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun planetAbout(used: Used?): String =
    if (used == null) "" else stringResource(R.string.planet_about, sizeText(used.free), sizeText(used.total))

@Composable
private fun binText(bin: Long?): String =
    if (bin == null) stringResource(R.string.bin) else stringResource(R.string.bin_with, sizeText(bin))

/** What each color of the planet is. The same numbers are here as text, so nobody has to guess from a picture. */
@Composable
private fun Legend(
    used: Used,
    chosen: Part?,
) {
    val shown = Part.entries.filter { it != Part.APPS || used.knowsApps }.asReversed()
    val inLine = if (LocalDensity.current.fontScale >= BIG_TEXT) 1 else 2
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        shown.chunked(inLine).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(Space.l)) {
                line.forEach { LegendPart(it, used, isQuiet = chosen != null && chosen != it, Modifier.weight(1f)) }
                if (line.size < inLine) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LegendPart(
    part: Part,
    used: Used,
    isQuiet: Boolean,
    modifier: Modifier,
) = Row(
    modifier.semantics(mergeDescendants = true) {},
    Arrangement.spacedBy(Space.s),
    Alignment.CenterVertically,
) {
    val colors = MaterialTheme.colorScheme
    val words by animateColorAsState(if (isQuiet) colors.onSurfaceVariant else colors.onSurface, label = "words")
    val dot = planetColors.of(part)
    Box(Modifier.size(Size.dot).background(if (isQuiet) colors.outlineVariant else dot, CircleShape))
    val name = if (part == Part.SYSTEM && !used.knowsApps) R.string.part_apps_and_system else part.label
    Text(
        stringResource(name),
        Modifier.weight(1f).padding(end = Space.xs),
        color = colors.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(sizeText(used.parts[part] ?: 0), color = words, style = MaterialTheme.typography.titleSmall)
}
