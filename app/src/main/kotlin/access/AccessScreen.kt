package com.cleancore.app.access

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.cleancore.app.ui.Page
import com.cleancore.app.ui.RowLine
import com.cleancore.app.ui.RowsCard
import com.cleancore.app.ui.SwitchRow
import com.cleancore.app.ui.theme.Space

/** Each switch opens the page of Android where it really is, so it never says more than what is true. */
@Composable
fun AccessScreen(
    access: Access,
    onFiles: () -> Boolean,
    onUsage: () -> Boolean,
    onBack: () -> Unit,
) = Page(stringResource(R.string.access), onBack = onBack) { modifier ->
    var hasNoPage by rememberSaveable { mutableStateOf(false) } // why: Compose keeps the answer of Android in here
    Column(modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m)) {
        RowsCard {
            SwitchRow(
                R.drawable.ic_folder_managed,
                stringResource(R.string.access_files),
                stringResource(R.string.access_files_about),
                access.files,
            ) { hasNoPage = !onFiles() }
            RowLine()
            SwitchRow(
                R.drawable.ic_data_usage,
                stringResource(R.string.access_usage),
                stringResource(R.string.access_usage_about),
                access.usage,
            ) { hasNoPage = !onUsage() }
        }
        if (hasNoPage) Text(stringResource(R.string.access_no_screen), color = MaterialTheme.colorScheme.error)
    }
}
