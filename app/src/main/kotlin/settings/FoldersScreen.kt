package com.cleancore.app.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.cleancore.app.R
import com.cleancore.app.ui.IconAction
import com.cleancore.app.ui.MainButton
import com.cleancore.app.ui.Page
import com.cleancore.app.ui.RowLine
import com.cleancore.app.ui.RowsCard
import com.cleancore.app.ui.atEdge
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space
import com.cleancore.app.ui.together

/** [shown] is the way as people know it, without the start that is the same for all. */
class AloneFolder(
    val path: String,
    val shown: String,
)

fun aloneFolders(
    paths: Set<String>,
    roots: List<String>,
) = paths.sorted().map { path ->
    AloneFolder(path, roots.find { path.startsWith("$it/") }?.let { path.removePrefix("$it/") } ?: path)
}

@Composable
fun FoldersScreen(
    folders: List<AloneFolder>,
    wasRefused: Boolean,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    onBack: () -> Unit,
) = Page(
    stringResource(R.string.folders_alone),
    onBack = onBack,
    bottom = {
        if (wasRefused) Text(stringResource(R.string.cannot_add_folder), color = MaterialTheme.colorScheme.error)
        MainButton(R.drawable.ic_add, stringResource(R.string.add_folder), onAdd)
    },
) { modifier ->
    Column(modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m)) {
        Text(stringResource(R.string.folders_alone_about), color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (folders.isEmpty()) return@Column
        RowsCard {
            folders.forEachIndexed { index, folder ->
                if (index > 0) RowLine()
                Row(
                    Modifier.heightIn(min = Size.row).padding(horizontal = Space.l, vertical = Space.xs),
                    Arrangement.spacedBy(Space.m),
                    Alignment.CenterVertically,
                ) {
                    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
                    Icon(painterResource(R.drawable.ic_folder), null, Modifier.size(Size.icon), quiet)
                    Text(together(folder.shown), Modifier.weight(1f))
                    IconAction(
                        R.drawable.ic_close,
                        stringResource(R.string.remove_folder, together(folder.shown)),
                        Modifier.atEdge(end = true),
                    ) { onRemove(folder.path) }
                }
            }
        }
    }
}
