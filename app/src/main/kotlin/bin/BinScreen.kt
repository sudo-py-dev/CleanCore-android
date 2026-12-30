package com.cleancore.app.bin

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.cleancore.app.R
import com.cleancore.app.ui.Beside
import com.cleancore.app.ui.Centered
import com.cleancore.app.ui.DeleteDialog
import com.cleancore.app.ui.FileRow
import com.cleancore.app.ui.InCard
import com.cleancore.app.ui.LateLoading
import com.cleancore.app.ui.ListHeader
import com.cleancore.app.ui.Message
import com.cleancore.app.ui.Page
import com.cleancore.app.ui.PictureOf
import com.cleancore.app.ui.SideButton
import com.cleancore.app.ui.sizeText
import com.cleancore.app.ui.theme.Space

class BinActions(
    val onTick: (String, Boolean) -> Unit = { _, _ -> },
    val onTickAll: (Boolean) -> Unit = {},
    val onRestore: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** Choose files, then bring them back or let them go. */
@Composable
fun BinScreen(
    state: BinState,
    now: Long,
    actions: BinActions,
    picture: PictureOf,
) {
    var asks by rememberSaveable { mutableStateOf(false) } // why: Compose keeps the open question in here
    val files = state.files
    val chosen = state.chosen
    val size = chosen.sumOf { it.size }
    Page(
        stringResource(R.string.bin),
        onBack = actions.onBack,
        bottom = {
            News(state.news)
            if (!files.isNullOrEmpty()) BinButtons(state, size, actions) { asks = true }
        },
    ) { modifier ->
        when {
            state.hasFailed -> Message(R.drawable.ic_error, stringResource(R.string.bin_failed), modifier)
            files == null -> Centered(modifier) { LateLoading(stringResource(R.string.loading)) }
            files.isEmpty() -> Message(R.drawable.ic_delete, stringResource(R.string.bin_nothing), modifier)
            else ->
                LazyColumn(modifier, contentPadding = PaddingValues(bottom = Space.s)) {
                    item {
                        val isAll = chosen.size == files.size
                        ListHeader(stringResource(R.string.bin_about), isAll, actions.onTickAll)
                    }
                    itemsIndexed(files, key = { _, one -> one.path }) { index, one ->
                        InCard(index, files.size, Modifier.animateItem()) {
                            val days = one.daysLeft(now).toInt()
                            FileRow(
                                one.home.name,
                                one.home,
                                one.path,
                                isFolder = false,
                                one.size,
                                pluralStringResource(R.plurals.days_left, days, days),
                                one.path in state.ticked,
                                { actions.onTick(one.path, it) },
                                onShow = null,
                                picture,
                            )
                        }
                    }
                }
        }
    }
    if (asks) {
        DeleteDialog(
            pluralStringResource(R.plurals.delete_forever, chosen.size, chosen.size),
            stringResource(R.string.delete_about, sizeText(size)),
            {
                asks = false
                actions.onDelete()
            },
        ) { asks = false }
    }
}

@Composable
private fun BinButtons(
    state: BinState,
    size: Long,
    actions: BinActions,
    onAsk: () -> Unit,
) {
    val isOn = state.ticked.isNotEmpty() && !state.isBusy
    val restore = stringResource(if (isOn) R.string.restore_count else R.string.restore, sizeText(size))
    val delete = stringResource(if (isOn) R.string.delete_count else R.string.delete, sizeText(size))
    Beside(
        { SideButton(R.drawable.ic_restore, restore, actions.onRestore, it, isOn) },
        { SideButton(R.drawable.ic_delete, delete, onAsk, it, isOn) },
    )
}

@Composable
private fun News(news: BinNews?) {
    if (news == null) return
    Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
        if (news.restored > 0) Text(pluralStringResource(R.plurals.restored, news.restored, news.restored))
        if (news.deleted > 0) Text(pluralStringResource(R.plurals.deleted, news.deleted, news.deleted))
        if (news.refused > 0) Text(pluralStringResource(R.plurals.refused_stayed, news.refused, news.refused))
    }
}
