package com.cleancore.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleancore.app.access.readAccess
import com.cleancore.app.clean.CleaningScreen
import com.cleancore.app.clean.DoneActions
import com.cleancore.app.clean.DoneScreen
import com.cleancore.app.clean.Stage
import com.cleancore.app.crash.Place
import com.cleancore.app.notes.AskForNotes
import com.cleancore.app.notes.NoteKind
import com.cleancore.app.notes.takeAway
import com.cleancore.app.result.AiLine
import com.cleancore.app.rocks.RockMemory
import com.cleancore.app.scan.ScanScreen
import com.cleancore.app.ui.MainButton
import com.cleancore.app.ui.Message
import com.cleancore.app.ui.Page
import com.cleancore.app.ui.theme.AppTheme
import com.cleancore.app.update.UpdateOver

/** Connects the screens with the app and with Android. */
@Composable
fun AppRoot(
    app: CleanCoreApp,
    activity: MainActivity,
) {
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val state by app.cleanup.state.collectAsStateWithLifecycle()
    val stack = rememberSaveable(saver = ScreenStack.Saver) { ScreenStack() }
    var access by remember { mutableStateOf(activity.readAccess()) } // why: Android has no way to tell when it changes
    LifecycleResumeEffect(Unit) {
        access = activity.readAccess()
        app.binKeeper.refresh() // counts the space too
        app.forgetGone()
        app.takeAway(NoteKind.SCANNED) // the result is in front of them now
        onPauseOrDispose { }
    }
    LaunchedEffect(app) { app.renewRules() }
    AskForNotes(activity, isScanning = state.stage is Stage.Scanning)
    val density = LocalDensity.current
    val picture =
        remember(density) {
            val load: suspend (String, Dp) -> androidx.compose.ui.graphics.ImageBitmap? =
                { path, side -> app.thumbs.load(path, with(density) { side.roundToPx() }) }
            load
        }
    val memory = remember { RockMemory() }
    val shown = stack.shownFor(state.stage)
    SideEffect { Place.screen = "${shown.name} ${state.stage.javaClass.simpleName}" }
    AppTheme(settings.appearance) {
        val connected = Connected(app, activity, stack, state, settings, access, picture, memory)
        val stage = state.stage
        val isOneKind = stage is Stage.Cleaning && stage.kind != null
        if (stage is Stage.Ready || stage is Stage.Found || isOneKind) {
            BackHandler(stack.canGoBack) { connected.back(shown) }
            // The files of one type go while their list is open
            Box(if (isOneKind) Modifier.keepScreenOn() else Modifier) {
                connected.Shown(shown)
                if (shown == Screen.HOME || shown == Screen.SETTINGS) {
                    val place = Modifier.align(Alignment.BottomCenter)
                    UpdateOver(app.updates, app.updateInstaller, activity, mayAsk = shown == Screen.HOME, place)
                }
            }
        } else {
            Work(connected, stage)
        }
    }
}

/** While the app works, and right after it, there is only this one thing to see. */
@Composable
private fun Work(
    connected: Connected,
    stage: Stage,
) {
    val cleanup = connected.app.cleanup
    val used by connected.app.space.state
        .collectAsStateWithLifecycle()
    when (stage) {
        is Stage.Scanning -> {
            BackHandler(onBack = cleanup::stop)
            Box(Modifier.keepScreenOn()) { ScanScreen(used, stage.progress, stage.isStopping, cleanup::stop) }
        }
        is Stage.Cleaning -> {
            BackHandler(onBack = cleanup::stop)
            val groups =
                connected.state.chosen
                    .distinctBy { it.group }
                    .size
            Box(Modifier.keepScreenOn()) { CleaningScreen(used, stage, groups, cleanup::stop) }
        }
        is Stage.Done -> Done(connected, stage)
        else -> {
            fun close() {
                cleanup.close()
                connected.stack.home()
            }
            BackHandler(onBack = ::close)
            Page(
                stringResource(R.string.app_name),
                onBack = ::close,
                bottom = { MainButton(R.drawable.ic_refresh, stringResource(R.string.scan_again), cleanup::startScan) },
            ) { Message(R.drawable.ic_error, stringResource(R.string.scan_failed), it) }
        }
    }
}

@Composable
private fun Done(
    connected: Connected,
    stage: Stage.Done,
) {
    val app = connected.app
    val used by app.space.state.collectAsStateWithLifecycle()
    val bin by app.binKeeper.state.collectAsStateWithLifecycle()

    fun close() {
        app.cleanup.close()
        connected.stack.home()
    }
    BackHandler(onBack = ::close)
    val batch = stage.report.batch
    DoneScreen(
        stage.report,
        used,
        hasRest = connected.state.found.isNotEmpty() || connected.state.looking != null,
        isEmptied = batch != null && bin.files?.none { it.batch == batch } == true && bin.news?.deleted != null,
        DoneActions(onDone = ::close, onRest = app.cleanup::showRest, onEmpty = { app.binKeeper.deleteBatch(it) }),
    ) { AiLine(connected.state) }
}
