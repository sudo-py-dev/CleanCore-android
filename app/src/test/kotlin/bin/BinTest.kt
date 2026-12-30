package com.cleancore.app.bin

import com.cleancore.app.Storage
import com.cleancore.app.scan.Place
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BinTest {
    @get:Rule val phone = Storage()

    private var time = Storage.NOW // why: the days go by in a test
    private val bin by lazy { Bin({ listOf(phone.top) }, { time }) }

    private fun put(path: String) = bin.newBatch().also { bin.put(Place(phone.top, path), it) }

    @Test
    fun `a file goes in and comes back as it was`() {
        val file = phone.file("Download/a.pdf", "text")
        val changed = file.lastModified()
        put("Download/a.pdf")
        assertFalse(file.exists())
        bin.putBack(bin.files().single())
        assertEquals("text", file.readText())
        assertEquals(changed, file.lastModified())
        bin.tidy()
        assertEquals(emptyList<BinFile>(), bin.files())
    }

    @Test
    fun `restore writes over nothing`() {
        phone.file("Download/a.pdf", "old")
        put("Download/a.pdf")
        phone.file("Download/a.pdf", "new")
        assertEquals("Download/a (1).pdf", bin.putBack(bin.files().single()).inside)
        assertEquals("new", phone.root.resolve("Download/a.pdf").readText())
        assertEquals("old", phone.root.resolve("Download/a (1).pdf").readText())
    }

    @Test
    fun `the bin is found again`() {
        phone.file("Trip/day 1/a.jpg")
        phone.file("Trip/b.jpg")
        put("Trip")
        val other = Bin({ listOf(phone.top) }, { time })
        assertEquals(setOf("Trip/day 1/a.jpg", "Trip/b.jpg"), other.files().map { it.home.inside }.toSet())
        other.files().forEach(other::putBack)
        assertTrue(phone.has("Trip/day 1/a.jpg"))
    }

    @Test
    fun `after 7 days it is gone, and not before`() {
        phone.file("a.pdf")
        put("a.pdf")
        time += Bin.KEEP_MS - 1
        bin.removeOld()
        assertEquals(1L, bin.files().single().daysLeft(time))
        time += 1
        bin.removeOld()
        assertEquals(emptyList<BinFile>(), bin.files())
    }

    @Test
    fun `a clock that was set back deletes nothing`() {
        phone.file("a.pdf")
        put("a.pdf")
        time -= Bin.KEEP_MS * 100
        bin.removeOld()
        assertEquals(Bin.KEEP_DAYS, bin.files().single().daysLeft(time))
    }

    @Test
    fun `two runs in the same moment do not mix`() {
        phone.file("a.pdf")
        put("a.pdf")
        phone.file("a.pdf")
        put("a.pdf")
        assertEquals(2, bin.files().size)
    }

    @Test
    fun `photos in the bin do not show in the gallery`() {
        phone.file("a.jpg")
        put("a.jpg")
        assertTrue(phone.has(".CleanCore/.nomedia"))
    }
}
