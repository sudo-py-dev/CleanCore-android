package com.cleancore.app.update

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.cleancore.app.R
import com.cleancore.app.ui.BIG_TEXT
import com.cleancore.app.ui.Logo
import com.cleancore.app.ui.MainButton
import com.cleancore.app.ui.QuietButton
import com.cleancore.app.ui.theme.Corner
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space
import com.cleancore.app.ui.together

class UpdateActions(
    val onUpdate: () -> Unit = {},
    val onAllow: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onQuestion: () -> Unit = {},
    val onBrowser: () -> Unit = {},
    val onLater: () -> Unit = {},
    val onIgnore: () -> Unit = {},
)

/** The whole way of an update, in a small card over the screen. The rest of the app stays free to use. */
@Composable
fun UpdateCard(
    release: Release,
    getting: Getting?,
    actions: UpdateActions,
    modifier: Modifier = Modifier,
) = Surface(
    modifier
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = Space.l, vertical = Space.m)
        .widthIn(max = Size.contentMax)
        .fillMaxWidth(),
    RoundedCornerShape(Corner.sheet),
    MaterialTheme.colorScheme.surfaceContainer,
    shadowElevation = Space.m,
    border = BorderStroke(Size.line, MaterialTheme.colorScheme.outlineVariant),
) {
    Column(Modifier.padding(Space.l), Arrangement.spacedBy(Space.m)) {
        Row(
            // The buttons stay, also when the words are long
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            Arrangement.spacedBy(Space.m),
            Alignment.CenterVertically,
        ) {
            Logo(Size.thumb)
            Column(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) {
                Text(
                    stringResource(R.string.update_title, release.version),
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(aboutOf(release, getting), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (getting is Getting.Loading) LinearProgressIndicator({ getting.percent / 100f }, Modifier.fillMaxWidth())
        Buttons(getting, actions)
    }
}

/** One line of news. They are in English, also in a Hebrew app. */
@Composable
private fun aboutOf(
    release: Release,
    getting: Getting?,
): String =
    when (getting) {
        null -> release.news.firstOrNull()?.let(::together) ?: stringResource(R.string.update_no_news)
        Getting.NotAllowed -> stringResource(R.string.update_allow)
        is Getting.Loading -> stringResource(R.string.update_loading, getting.percent)
        Getting.Asking -> stringResource(R.string.update_asking)
        Getting.Failed -> stringResource(R.string.update_did_not_work)
    }

@Composable
private fun Buttons(
    getting: Getting?,
    actions: UpdateActions,
) {
    val cancel = R.string.cancel to actions.onStop
    when (getting) {
        null ->
            Answers(R.string.ignore to actions.onIgnore, R.string.later to actions.onLater) {
                MainButton(R.drawable.ic_download, stringResource(R.string.update_now), actions.onUpdate, it)
            }
        Getting.NotAllowed ->
            Answers(cancel) {
                MainButton(R.drawable.ic_open_in_new, stringResource(R.string.update_switch), actions.onAllow, it)
            }
        is Getting.Loading -> Answers(R.string.stop to actions.onStop)
        Getting.Asking ->
            Answers(cancel) {
                MainButton(R.drawable.ic_restore, stringResource(R.string.update_again), actions.onQuestion, it)
            }
        Getting.Failed ->
            Answers(cancel, R.string.update_browser to actions.onBrowser) {
                MainButton(R.drawable.ic_refresh, stringResource(R.string.try_again), actions.onUpdate, it)
            }
    }
}

/** The quiet answers, and then the main one near the thumb. With no room for that it comes first, over the others. */
@Composable
private fun Answers(
    vararg quiet: Pair<Int, () -> Unit>,
    main: (@Composable (Modifier) -> Unit)? = null,
) = BoxWithConstraints(Modifier.fillMaxWidth()) {
    if (LocalDensity.current.fontScale >= BIG_TEXT || maxWidth < Size.threeButtons) {
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.xs), Alignment.CenterHorizontally) {
            main?.invoke(Modifier)
            quiet.forEach { (text, onClick) -> QuietButton(stringResource(text), onClick) }
        }
    } else {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.xs, Alignment.End), Alignment.CenterVertically) {
            quiet.forEach { (text, onClick) -> QuietButton(stringResource(text), onClick) }
            main?.invoke(Modifier.weight(1f))
        }
    }
}
