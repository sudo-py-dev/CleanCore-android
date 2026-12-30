package com.cleancore.app.ui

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
    ) { SettingsScreen(Settings(leaveAlone = setOf("/a")), "", Access(files = true, usage = false), SettingsActions()) }

    private fun text(id: Int) = RuntimeEnvironment.getApplication().getString(id)

    @Test fun settings() = settings("8-settings", null)

    @Test fun settingsTheme() = settings("8-settings-theme", R.string.theme)

    @Test fun settingsMonths() = settings("8-settings-months", R.string.old_files)

    @Test fun about() = draw("8-about") { AboutScreen(false, {}, {}) }

    @Test fun access() = draw("8-access") { AccessScreen(Access(files = true, usage = false), AccessActions()) }

    @Test fun folders() =
        draw("8-folders") {
            FoldersScreen(listOf(AloneFolder("/a", "Documents/Taxes"), AloneFolder("/b", "Family")), false, {}, {}, {})
        }

    @Test fun crash() = draw("9-crash") { CrashScreen(crashReport(IllegalStateException(), "HOME"), {}, {}) { true } }
}
