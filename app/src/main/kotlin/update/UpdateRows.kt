package com.cleancore.app.update

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.cleancore.app.R
import com.cleancore.app.ui.Group
import com.cleancore.app.ui.PressRow
import com.cleancore.app.ui.RowLine
import com.cleancore.app.ui.SwitchRow

/** For Settings. */
@Composable
fun UpdateRows(
    state: UpdateState,
    onTurn: (Boolean) -> Unit,
    onLook: () -> Unit,
    onShow: () -> Unit,
) = Group(stringResource(R.string.updates)) {
    val byItself = stringResource(R.string.update_by_itself)
    SwitchRow(R.drawable.ic_sync, byItself, stringResource(R.string.update_by_itself_about), state.isOn, onTurn)
    RowLine()
    val newer = state.newer
    if (newer != null) {
        val title = stringResource(R.string.update_title, newer.version)
        PressRow(R.drawable.ic_download, title, stringResource(R.string.update_now), onClick = onShow)
    } else {
        val about =
            when (state.answer) {
                Answer.NONE -> null
                Answer.LOOKING -> R.string.update_looking
                Answer.NEWEST -> R.string.update_newest
                Answer.FAILED -> R.string.update_failed
            }
        val title = stringResource(R.string.update_look)
        PressRow(R.drawable.ic_download, title, about?.let { stringResource(it) }, onClick = onLook)
    }
}
