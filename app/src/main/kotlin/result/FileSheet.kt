package com.cleancore.app.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.cleancore.app.R
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Kinds
import com.cleancore.app.scan.isApp
import com.cleancore.app.ui.Picture
import com.cleancore.app.ui.PictureOf
import com.cleancore.app.ui.SideButton
import com.cleancore.app.ui.dayText
import com.cleancore.app.ui.iconOf
import com.cleancore.app.ui.sizeText
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space
import com.cleancore.app.ui.together
import com.cleancore.app.ui.withBreaks

class SheetActions(
    val onOpen: () -> Boolean = { true },
    /** Null at the top of the storage: that folder is everything. */
    val onLeaveAlone: (() -> Unit)? = null,
    /** Only for a video: makes it smaller. */
    val onShrink: (() -> Unit)? = null,
    /** Only for an app, and only when Android can do it. */
    val onArchive: (() -> Unit)? = null,
    val onClose: () -> Unit = {},
)

/** One file, big, with all that is known about it. So nobody has to delete something without a look. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileSheet(
    one: Finding,
    picture: PictureOf,
    actions: SheetActions,
) {
    val state = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    ModalBottomSheet(
        actions.onClose,
        sheetState = state,
        // As wide as a finger needs
        dragHandle = { BottomSheetDefaults.DragHandle(Modifier.padding(horizontal = Space.s)) },
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Space.l).padding(bottom = Space.l),
            Arrangement.spacedBy(Space.m),
        ) {
            About(one, picture)
            Buttons(one, actions)
        }
    }
}

@Composable
private fun About(
    one: Finding,
    picture: PictureOf,
) {
    if (one.place.ending in Kinds.pictures + Kinds.videos) {
        Picture(
            one.id,
            iconOf(one.place, one.isFolder),
            Modifier.fillMaxWidth().height(Size.preview),
            ContentScale.Fit,
        ) { picture(one.id, Size.preview) }
    }
    Text(together(withBreaks(one.name)), style = MaterialTheme.typography.titleLarge)
    val day = if (one.group == Group.CACHE) "" else LocalResources.current.dayText(one.changed, hasYear = true)
    Text("${sizeText(one.size)}  $day".trim())
    Text("${stringResource(one.why.label)}. ${stringResource(one.why.about)}.")
    staysText(one)?.let { Text(it) }
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Text(together(withBreaks(one.place.inside)), color = quiet, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun Buttons(
    one: Finding,
    actions: SheetActions,
) {
    var isRefused by remember(one.id) { mutableStateOf(false) } // why: Compose keeps the answer of Android in here
    if (isRefused) Text(stringResource(R.string.cannot_open), color = MaterialTheme.colorScheme.error)
    if (!one.isFolder) {
        val text = if (one.place.isApp) R.string.app_page_of else R.string.open_file
        SideButton(R.drawable.ic_open_in_new, stringResource(text), { isRefused = !actions.onOpen() })
    }
    if (actions.onShrink != null) {
        SideButton(R.drawable.ic_compress, stringResource(R.string.shrink), actions.onShrink)
    }
    if (actions.onArchive != null) {
        SideButton(R.drawable.ic_mobile_arrow_down, stringResource(R.string.archive), actions.onArchive)
    }
    if (actions.onLeaveAlone != null) {
        SideButton(R.drawable.ic_block, stringResource(R.string.leave_alone), actions.onLeaveAlone)
    }
}
