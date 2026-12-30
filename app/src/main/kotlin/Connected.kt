package com.cleancore.app

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleancore.app.access.Access
import com.cleancore.app.access.AccessScreen
import com.cleancore.app.access.askForFiles
import com.cleancore.app.access.openAppPage
import com.cleancore.app.bin.BinActions
import com.cleancore.app.bin.BinScreen
import com.cleancore.app.clean.CleanupState
import com.cleancore.app.clean.Stage
import com.cleancore.app.result.KindActions
import com.cleancore.app.result.KindScreen
import com.cleancore.app.result.ResultActions
import com.cleancore.app.result.ResultScreen
import com.cleancore.app.result.openFile
import com.cleancore.app.rocks.RockMemory
import com.cleancore.app.scan.FileSeen
import com.cleancore.app.scan.Kind
import com.cleancore.app.scan.isApp
import com.cleancore.app.scan.isIn
import com.cleancore.app.settings.Settings
import com.cleancore.app.settings.SettingsActions
import com.cleancore.app.settings.SettingsScreen
import com.cleancore.app.settings.chooseLanguage
import com.cleancore.app.settings.chosenLanguage
import com.cleancore.app.shrink.ShrinkSheet
import com.cleancore.app.storage.BinSum
import com.cleancore.app.storage.StorageActions
import com.cleancore.app.storage.StorageScreen
import com.cleancore.app.storage.StorageState
import com.cleancore.app.ui.PictureOf
import com.cleancore.app.weekly.canNote

/** Gives each screen what it shows and what its buttons do. */
class Connected(
    val app: CleanCoreApp,
    private val activity: MainActivity,
    val stack: ScreenStack,
    val state: CleanupState,
    private val settings: Settings,
    private val access: Access,
    private val picture: PictureOf,
    private val memory: RockMemory,
) {
    @Composable
    fun Shown(screen: Screen) =
        when (screen) {
            Screen.HOME -> Home()
            Screen.RESULT -> Result()
            Screen.BIN -> TheBin()
            Screen.SETTINGS -> TheSettings()
            Screen.FOLDERS -> Folders(app, settings, stack::back)
            Screen.ACCESS -> AccessScreen(access, accessActions(activity, stack::back))
            Screen.ABOUT -> About(activity, stack::back)
            else -> screen.kind?.let { OneKind(it) } ?: Unit
        }

    /** What was said about the last press is old news on another screen. */
    fun back(from: Screen) {
        if (state.stage is Stage.Cleaning) return app.cleanup.stop()
        if (from == Screen.BIN) app.binKeeper.forgetNews()
        if (from.kind != null || from == Screen.RESULT) app.cleanup.forgetMoved()
        stack.back()
    }

    private fun scan() {
        memory.forget()
        app.makeRocks()
        app.cleanup.startScan()
        stack.home()
        stack.open(Screen.RESULT)
    }

    @Composable
    private fun Home() {
        val used by app.space.state.collectAsStateWithLifecycle()
        val bin by app.binKeeper.state.collectAsStateWithLifecycle()
        val files = bin.files.orEmpty()
        val sum = files.minOfOrNull { it.goesAt }?.let { first -> BinSum(files.sumOf { it.size }, first) }
        val isFound = state.stage is Stage.Found && state.found.isNotEmpty()
        StorageScreen(
            StorageState(
                used,
                access.files,
                hasAll = access.count == Access.ALL,
                bin = sum,
                toFree = if (isFound) state.found.sumOf { it.size } else null,
                groups = state.found.distinctBy { it.group }.size,
            ),
            StorageActions(
                onFind = ::scan,
                onResult = { stack.open(Screen.RESULT) },
                onAccess = { if (!activity.askForFiles()) stack.open(Screen.ACCESS) },
                onMore = { stack.open(Screen.ACCESS) },
                onBin = { stack.open(Screen.BIN) },
                onSettings = { stack.open(Screen.SETTINGS) },
            ),
        )
    }

    @Composable
    private fun Result() =
        ResultScreen(
            state,
            isWhole = (state.stage as? Stage.Found)?.isWhole != false,
            memory,
            ResultActions(
                onOpen = {
                    app.cleanup.forgetMoved()
                    stack.open(Screen.of(it))
                },
                onClean = { app.cleanup.clean() },
                onStopLook = app.cleanup::stopLook,
                onScan = ::scan,
                onUndo = app.cleanup::undo,
                onBack = { back(Screen.RESULT) },
            ),
        )

    @Composable
    private fun OneKind(kind: Kind) {
        val shrink by app.shrinker.state.collectAsStateWithLifecycle()
        Files(kind)
        shrink?.let { ShrinkSheet(it, app.shrinker::start, app.shrinker::close) }
    }

    @Composable
    private fun Files(kind: Kind) =
        KindScreen(
            kind,
            state,
            memory.brokeAt,
            KindActions(
                onTick = app.cleanup::tick,
                onAllow = { stack.open(Screen.ACCESS) }.takeIf { kind == Kind.CACHE && !access.canClearCache },
                onShrink = { app.shrinker.ask(FileSeen(it.place, it.size, it.changed)) },
                onArchive =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                        { one -> app.archive(one) }
                    } else {
                        null
                    },
                onClean = { app.cleanup.clean(kind) },
                onStop = app.cleanup::stop,
                onUndo = app.cleanup::undo,
                onOpen = { if (it.place.isApp) activity.openAppPage(it.place.inside) else activity.openFile(it.id) },
                onLeaveAlone = { one ->
                    one.home?.let { folder ->
                        app.settings.leaveAlone(folder)
                        app.cleanup.leaveOut { it.place.isIn(setOf(folder)) }
                    }
                },
                // What happened, and Undo, are on the result too
                onEmpty = stack::back,
                onBack = { back(Screen.of(kind)) },
            ),
            picture,
        )

    @Composable
    private fun TheBin() {
        val bin by app.binKeeper.state.collectAsStateWithLifecycle()
        val keeper = app.binKeeper
        BinScreen(
            bin,
            System.currentTimeMillis(),
            BinActions(keeper::tick, keeper::tickAll, keeper::restore, keeper::delete) { back(Screen.BIN) },
            picture,
        )
    }

    @Composable
    private fun TheSettings() {
        val onWeekly = weeklySwitch(activity, app::setWeekly)
        SettingsScreen(
            settings.copy(weekly = settings.weekly && activity.canNote()),
            chosenLanguage(activity, settings),
            access,
            SettingsActions(
                onAppearance = { app.settings.setAppearance(it) },
                onLanguage = { chooseLanguage(activity, app.settings, it) },
                onMonths = { app.settings.setOldMonths(it) },
                onWeekly = onWeekly,
                onFolders = { stack.open(Screen.FOLDERS) },
                onAccess = { stack.open(Screen.ACCESS) },
                onAbout = { stack.open(Screen.ABOUT) },
                onBack = stack::back,
            ),
        )
    }
}
