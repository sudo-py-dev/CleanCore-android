package com.cleancore.app.scan

import com.cleancore.app.Storage
import com.cleancore.app.names
import com.cleancore.app.on
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.atomic.AtomicLong

/** The whole scan on real files, with the words of the plan. */
class ScannerTest {
    @get:Rule val phone = Storage()

    @Test
    fun `folders are told slowly enough to read, and all files at the end`() =
        runBlocking {
            repeat(100) { phone.file("Music/$it/song.mp3") }
            val time = AtomicLong(Storage.NOW)
            val told = ArrayList<Progress>()
            phone.scan(now = { time.addAndGet(10) }, tell = told::add)
            assertTrue("${told.size} times", told.count { it.now != null } in 5..20)
            assertEquals(100, told.last().files)
        }

    @Test
    fun `temp junk is found and is safe`() =
        runBlocking {
            val junk =
                listOf(
                    "Download/film.mp4.crdownload",
                    "Music/setup.tmp",
                    "Pictures/Thumbs.db",
                    "DCIM/.thumbnails/1.jpg",
                    "Movies/app.log",
                    "Movies/tombstone_01",
                    "Download/__MACOSX/a.txt",
                )
            junk.forEach { phone.file(it) }
            val found = phone.scan().found
            assertEquals(junk.toSet(), found.filter { it.group == Group.TEMP }.names())
            assertTrue(Group.TEMP.isSafe)
        }

    @Test
    fun `own files that only look a little like junk stay`() =
        runBlocking {
            listOf(
                "Documents/diary.log",
                "Documents/temperature.txt",
                "DCIM/Camera/IMG_1.jpg",
                "Pictures/.nomedia",
                "Documents/crash course.txt",
                "Documents/empty.txt",
            ).forEach { phone.file(it, if ("empty" in it) "" else it) }
            assertEquals(emptySet<String>(), phone.scan().found.names())
        }

    @Test
    fun `only the highest empty folder is offered, and standard ones stay`() =
        runBlocking {
            phone.folder("Old game/data/more")
            phone.folder("Music")
            phone.folder("DCIM/Camera")
            assertEquals(setOf("Old game"), phone.scan().found.names())
        }

    @Test
    fun `folders of installed apps stay`() =
        runBlocking {
            phone.folder("Android/media/com.whatsapp")
            phone.folder("com.phone.app1.data")
            phone.file("com.whatsapp/notes.bin")
            phone.big("Android/media/com.phone.app2/save.bin", 200_000_000)
            assertFalse(
                phone
                    .scan()
                    .found
                    .names()
                    .any { "whatsapp" in it || "app2" in it },
            )
        }

    @Test
    fun `an unknown folder is never ticked`() =
        runBlocking {
            phone.big("Mystery/data.bin", 2_000_000)
            val one = phone.scan().on("Mystery")
            assertEquals(Group.OLD, one?.group)
            assertFalse(Group.OLD.isSafe)
        }

    @Test
    fun `a removed app leaves a folder, but only when Android told all apps`() =
        runBlocking {
            phone.file("Android/media/com.gone.game/save.bin")
            assertEquals(Group.LEFT, phone.scan().on("Android/media/com.gone.game")?.group)
            assertEquals(emptySet<String>(), phone.scan(installed = setOf("com.whatsapp")).found.names())
        }

    @Test
    fun `an installer is ticked only when its app is there`() =
        runBlocking {
            phone.file("Download/there.apk")
            phone.file("Download/newer.apk")
            phone.file("Download/broken.apk")
            phone.file("Download/split.xapk")
            val result =
                phone.scan(
                    installer = {
                        when {
                            "there" in it -> InstallerState.INSTALLED
                            "newer" in it -> InstallerState.NEWER
                            else -> InstallerState.BROKEN
                        }
                    },
                )
            assertEquals(setOf("Download/there.apk"), result.found.filter { it.group.isSafe }.names())
            assertEquals(4, result.found.size)
        }

    @Test
    fun `keys, the newest chat backup and new files are never offered`() =
        runBlocking {
            phone.file("Download/bank.kdbx", "k".repeat(20_000))
            phone.file("Download/copy/bank.kdbx", "k".repeat(20_000))
            phone.big("$BACKUPS/msgstore.db.crypt15", 200_000_000)
            phone.big("$BACKUPS/msgstore-2024-01-02.1.db.crypt15", 150_000_000, daysAgo = 300)
            phone.big("$BACKUPS/msgstore-2024-01-01.1.db.crypt15", 150_000_000, daysAgo = 301)
            phone.file("Download/now.tmp", daysAgo = 0)
            val found = phone.scan().found
            assertEquals(setOf("$BACKUPS/msgstore-2024-01-01.1.db.crypt15"), found.names())
        }

    @Test
    fun `an old folder with a key in it is not offered whole`() =
        runBlocking {
            phone.big("Mystery/data.bin", 2_000_000)
            phone.file("Mystery/deep/id_rsa")
            assertNull(phone.scan().on("Mystery"))
        }

    @Test
    fun `old and big files are found`() =
        runBlocking {
            phone.big("Movies/film.mp4", 150_000_000, daysAgo = 60)
            phone.big("Movies/new.mp4", 150_000_000, daysAgo = 5)
            phone.big("Download/manual.pdf", 2_000_000)
            phone.big("Documents/trip.zip", 1_500_000, daysAgo = 40)
            phone.big("Documents/trip/photo.jpg", 2_000_000, daysAgo = 40)
            phone.file("DCIM/.trashed-9999999999-a.jpg", daysAgo = 5)
            val why = phone.scan().found.associate { it.place.inside to it.why }
            val wanted =
                mapOf(
                    "Movies/film.mp4" to Why.BIG,
                    "Download/manual.pdf" to Why.OLD_DOWNLOAD,
                    "Documents/trip.zip" to Why.UNPACKED,
                    "DCIM/.trashed-9999999999-a.jpg" to Why.TRASH,
                )
            assertEquals(wanted, why)
        }

    @Test
    fun `a folder that is left alone is not looked at`() =
        runBlocking {
            phone.file("Taxes/a.tmp")
            phone.file("Taxes 2/b.tmp")
            assertEquals(setOf("Taxes 2/b.tmp"), phone.scan(leaveAlone = setOf("Taxes")).found.names())
        }

    @Test
    fun `its own bin is not junk`() =
        runBlocking {
            phone.file(".CleanCore/bin/1700000000000/Download/a.tmp")
            assertEquals(emptySet<String>(), phone.scan().found.names())
        }

    @Test
    fun `a stopped scan shows its finds`() =
        runBlocking {
            phone.file("a.tmp")
            (1..20).forEach { phone.file("Folder $it/b.tmp") }
            var looks = 0 // why: the person presses Stop after some folders
            val result = phone.scan(isStopped = { looks++ > 5 })
            assertFalse(result.isWhole)
            assertTrue(result.found.size in 1..20)
        }

    private companion object {
        const val BACKUPS = "Android/media/com.whatsapp/WhatsApp/Databases"
    }
}
