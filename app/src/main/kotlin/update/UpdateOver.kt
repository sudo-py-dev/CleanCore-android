package com.cleancore.app.update

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleancore.app.MainActivity
import com.cleancore.app.access.tryToOpen

/** The card, when there is something to say. [mayAsk]: it may come by itself on this screen. */
@Composable
fun UpdateOver(
    updates: Updates,
    installer: UpdateInstaller,
    activity: MainActivity,
    mayAsk: Boolean,
    modifier: Modifier = Modifier,
) {
    val state by updates.state.collectAsStateWithLifecycle()
    val getting by installer.state.collectAsStateWithLifecycle()
    LaunchedEffect(updates) { updates.lookIfDue() }
    val release = state.newer ?: return
    LifecycleResumeEffect(installer, release) {
        // Back from Android's switch
        if (installer.state.value == Getting.NotAllowed && installer.isAllowed()) installer.start(release)
        onPauseOrDispose {}
    }
    val isNews = mayAsk && state.isOn && !state.isHidden
    AnimatedVisibility(
        getting != null || state.isAsked || isNews,
        modifier,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
    ) {
        UpdateCard(
            release,
            getting,
            UpdateActions(
                onUpdate = { installer.start(release) },
                onAllow = {
                    val page = "package:${activity.packageName}".toUri()
                    val hasPage = activity.tryToOpen(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, page))
                    if (!hasPage) installer.fail()
                },
                onStop = installer::stop,
                onQuestion = installer::showQuestion,
                onBrowser = {
                    installer.stop()
                    updates.later()
                    activity.tryToOpen(Intent(Intent.ACTION_VIEW, release.download.toUri()))
                },
                onLater = updates::later,
                onIgnore = updates::ignore,
            ),
        )
    }
}
