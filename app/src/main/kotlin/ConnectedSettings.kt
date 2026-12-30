package com.cleancore.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleancore.app.access.AccessActions
import com.cleancore.app.access.askForCache
import com.cleancore.app.access.askForFiles
import com.cleancore.app.access.askForShizuku
import com.cleancore.app.access.askForUsage
import com.cleancore.app.access.openAppPage
import com.cleancore.app.access.tryToOpen
import com.cleancore.app.settings.AboutScreen
import com.cleancore.app.settings.FoldersScreen
import com.cleancore.app.settings.Settings
import com.cleancore.app.settings.SettingsActions
import com.cleancore.app.settings.SettingsScreen
import com.cleancore.app.settings.aloneFolders
import com.cleancore.app.settings.chooseLanguage
import com.cleancore.app.settings.chosenLanguage
import com.cleancore.app.settings.pathOf
import com.cleancore.app.weekly.canNote

/** The folders to leave alone, with Android's own window to choose one. */
@Composable
fun Folders(
    app: CleanCoreApp,
    settings: Settings,
    onBack: () -> Unit,
) {
    var wasRefused by rememberSaveable { mutableStateOf(false) } // why: Compose keeps the last answer in here
    val roots = app.phone.roots()
    val picker =
        rememberLauncherForActivityResult(OpenDocumentTree()) { link ->
            if (link != null) {
                val path = pathOf(DocumentsContract.getTreeDocumentId(link), roots)
                if (path != null) app.settings.leaveAlone(path)
                wasRefused = path == null
            }
        }
    FoldersScreen(
        aloneFolders(settings.leaveAlone, roots),
        wasRefused,
        onAdd = { picker.launch(null) },
        onRemove = { app.settings.lookAgain(it) },
        onBack = onBack,
    )
}

/** A phone without a browser cannot open the links, and then it says so. */
@Composable
fun About(
    activity: MainActivity,
    onBack: () -> Unit,
) {
    var hasNoBrowser by rememberSaveable { mutableStateOf(false) } // why: the same
    AboutScreen(
        hasNoBrowser,
        { hasNoBrowser = !activity.tryToOpen(Intent(Intent.ACTION_VIEW, it.toUri())) },
        onBack,
    )
}

/** Every switch is a page of Android, and what happened there is read again when the app is back. */
fun accessActions(
    activity: MainActivity,
    onBack: () -> Unit,
) = AccessActions(
    activity::askForFiles,
    activity::askForUsage,
    activity::askForCache,
    activity::askForShizuku,
    { activity.openAppPage() },
    onBack,
)

/** Without notes the weekly look has no way to tell. Android asks once, and after a "no" only its own page helps. */
@Composable
fun weeklySwitch(
    activity: MainActivity,
    onTurn: (Boolean) -> Unit,
): (Boolean) -> Unit {
    fun openNotes() {
        val page = Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        activity.tryToOpen(page.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, activity.packageName))
    }
    val asking =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isAllowed ->
            onTurn(isAllowed)
            if (!isAllowed) openNotes()
        }
    return { isOn ->
        when {
            !isOn || activity.canNote() -> onTurn(isOn)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                asking.launch(Manifest.permission.POST_NOTIFICATIONS)
            else -> openNotes()
        }
    }
}

@Composable
fun Connected.TheSettings() {
    val updates by app.updates.state.collectAsStateWithLifecycle()
    val onWeekly = weeklySwitch(activity, app::setWeekly)
    SettingsScreen(
        settings.copy(weekly = settings.weekly && activity.canNote()),
        chosenLanguage(activity, settings),
        access,
        updates,
        SettingsActions(
            onAppearance = { app.settings.setAppearance(it) },
            onLanguage = { chooseLanguage(activity, app.settings, it) },
            onMonths = { app.settings.setOldMonths(it) },
            onWeekly = onWeekly,
            onTurnUpdates = app.updates::turn,
            onLookForUpdate = app.updates::look,
            onShowUpdate = app.updates::show,
            onFolders = { stack.open(Screen.FOLDERS) },
            onAccess = { stack.open(Screen.ACCESS) },
            onAbout = { stack.open(Screen.ABOUT) },
            onBack = stack::back,
        ),
    )
}
