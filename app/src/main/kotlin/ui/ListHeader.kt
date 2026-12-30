package com.cleancore.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import com.cleancore.app.R
import com.cleancore.app.ui.theme.Space

/** What happens with the ticked files, and a way to tick all. It is the top of the list, so the list has more room. */
@Composable
fun ListHeader(
    about: String,
    isAll: Boolean,
    onTickAll: (Boolean) -> Unit,
) {
    val words =
        @Composable { modifier: Modifier ->
            Text(about, modifier, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    val button =
        @Composable { modifier: Modifier ->
            QuietButton(
                stringResource(if (isAll) R.string.select_none else R.string.select_all),
                { onTickAll(!isAll) },
                modifier,
                if (isAll) R.drawable.ic_deselect else R.drawable.ic_select_all,
            )
        }
    if (LocalDensity.current.fontScale >= BIG_TEXT) {
        Column {
            words(Modifier)
            button(Modifier.fillMaxWidth())
        }
    } else {
        Row(Modifier.fillMaxWidth().padding(bottom = Space.xs), verticalAlignment = Alignment.CenterVertically) {
            words(Modifier.weight(1f))
            button(Modifier)
        }
    }
}
