package com.cleancore.app.apps

import com.cleancore.app.Storage
import com.cleancore.app.cache.CacheFinder
import com.cleancore.app.names
import com.cleancore.app.scan.Age
import com.cleancore.app.scan.FolderSeen
import com.cleancore.app.scan.Kind
import com.cleancore.app.scan.Place
import com.cleancore.app.scan.Seen
import com.cleancore.app.shizuku.HiddenFinder
import com.cleancore.app.shizuku.folderOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.concurrent.TimeUnit

class AppFindersTest {
    private fun daysAgo(days: Long) = Storage.NOW - TimeUnit.DAYS.toMillis(days)

    private fun app(
        id: String,
        cache: Long = 0,
        used: Long = daysAgo(300),
        installed: Long = daysAgo(900),
        isSystem: Boolean = false,
    ) = InstalledApp(id, id.uppercase(), 1_000, cache, used, installed, isSystem)

    @Test
    fun `only a big cache is worth it, and never that of the settings`() =
        runBlocking {
            val apps = listOf(app("chat", 90_000_000), app("small", 1_000), app("com.android.settings", 90_000_000))
            val found = CacheFinder { apps }.find(Seen())
            assertEquals(setOf("chat"), found.names())
            assertEquals(Kind.CACHE, found.single().kind)
            assertEquals("CHAT", found.single().name)
        }

    @Test
    fun `an app is unused when it was not opened for long`() =
        runBlocking {
            val apps =
                listOf(
                    app("old"),
                    app("often", used = daysAgo(2)),
                    app("new and never opened", used = 0, installed = daysAgo(3)),
                    app("came with the phone", isSystem = true),
                    app("keyboard"),
                )
            val found = UnusedFinder({ apps }, Age(Storage.NOW, 6)) { it == "keyboard" }.find(Seen())
            assertEquals(setOf("old"), found.names())
        }

    @Test
    fun `hidden folders of apps that are here stay`() =
        runBlocking {
            fun folder(name: String) = FolderSeen(Place("/s", "Android/data/$name"), 3, 10, 0)
            val all = listOf(folder("com.whatsapp"), folder("com.gone.game"), folder("cache"))
            val found = HiddenFinder(Storage.APPS) { all }.find(Seen())
            assertEquals(setOf("Android/data/com.gone.game"), found.names())
            assertEquals(emptySet<String>(), HiddenFinder(setOf("one")) { all }.find(Seen()).names())
        }

    @Test
    fun `no Shizuku is no error`() {
        assertNull(folderOf(Place("/s", "a"), ""))
        assertEquals(FolderSeen(Place("/s", "a"), 1, 2, 3), folderOf(Place("/s", "a"), "1\n2\n3"))
    }
}
