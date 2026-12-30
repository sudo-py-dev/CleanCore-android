package com.cleancore.app.result

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import com.cleancore.app.R
import com.cleancore.app.clean.CleanupState
import com.cleancore.app.clean.Stage
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Kind
import com.cleancore.app.scan.reasonsOf
import com.cleancore.app.ui.MainButton
import com.cleancore.app.ui.Page
import com.cleancore.app.ui.PictureOf
import com.cleancore.app.ui.SideButton
import com.cleancore.app.ui.rememberFeel
import com.cleancore.app.ui.sizeText
import kotlinx.coroutines.launch

class KindActions(
    val onTick: (Set<String>, Boolean) -> Unit = { _, _ -> },
    val onClean: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onOpen: (Finding) -> Boolean = { true },
    /** Not null: a switch of Android is still off, and without it none of these can go. */
    val onAllow: (() -> Unit)? = null,
    val onShrink: (Finding) -> Unit = {},
    /** Null: this Android cannot keep the data of an app that goes. */
    val onArchive: ((Finding) -> Unit)? = null,
    val onLeaveAlone: (Finding) -> Unit = {},
    /** All of it went. */
    val onEmpty: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** The files of one type, sorted by the reason why they could go. They come out of the rock that broke at [from]. */
@Composable
fun KindScreen(
    kind: Kind,
    state: CleanupState,
    from: Offset?,
    actions: KindActions,
    picture: PictureOf,
) {
    val flight = rememberFlight(from)
    val scope = rememberCoroutineScope()
    val feel = rememberFeel()
    var shown by rememberSaveable { mutableStateOf<String?>(null) } // why: Compose keeps the open file in here
    val cleaning = state.stage as? Stage.Cleaning
    val going = flight.going
    val found = going?.found ?: if (cleaning == null) state.found else state.found - state.chosen.toSet()
    val reasons = remember(found, kind) { found.reasonsOf(kind) }
    val chosen = going?.chosen ?: state.chosen.filter { it.kind == kind }
    val ticked = going?.ids ?: state.ticked
    val isEmpty = reasons.isEmpty() && cleaning == null && going == null
    LaunchedEffect(isEmpty) { if (isEmpty) actions.onEmpty() }
    Page(
        stringResource(kind.label),
        onBack = actions.onBack,
        bottom = {
            // First they go into the button, then it says so
            if (going == null) Moved(state.moved, actions.onUndo)
            if (actions.onAllow != null) {
                Text(stringResource(R.string.cache_needs), color = MaterialTheme.colorScheme.onSurfaceVariant)
                MainButton(R.drawable.ic_accessibility_new, stringResource(R.string.cache_allow), actions.onAllow)
            } else if (cleaning != null && going == null) {
                LinearProgressIndicator({ cleaning.done.toFloat() / cleaning.total }, Modifier.fillMaxWidth())
                SideButton(R.drawable.ic_close, stringResource(R.string.stop), actions.onStop)
            } else {
                CleanButton(kind, chosen.sumOf { it.size }, chosen.isNotEmpty(), flight) {
                    scope.launch { flight.leave(Going(state.found, chosen)) }
                    actions.onClean()
                }
            }
        },
    ) { inside ->
        KindFiles(
            kind,
            reasons,
            ticked,
            flight,
            { ids, isOn ->
                feel.turned(isOn)
                actions.onTick(ids, isOn)
            },
            { shown = it.id },
            picture,
            inside,
        )
    }
    state.found.find { it.id == shown }?.let { one ->
        val leaveAlone = {
            shown = null
            actions.onLeaveAlone(one)
        }
        val archive = {
            shown = null
            actions.onArchive?.invoke(one) ?: Unit
        }
        val shrink = {
            shown = null
            actions.onShrink(one)
        }
        val sheet =
            SheetActions(
                { actions.onOpen(one) },
                leaveAlone.takeIf { one.home != null },
                shrink.takeIf { one.kind == Kind.VIDEOS && one.group != Group.COPIES },
                archive.takeIf { one.group == Group.UNUSED && actions.onArchive != null },
            ) { shown = null }
        FileSheet(one, picture, sheet)
    }
}

/** It comes up when the first file is chosen, and says how much that is. */
@Composable
private fun CleanButton(
    kind: Kind,
    size: Long,
    isOn: Boolean,
    flight: Flight,
    onClick: () -> Unit,
) = AnimatedVisibility(
    isOn,
    Modifier.onGloballyPositioned { flight.target = it.boundsInRoot().center },
    enter = fadeIn() + expandVertically() + slideInVertically { it },
    exit = fadeOut() + shrinkVertically() + slideOutVertically { it },
) {
    // While it goes down again nothing is chosen, and it still says what it was
    val last = remember { mutableLongStateOf(size) }
    if (size > 0) last.longValue = size
    val said = sizeText(if (isOn) size else last.longValue)
    val text = stringResource(if (kind.isGone) R.string.delete_now else R.string.move_to_bin, said)
    Box { MainButton(R.drawable.ic_delete, text, { if (flight.going == null) onClick() }) }
}
