package com.cleancore.app.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.cleancore.app.BuildConfig
import com.cleancore.app.R
import com.cleancore.app.ui.Group
import com.cleancore.app.ui.Page
import com.cleancore.app.ui.PressRow
import com.cleancore.app.ui.RowLine
import com.cleancore.app.ui.theme.Corner
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space

const val REPOSITORY = "https://github.com/sudo-py-dev/CleanCore-android"
private const val FILES = "$REPOSITORY/blob/main"

/** An icon of Android is drawn bigger than what is seen of it. */
private const val HIDDEN_PART = 108 / 72f

@Composable
fun AboutScreen(
    hasNoBrowser: Boolean,
    onLink: (String) -> Unit,
    onBack: () -> Unit,
) = Page(stringResource(R.string.about), onBack = onBack) { modifier ->
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = Space.l)) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = Space.l),
            Arrangement.spacedBy(Space.xs),
            Alignment.CenterHorizontally,
        ) {
            Logo()
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
            val quiet = MaterialTheme.colorScheme.onSurfaceVariant
            Text(stringResource(R.string.version, BuildConfig.VERSION_NAME), color = quiet)
            Text(stringResource(R.string.about_app), textAlign = TextAlign.Center)
        }
        if (hasNoBrowser) Text(stringResource(R.string.no_browser), color = MaterialTheme.colorScheme.error)
        Group(stringResource(R.string.project)) {
            Link(R.drawable.ic_github, R.string.source_code, null) { onLink(REPOSITORY) }
            RowLine()
            val stays = stringResource(R.string.privacy_text)
            Link(R.drawable.ic_privacy_tip, R.string.privacy, stays) { onLink("$REPOSITORY#privacy") }
            RowLine()
            Link(R.drawable.ic_gavel, R.string.license, "MIT") { onLink("$FILES/LICENSE") }
            RowLine()
            Link(R.drawable.ic_description, R.string.made_with, null) { onLink("$FILES/NOTICE.md") }
        }
        Group(stringResource(R.string.support)) {
            Link(R.drawable.ic_feedback, R.string.send_feedback, null) { onLink("$REPOSITORY/issues/new/choose") }
        }
    }
}

@Composable
private fun Link(
    icon: Int,
    title: Int,
    about: String?,
    onClick: () -> Unit,
) = PressRow(icon, stringResource(title), about, end = R.drawable.ic_open_in_new, onClick = onClick)

@Composable
private fun Logo() =
    Box(
        Modifier.padding(bottom = Space.s).size(Size.logo).clip(RoundedCornerShape(Corner.card)),
        Alignment.Center,
    ) {
        val whole = Modifier.requiredSize(Size.logo * HIDDEN_PART)
        Image(painterResource(R.drawable.ic_launcher_background), null, whole)
        Image(painterResource(R.drawable.ic_launcher_foreground), null, whole)
    }
