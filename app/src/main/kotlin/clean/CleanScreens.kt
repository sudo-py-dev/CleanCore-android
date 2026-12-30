package com.cleancore.app.clean

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleancore.app.R
import com.cleancore.app.bin.Bin
import com.cleancore.app.planet.Junk
import com.cleancore.app.planet.Planet
import com.cleancore.app.result.Problems
import com.cleancore.app.storage.BigNumber
import com.cleancore.app.storage.PlanetPage
import com.cleancore.app.storage.Used
import com.cleancore.app.storage.planetAbout
import com.cleancore.app.ui.Beside
import com.cleancore.app.ui.DeleteDialog
import com.cleancore.app.ui.MainButton
import com.cleancore.app.ui.SideButton
import com.cleancore.app.ui.dayText
import com.cleancore.app.ui.rememberFeel
import com.cleancore.app.ui.sizeText

@Composable
fun CleaningScreen(
    used: Used?,
    stage: Stage.Cleaning,
    groups: Int,
    onStop: () -> Unit,
) = PlanetPage(
    stringResource(R.string.cleaning_now),
    planet = { Planet(used?.parts.orEmpty(), Junk.found(groups), planetAbout(used), it, isWorking = true) },
    buttons = { SideButton(R.drawable.ic_close, stringResource(R.string.stop), onStop) },
) {
    LinearProgressIndicator({ stage.done.toFloat() / stage.total }, Modifier.fillMaxWidth())
    Text(
        if (stage.isStopping) {
            stringResource(R.string.scan_stopping)
        } else {
            stringResource(R.string.cleaning_steps, stage.done, stage.total)
        },
    )
}

class DoneActions(
    val onDone: () -> Unit = {},
    val onRest: () -> Unit = {},
    /** Takes what this run moved to the bin out of it, for good. */
    val onEmpty: (Long) -> Unit = {},
)

/** The rocks burn up, and then it says only what really happened. */
@Composable
fun DoneScreen(
    report: Report,
    used: Used?,
    hasRest: Boolean,
    isEmptied: Boolean,
    actions: DoneActions,
    /** What the AI does now or did. */
    ai: @Composable () -> Unit = {},
) {
    var isBurned by rememberSaveable { mutableStateOf(false) } // why: Compose keeps that the end was seen
    var asks by rememberSaveable { mutableStateOf(false) } // why: the same for the open question
    val feel = rememberFeel()
    LaunchedEffect(Unit) {
        if (!isBurned) feel.ended(isGood = report.done.isNotEmpty())
        isBurned = true
    }
    val waits = if (isEmptied) 0 else report.freedLater
    val freed = report.freedNow + report.freedLater - waits
    PlanetPage(
        stringResource(R.string.done),
        planet = { modifier ->
            val groups = report.done.distinctBy { it.group }.size
            Planet(
                used?.parts.orEmpty(),
                Junk.found(groups).copy(isBurned = isBurned),
                planetAbout(used),
                modifier,
            )
        },
        buttons = {
            val rest: @Composable (Modifier) -> Unit = {
                SideButton(R.drawable.ic_search, stringResource(R.string.see_rest), actions.onRest, it)
            }
            val empty: @Composable (Modifier) -> Unit = {
                SideButton(R.drawable.ic_delete, stringResource(R.string.empty_now), { asks = true }, it)
            }
            Beside(*listOfNotNull(rest.takeIf { hasRest }, empty.takeIf { waits > 0 }).toTypedArray())
            MainButton(R.drawable.ic_check, stringResource(R.string.done), actions.onDone)
        },
    ) {
        if (freed == 0L && waits > 0) {
            BigNumber(sizeText(waits), stringResource(R.string.in_bin))
        } else {
            BigNumber(sizeText(freed), stringResource(R.string.freed))
        }
        if (used != null) Text(stringResource(R.string.free_now, sizeText(used.free)))
        if (waits > 0 && report.batch != null) {
            val day = LocalResources.current.dayText(report.batch + Bin.KEEP_MS)
            Text(
                stringResource(R.string.more_later, sizeText(waits), day),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ai()
        Problems(report)
    }
    if (asks && report.batch != null) {
        DeleteDialog(
            pluralStringResource(R.plurals.delete_forever, report.inBin, report.inBin),
            stringResource(R.string.delete_about, sizeText(waits)),
            {
                asks = false
                actions.onEmpty(report.batch)
            },
        ) { asks = false }
    }
}
