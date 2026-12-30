package com.cleancore.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import com.cleancore.app.R
import com.cleancore.app.Storage.Companion.NOW
import com.cleancore.app.access.Access
import com.cleancore.app.access.AccessActions
import com.cleancore.app.access.AccessScreen
import com.cleancore.app.bin.BinActions
import com.cleancore.app.bin.BinFile
import com.cleancore.app.bin.BinNews
import com.cleancore.app.bin.BinScreen
import com.cleancore.app.bin.BinState
import com.cleancore.app.crash.CrashScreen
import com.cleancore.app.crash.crashReport
import com.cleancore.app.settings.AboutScreen
import com.cleancore.app.settings.AloneFolder
import com.cleancore.app.settings.FoldersScreen
import com.cleancore.app.settings.Settings
import com.cleancore.app.settings.SettingsActions
import com.cleancore.app.settings.SettingsScreen
import com.cleancore.app.storage.StorageActions
import com.cleancore.app.storage.StorageScreen
import com.cleancore.app.storage.StorageState
import com.cleancore.app.update.Getting
import com.cleancore.app.update.Release
import com.cleancore.app.update.UpdateActions
import com.cleancore.app.update.UpdateCard
import com.cleancore.app.update.UpdateState
import org.junit.Test
import org.robolectric.RuntimeEnvironment

class OtherPicturesTest(
    look: Look,
) : Pictures(look) {
    private val files =
        Samples.found.filter { !it.isFolder }.mapIndexed { index, one ->
            BinFile(one.place, NOW - index * 80_000_000L, one.size, one.changed)
        }

    private fun bin(
        name: String,
        state: BinState,
    ) = draw(name) { BinScreen(state, NOW, BinActions(), Samples.picture) }

    @Test fun bin() = bin("7-bin", BinState(files, files.take(2).map { it.path }.toSet()))

    @Test fun binAfter() = bin("7-bin-after", BinState(files, news = BinNews(restored = 2, refused = 1)))

    @Test fun binEmpty() = bin("7-bin-empty", BinState(emptyList(), news = BinNews(deleted = 3)))

    @Test fun binBroken() = bin("7-bin-broken", BinState(hasFailed = true))

    @Test fun deleteAsks() =
        draw("7-bin-delete") {
            val title = pluralStringResource(R.plurals.delete_forever, 2, 2)
            DeleteDialog(title, stringResource(R.string.delete_about, "3.8 GB"), {}, {})
        }

    private fun settings(
        name: String,
        row: Int?,
    ) = draw(
        name,
        press = {
            if (row != null) it.onAllNodesWithText(text(row))[0].performClick()
        },
    ) {
        SettingsScreen(
            Settings(leaveAlone = setOf("/a")),
            "",
            Access(files = true, usage = false),
            UpdateState(),
            SettingsActions(),
        )
    }

    private fun text(id: Int) = RuntimeEnvironment.getApplication().getString(id)

    @Test fun settings() = settings("8-settings", null)

    @Test fun settingsTheme() = settings("8-settings-theme", R.string.theme)

    @Test fun settingsMonths() = settings("8-settings-months", R.string.old_files)

    private fun update(
        name: String,
        getting: Getting?,
    ) = draw(name) {
        Box(Modifier.fillMaxSize(), Alignment.BottomCenter) {
            StorageScreen(StorageState(Samples.used), StorageActions())
            UpdateCard(Release("0.0.6", listOf("Finds more junk of old phones.")), getting, UpdateActions())
        }
    }

    @Test fun updateIsThere() = update("8-update", null)

    @Test fun updateLoads() = update("8-update-loads", Getting.Loading(42))

    @Test fun updateNeedsSwitch() = update("8-update-switch", Getting.NotAllowed)

    @Test fun updateFailed() = update("8-update-failed", Getting.Failed)

    @Test fun about() = draw("8-about") { AboutScreen(false, {}, {}) }

    @Test fun access() = draw("8-access") { AccessScreen(Access(files = true, usage = false), AccessActions()) }

    @Test fun folders() =
        draw("8-folders") {
            FoldersScreen(listOf(AloneFolder("/a", "Documents/Taxes"), AloneFolder("/b", "Family")), false, {}, {}, {})
        }

    @Test fun crash() = draw("9-crash") { CrashScreen(crashReport(IllegalStateException(), "HOME"), {}, {}) { true } }
}
