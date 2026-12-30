package com.cleancore.app.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleancore.app.R
import com.cleancore.app.clean.CleanupState
import com.cleancore.app.clean.Looking
import com.cleancore.app.ui.IconAction
import com.cleancore.app.ui.atEdge
import com.cleancore.app.ui.theme.Space

/** The AI is slower than the scan, and nobody has to wait for it. At the end it says what it did, also when that is nothing. */
@Composable
fun AiLine(
    state: CleanupState,
    onStop: (() -> Unit)? = null,
) {
    val looked = state.looked
    when {
        state.looking != null -> AtWork(state.looking, onStop)
        looked == null -> Unit
        looked.hasFailed -> Quiet(stringResource(R.string.looked_failed))
        looked.photos == 0 -> Quiet(stringResource(R.string.looked_at_none))
        else -> Quiet(stringResource(R.string.looked_at, looked.photos, looked.found))
    }
}

@Composable
private fun AtWork(
    looking: Looking,
    onStop: (() -> Unit)?,
) = Row(verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f), Arrangement.spacedBy(Space.xs)) {
        Quiet(stringResource(R.string.looking_at_photos, looking.done, looking.total))
        LinearProgressIndicator({ looking.done.toFloat() / looking.total.coerceAtLeast(1) }, Modifier.fillMaxWidth())
    }
    if (onStop != null) {
        IconAction(R.drawable.ic_close, stringResource(R.string.stop), Modifier.atEdge(end = true), onStop)
    }
}

@Composable
private fun Quiet(text: String) =
    Text(
        text,
        Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
