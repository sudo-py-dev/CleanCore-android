package com.cleancore.app.clean

import com.cleancore.app.Storage
import com.cleancore.app.bin.Bin
import com.cleancore.app.names
import com.cleancore.app.on
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CleanerTest {
    @get:Rule val phone = Storage()

    private val bin by lazy { Bin({ listOf(phone.top) }, { Storage.NOW }) }
    private val cleaner by lazy { Cleaner(bin, Dispatchers.IO) }

    private suspend fun clean(found: List<Finding>) = cleaner.clean(found) { true }

    @Test
    fun `temp files are gone at once and own files wait in the bin`() =
        runBlocking {
            phone.file("Music/a.tmp", "1234")
            phone.big("Download/old.pdf", 2_000_000)
            phone.folder("Old game/data")
            val report = clean(phone.scan().found)
            assertEquals(3, report.done.size)
            assertEquals(4L, report.freedNow)
            assertEquals(2_000_000L, report.freedLater)
            assertFalse(phone.has("Old game"))
            assertEquals(listOf("Download/old.pdf"), bin.files().map { it.home.inside })
        }

    @Test
    fun `a changed file is not deleted`() =
        runBlocking {
            phone.file("Music/a.tmp")
            phone.file("Music/b.tmp")
            val found = phone.scan().found
            phone.file("Music/a.tmp", "somebody wrote in it", daysAgo = 0)
            val report = clean(found)
            assertEquals(setOf("Music/b.tmp"), report.done.names())
            assertEquals(Problem.CHANGED, report.problems.single().second)
            assertTrue(phone.has("Music/a.tmp"))
        }

    @Test
    fun `a folder with a new file in it stays`() =
        runBlocking {
            phone.folder("Old game/data")
            phone.file("Android/media/com.gone.game/save.bin")
            val found = phone.scan().found
            assertEquals(2, found.size)
            phone.file("Old game/data/new.txt", daysAgo = 0)
            phone.file("Android/media/com.gone.game/new.bin", daysAgo = 0)
            assertEquals(emptyList<Finding>(), clean(found).done)
            assertTrue(phone.has("Old game/data/new.txt") && phone.has("Android/media/com.gone.game/save.bin"))
        }

    @Test
    fun `a copy stays when the other one is gone or changed`() =
        runBlocking {
            val text = "y".repeat(20_000)
            phone.file("Documents/a.pdf", text)
            phone.file("Download/a.pdf", text)
            val found = phone.scan().found
            phone.root.resolve("Documents/a.pdf").delete() // the one that should stay
            assertEquals(Problem.CHANGED, clean(found).problems.single().second)
            assertTrue(phone.has("Download/a.pdf"))
        }

    @Test
    fun `one failure does not stop the rest`() =
        runBlocking {
            phone.file("Music/a.tmp")
            phone.big("Download/old.pdf", 2_000_000)
            // The place of the bin is taken by a file, so nothing can go in
            phone.file(".CleanCore", "in the way")
            val report = clean(phone.scan().found)
            assertEquals(setOf("Music/a.tmp"), report.done.names())
            assertEquals(Problem.REFUSED, report.problems.single().second)
            assertNull(report.batch)
            assertTrue(phone.has("Download/old.pdf"))
        }

    @Test
    fun `a stop leaves the rest where it is`() =
        runBlocking {
            repeat(5) { phone.file("Music/$it.tmp") }
            val report = cleaner.clean(phone.scan().found) { it < 2 }
            assertEquals(2, report.done.size)
            assertEquals(3, phone.scan().found.size)
        }

    @Test
    fun `undo brings back files and whole folders`() =
        runBlocking {
            phone.big("Download/old.pdf", 2_000_000)
            phone.big("Mystery/deep/data.bin", 2_000_000)
            val found = phone.scan().found
            assertEquals(Group.OLD, phone.scan().on("Mystery")?.group)
            val report = clean(found)
            assertFalse(phone.has("Mystery"))
            assertEquals(found.names(), cleaner.undo(report).names())
            assertTrue(phone.has("Download/old.pdf") && phone.has("Mystery/deep/data.bin"))
            assertEquals(0, bin.files().size)
        }
}
