package com.cleancore.app.bin

import com.cleancore.app.Storage
import com.cleancore.app.scan.Place
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files

/** A phone that does not let a file leave `Android/media`, or come back, by a new name. */
class MoverTest {
    @get:Rule val phone = Storage()

    private fun isChat(file: File) = "/Android/media/" in file.path && Bin.FOLDER !in file.path

    private val mover =
        Mover { from, to ->
            if (isChat(from) != isChat(to)) throw AtomicMoveNotSupportedException(from.path, to.path, "cross-device")
            Files.move(from.toPath(), to.toPath())
        }
    private val bin by lazy { Bin({ listOf(phone.top) }, { Storage.NOW }, mover) }

    private fun put(path: String) = bin.put(Place(phone.top, path), bin.newBatch())

    @Test
    fun `a chat video goes to the bin and comes back when Android refuses a new name`() {
        val video = phone.file("Android/media/com.whatsapp/WhatsApp/Media/a.mp4", "film")
        val changed = video.lastModified()
        put("Android/media/com.whatsapp/WhatsApp/Media/a.mp4")
        assertFalse(video.exists())
        assertEquals("film", File(bin.files().single().path).readText())
        bin.putBack(bin.files().single())
        assertEquals("film", video.readText())
        assertEquals(changed, video.lastModified())
        assertEquals(emptyList<BinFile>(), bin.files())
    }

    @Test
    fun `a whole folder goes too`() {
        phone.file("Android/media/com.gone.game/a/1.bin")
        phone.file("Android/media/com.gone.game/2.bin")
        put("Android/media/com.gone.game")
        assertFalse(phone.has("Android/media/com.gone.game"))
        assertEquals(2, bin.files().size)
    }

    @Test
    fun `a failed copy leaves everything where it was, and nothing half`() {
        phone.file("Android/media/com.gone.game/1.bin")
        phone.file("Android/media/com.gone.game/2.bin")
        val full =
            Mover { from, to ->
                if (isChat(from) || "2.bin" in to.name) throw IOException("No space")
                Files.move(from.toPath(), to.toPath())
            }
        val small = Bin({ listOf(phone.top) }, { Storage.NOW }, full)
        try {
            small.put(Place(phone.top, "Android/media/com.gone.game"), 1)
            fail("It says nothing")
        } catch (_: IOException) {
            assertTrue(phone.has("Android/media/com.gone.game/1.bin") && phone.has("Android/media/com.gone.game/2.bin"))
            assertFalse(phone.has("${Bin.FOLDER}/1/Android/media/com.gone.game"))
        }
    }
}
