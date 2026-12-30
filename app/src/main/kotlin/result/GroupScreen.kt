package com.cleancore.app.result

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleancore.app.R
import com.cleancore.app.clean.CleanupState
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import com.cleancore.app.ui.FileRow
import com.cleancore.app.ui.ListHeader
import com.cleancore.app.ui.MainButton
import com.cleancore.app.ui.Page
import com.cleancore.app.ui.PictureOf
import com.cleancore.app.ui.RowLine
import com.cleancore.app.ui.dayText
import com.cleancore.app.ui.sizeText
import com.cleancore.app.ui.theme.Corner
import com.cleancore.app.ui.theme.Space
import com.cleancore.app.ui.together

class GroupActions(
    val onTick: (String, Boolean) -> Unit = { _, _ -> },
    val onTickAll: (Boolean) -> Unit = {},
    val onClean: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onOpen: (Finding) -> Boolean = { true },
    val onLeaveAlone: (Finding) -> Unit = {},
    val onBack: () -> Unit = {},
)

/** All that was found of one kind. What it is and why stands under each name. */
@Composable
fun GroupScreen(
    group: Group,
    state: CleanupState,
    actions: GroupActions,
    picture: PictureOf,
) {
    val found = state.found.filter { it.group == group }
    val ticked = found.filter { it.id in state.ticked }
    var shown by rememberSaveable { mutableStateOf<String?>(null) } // why: Compose keeps the open file in here
    Page(
        stringResource(group.label),
        onBack = actions.onBack,
        bottom = {
            Moved(state.moved, actions.onUndo)
            val size = sizeText(ticked.sumOf { it.size })
            val text = if (group.isGone) R.string.delete_now else R.string.move_to_bin
            MainButton(
                R.drawable.ic_delete,
                if (ticked.isEmpty()) stringResource(R.string.nothing_ticked) else stringResource(text, size),
                actions.onClean,
                enabled = ticked.isNotEmpty(),
            )
        },
    ) { modifier ->
        LazyColumn(modifier, contentPadding = PaddingValues(bottom = Space.s)) {
            item {
                ListHeader(
                    stringResource(if (group.isGone) R.string.goes_now else R.string.goes_bin),
                    isAll = ticked.size == found.size,
                    actions.onTickAll,
                )
            }
            itemsIndexed(found, key = { _, one -> one.id }) { index, one ->
                InCard(index, found.size, Modifier.animateItem()) {
                    FileRow(
                        one.place,
                        one.id,
                        one.isFolder,
                        one.size,
                        about(one),
                        one.id in state.ticked,
                        { actions.onTick(one.id, it) },
                        { shown = one.id },
                        picture,
                    )
                }
            }
        }
    }
    found.find { it.id == shown }?.let { one ->
        val leaveAlone = {
            shown = null
            actions.onLeaveAlone(one)
        }
        FileSheet(one, why(one), picture, { actions.onOpen(one) }, leaveAlone.takeIf { one.home != null }) {
            shown =
                null
        }
    }
}

/** A row of a long list, so that all of them together look like one card. */
@Composable
fun InCard(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    row: @Composable () -> Unit,
) {
    val round = CornerSize(Corner.card)
    val flat = CornerSize(0)
    val top = if (index == 0) round else flat
    val bottom = if (index == count - 1) round else flat
    Surface(
        modifier.fillMaxWidth(),
        RoundedCornerShape(top, top, bottom, bottom),
        MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column {
            if (index > 0) RowLine()
            row()
        }
    }
}

@Composable
private fun about(one: Finding): String {
    val day = LocalResources.current.dayText(one.changed, hasYear = true)
    val files = if (one.files > 0) pluralStringResource(R.plurals.files, one.files, one.files) + "  " else ""
    return "$files$day\n${why(one)}"
}

@Composable
internal fun why(one: Finding): String {
    val stays = one.stays?.place ?: return stringResource(one.why.label)
    return stringResource(one.why.label, stays.folder.ifEmpty { stringResource(R.string.main_folder) }.let(::together))
}
