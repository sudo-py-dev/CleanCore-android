package com.cleancore.app.access

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.cleancore.app.R
import com.cleancore.app.shizuku.Shizuku
import com.cleancore.app.ui.Page
import com.cleancore.app.ui.RowLine
import com.cleancore.app.ui.RowsCard
import com.cleancore.app.ui.SideButton
import com.cleancore.app.ui.SwitchRow
import com.cleancore.app.ui.theme.Space

/** Each opens a page of Android, and is false when this phone has none. */
class AccessActions(
    val onFiles: () -> Boolean = { true },
    val onUsage: () -> Boolean = { true },
    val onCache: () -> Boolean = { true },
    val onShizuku: () -> Boolean = { true },
    val onAppPage: () -> Boolean = { true },
    val onBack: () -> Unit = {},
)

/** Each switch opens the page of Android where it really is, so it never says more than what is true. */
@Composable
fun AccessScreen(
    access: Access,
    actions: AccessActions,
) = Page(stringResource(R.string.access), onBack = actions.onBack) { modifier ->
    var hasNoPage by rememberSaveable { mutableStateOf(false) } // why: Compose keeps the answer of Android in here
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = Space.l), Arrangement.spacedBy(Space.m)) {
        RowsCard {
            SwitchRow(
                R.drawable.ic_folder_managed,
                stringResource(R.string.access_files),
                stringResource(R.string.access_files_about),
                access.files,
            ) { hasNoPage = !actions.onFiles() }
            RowLine()
            SwitchRow(
                R.drawable.ic_data_usage,
                stringResource(R.string.access_usage),
                stringResource(R.string.access_usage_about),
                access.usage,
            ) { hasNoPage = !actions.onUsage() }
            RowLine()
            SwitchRow(
                R.drawable.ic_cached,
                stringResource(R.string.access_cache),
                stringResource(R.string.access_cache_about),
                access.cache,
            ) { hasNoPage = !actions.onCache() }
        }
        if (hasNoPage) Text(stringResource(R.string.access_no_screen), color = MaterialTheme.colorScheme.error)
        if (!access.cache) {
            Text(stringResource(R.string.restricted), color = MaterialTheme.colorScheme.onSurfaceVariant)
            SideButton(R.drawable.ic_android, stringResource(R.string.app_page), { hasNoPage = !actions.onAppPage() })
        }
        RowsCard {
            SwitchRow(
                R.drawable.ic_terminal,
                stringResource(R.string.shizuku),
                stringResource(shizukuAbout(access.shizuku)),
                access.shizuku == Shizuku.State.READY,
            ) { hasNoPage = !actions.onShizuku() }
        }
    }
}

private fun shizukuAbout(state: Shizuku.State) =
    when (state) {
        Shizuku.State.MISSING -> R.string.shizuku_missing
        Shizuku.State.STOPPED -> R.string.shizuku_stopped
        Shizuku.State.NOT_ALLOWED -> R.string.shizuku_ask
        Shizuku.State.READY -> R.string.shizuku_ready
    }
