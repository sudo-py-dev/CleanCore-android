package com.cleancore.app.result

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.cleancore.app.R
import com.cleancore.app.clean.Problem
import com.cleancore.app.clean.Report
import com.cleancore.app.ui.BIG_TEXT
import com.cleancore.app.ui.QuietButton
import com.cleancore.app.ui.RowsCard
import com.cleancore.app.ui.sizeText
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space
import com.cleancore.app.ui.withBreaks

/** What just went to the bin, with the way back. It stands above the main button and covers nothing. */
@Composable
fun Moved(
    report: Report?,
    onUndo: () -> Unit,
) {
    if (report == null) return
    RowsCard(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        val undo =
            @Composable { modifier: Modifier ->
                if (report.inBin > 0) {
                    QuietButton(stringResource(R.string.undo), onUndo, modifier, R.drawable.ic_undo)
                }
            }
        if (LocalDensity.current.fontScale >= BIG_TEXT) {
            News(report, Modifier.padding(horizontal = Space.l, vertical = Space.s))
            undo(Modifier.fillMaxWidth())
        } else {
            Row(Modifier.heightIn(min = Size.touchMin), verticalAlignment = Alignment.CenterVertically) {
                News(report, Modifier.weight(1f).padding(horizontal = Space.l, vertical = Space.s))
                undo(Modifier)
            }
        }
    }
}

@Composable
private fun News(
    report: Report,
    modifier: Modifier,
) = Column(modifier) {
    val gone = report.done.size - report.inBin
    if (gone > 0) Text(pluralStringResource(R.plurals.deleted, gone, gone))
    if (report.inBin > 0) Text(stringResource(R.string.moved, sizeText(report.freedLater)))
    Problems(report)
}

/** So many names are enough to know what it is about. */
private const val SHOWN = 2

/** What is still there, and why. */
@Composable
fun Problems(report: Report) =
    Column {
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        for ((problem, all) in report.problems.groupBy({ it.second }, { it.first.name })) {
            val text =
                when (problem) {
                    Problem.CHANGED -> R.plurals.changed_stayed
                    Problem.REFUSED -> R.plurals.refused_stayed
                    Problem.GONE -> R.plurals.gone_before
                    Problem.KEPT -> R.plurals.you_kept
                    Problem.CACHE -> R.plurals.cache_stayed
                }
            Text(pluralStringResource(text, all.size, all.size), color = color)
            if (problem != Problem.GONE) {
                val names = all.take(SHOWN).joinToString()
                Text(withBreaks(names), color = color, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (report.done.isEmpty()) Text(stringResource(R.string.nothing_went), color = color)
    }
