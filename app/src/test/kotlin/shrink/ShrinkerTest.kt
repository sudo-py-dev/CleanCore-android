package com.cleancore.app.shrink

import com.cleancore.app.Storage
import com.cleancore.app.bin.Bin
import com.cleancore.app.scan.FileSeen
import com.cleancore.app.scan.Place
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile

class ShrinkerTest {
    @get:Rule val phone = Storage()

    private val scope = CoroutineScope(Dispatchers.Default)
    private val bin by lazy { Bin({ listOf(phone.top) }, { Storage.NOW }) }

    @After
    fun close() = scope.cancel()

    /** One minute in 4K, as far as the test says so. Its size is the real one of the file. */
    private fun video(
        path: String,
        lengthMs: Long = 60_000,
    ) = Video(File(path).length(), lengthMs, 3840, 2160, hasSound = true)

    private fun film(name: String = "Movies/film.mp4"): FileSeen {
        val file = phone.big(name, 400_000_000)
        return FileSeen(Place(phone.top, name), file.length(), file.lastModified())
    }

    private fun shrinker(
        free: Long = 10_000_000_000,
        newLength: Long = 60_000,
        make: suspend (File) -> Unit = { it.sized(40_000_000) },
    ) = Shrinker(
        scope,
        Dispatchers.IO,
        bin,
        { _, _, to, _ -> make(to) },
        read = { if (it.endsWith("smaller.mp4")) video(it, newLength) else video(it) },
        freeIn = { free },
    )

    private fun File.sized(size: Long) = RandomAccessFile(this, "rw").use { it.setLength(size) }

    private fun Shrinker.run(file: FileSeen): Shrink? =
        runBlocking {
            ask(file)
            withTimeout(20_000) { state.first { it is Shrink.Ask || it is Shrink.No } }
            start()
            withTimeout(20_000) { state.first { it is Shrink.Done || it is Shrink.No } }
        }

    private fun assertUntouched(file: FileSeen) {
        assertEquals(file.size, File(file.place.path).length())
        assertTrue(bin.files().isEmpty())
        assertFalse(phone.has(".CleanCore/smaller.mp4"))
    }

    @Test
    fun `the small one takes its place and day, and the original waits in the bin`() {
        val film = film()
        assertEquals(Shrink.Done(400_000_000, 40_000_000), shrinker().run(film))
        val new = File(film.place.path)
        assertEquals(40_000_000L to film.changed, new.length() to new.lastModified())
        assertEquals(400_000_000L, bin.files().single().size)
    }

    @Test
    fun `another ending becomes mp4 and writes over nothing`() {
        phone.file("Movies/film.mp4", "another film")
        shrinker().run(film("Movies/film.mov"))
        assertEquals("another film", phone.root.resolve("Movies/film.mp4").readText())
        assertTrue(phone.has("Movies/film (1).mp4"))
        assertFalse(phone.has("Movies/film.mov"))
    }

    @Test
    fun `a bad video keeps the original`() {
        val film = film()
        assertEquals(Shrink.No(WhyNot.FAILED), shrinker(newLength = 20_000).run(film))
        assertUntouched(film)
        assertEquals(Shrink.No(WhyNot.FAILED), shrinker { throw IOException() }.run(film))
        assertUntouched(film)
        assertEquals(Shrink.No(WhyNot.NOT_WORTH_IT), shrinker { it.sized(390_000_000) }.run(film))
        assertUntouched(film)
    }

    @Test
    fun `space is checked first`() {
        val film = film()
        val end = shrinker(free = 50_000_000) { error("it must not start") }.run(film) as Shrink.No
        assertEquals(WhyNot.NO_SPACE, end.why)
        assertUntouched(film)
    }

    @Test
    fun `a stop leaves everything as it was`() =
        runBlocking {
            val film = film()
            val shrinker =
                shrinker {
                    it.sized(1_000)
                    awaitCancellation()
                }
            shrinker.ask(film)
            withTimeout(20_000) { shrinker.state.first { it is Shrink.Ask } }
            shrinker.start()
            withTimeout(20_000) { while (!phone.has(".CleanCore/smaller.mp4")) kotlinx.coroutines.delay(10) }
            shrinker.close()
            withTimeout(20_000) { while (phone.has(".CleanCore/smaller.mp4")) kotlinx.coroutines.delay(10) }
            assertUntouched(film)
        }

    @Test
    fun `only a video with much to win is worth it`() {
        val phoneVideo = Video(150_000_000, 60_000, 1920, 1080, true)
        assertTrue(phoneVideo.isWorthIt)
        assertFalse(phoneVideo.copy(size = 30_000_000).isWorthIt)
        assertEquals("4K becomes Full HD", 1080, phoneVideo.copy(wide = 2160, high = 3840).newShortSide)
        assertEquals("a small one keeps its size", 480, phoneVideo.copy(wide = 854, high = 480).newShortSide)
    }
}
