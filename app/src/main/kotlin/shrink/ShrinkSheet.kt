package com.cleancore.app.shrink

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.res.stringResource
import com.cleancore.app.R
import com.cleancore.app.storage.BigNumber
import com.cleancore.app.ui.MainButton
import com.cleancore.app.ui.SideButton
import com.cleancore.app.ui.sizeText
import com.cleancore.app.ui.theme.Space

/** From the question to the smaller video. While it works, only Stop closes it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShrinkSheet(
    state: Shrink,
    onStart: () -> Unit,
    onClose: () -> Unit,
) {
    val isBusy = state is Shrink.Working
    ModalBottomSheet(
        onClose,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
        sheetGesturesEnabled = !isBusy,
        dragHandle = null,
        properties =
            ModalBottomSheetProperties(
                shouldDismissOnBackPress = !isBusy,
                shouldDismissOnClickOutside = !isBusy,
            ),
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Space.l, vertical = Space.xl),
            Arrangement.spacedBy(Space.m),
        ) {
            when (state) {
                Shrink.Reading -> Text(stringResource(R.string.loading))
                is Shrink.Ask -> Ask(state, onStart)
                is Shrink.Working -> Working(state)
                is Shrink.Done -> {
                    BigNumber(sizeText(state.before - state.after), stringResource(R.string.shrink_saved))
                    Text(stringResource(R.string.shrink_done, sizeText(state.before), sizeText(state.after)))
                }
                is Shrink.No -> Text(noText(state), style = MaterialTheme.typography.bodyLarge)
            }
            val close = if (isBusy) R.string.stop else R.string.close
            SideButton(R.drawable.ic_close, stringResource(close), onClose)
        }
    }
}

@Composable
private fun Ask(
    state: Shrink.Ask,
    onStart: () -> Unit,
) {
    BigNumber(sizeText(state.before - state.after), stringResource(R.string.shrink_would_save))
    Text(stringResource(R.string.shrink_about, sizeText(state.before), sizeText(state.after)))
    MainButton(R.drawable.ic_compress, stringResource(R.string.shrink), onStart)
}

@Composable
private fun Working(state: Shrink.Working) {
    Text(
        stringResource(R.string.shrink_working, state.percent),
        Modifier.keepScreenOn(),
        style = MaterialTheme.typography.titleLarge,
    )
    LinearProgressIndicator({ state.percent / 100f }, Modifier.fillMaxWidth())
    Text(stringResource(R.string.shrink_wait), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun noText(state: Shrink.No) =
    when (state.why) {
        WhyNot.NOT_WORTH_IT -> stringResource(R.string.shrink_not_worth)
        WhyNot.NO_SPACE -> stringResource(R.string.shrink_no_space, sizeText(state.needs))
        WhyNot.FAILED -> stringResource(R.string.shrink_failed)
    }
