package com.cleancore.app.photos

import android.graphics.Bitmap
import com.cleancore.app.Storage
import com.cleancore.app.names
import com.cleancore.app.on
import com.cleancore.app.scan.FileSeen
import com.cleancore.app.scan.Photos
import com.cleancore.app.scan.Place
import com.cleancore.app.scan.Remembered
import com.cleancore.app.scan.Why
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PhotoLookTest {
    @get:Rule val phone = Storage()

    private val memory by lazy { phone.root.resolve("memory") }
    private val seen = ArrayList<String>()

    /** What each photo is, by its name. The picture itself carries the number of the photo. */
    private suspend fun look(
        looks: Map<String, Look?>,
        folder: String = "DCIM/Camera",
        moment: Long = 0,
    ): List<PhotoSteps> {
        val names = looks.keys.toList()
        val files = names.mapIndexed { i, name -> FileSeen(Place("/s", "$folder/$name"), 100L + i, moment * i) }
        val steps = ArrayList<PhotoSteps>()
        val eye =
            object : Eye {
                override fun look(photo: Bitmap): Look =
                    names[photo.width - 1].let { name -> requireNotNull(looks[name]).also { seen += name } }
            }
        val read = { path: String ->
            val name = path.substringAfterLast('/')
            if (looks[name] == null) null else Bitmap.createBitmap(names.indexOf(name) + 1, 1, Bitmap.Config.ARGB_8888)
        }
        PhotoLook(Dispatchers.IO, Remembered(memory), read) { eye }.look(Photos(files), steps::add)
        return steps
    }

    private fun one(
        why: Why? = null,
        sharpness: Float = 20f,
        shape: Long = SHAPE,
    ) = Look(why, sharpness, shape)

    @Test
    fun `each photo is looked at once, and what was found is still there next time`() =
        runBlocking {
            val looks = mapOf("meme.jpg" to one(Why.CARD), "child.jpg" to one(shape = OTHER))
            repeat(2) {
                val last = look(looks).last()
                assertEquals(setOf("DCIM/Camera/meme.jpg"), last.found?.names())
                assertEquals(2 to 2, last.done to last.total)
            }
            assertEquals(listOf("meme.jpg", "child.jpg"), seen)
        }

    @Test
    fun `it tells after each photo, so the bar does not jump`() =
        runBlocking {
            val steps = look((1..20).associate { "$it.jpg" to one().takeIf { _ -> it != 3 } })
            assertEquals((0..20).toList(), steps.map { it.done })
        }

    @Test
    fun `a photo that cannot be opened is never called junk`() =
        runBlocking { assertEquals(emptySet<String>(), look(mapOf("broken.jpg" to null)).last().found?.names()) }

    @Test
    fun `of nearly equal photos the sharpest stays`() =
        runBlocking {
            val looks =
                mapOf("1.jpg" to one(sharpness = 9f), "2.jpg" to one(Why.CARD, 30f, SHAPE + 1), "3.jpg" to one())
            val found = look(looks, moment = 1_000).last().found.orEmpty()
            assertEquals(setOf("DCIM/Camera/1.jpg", "DCIM/Camera/3.jpg"), found.names())
            assertTrue(found.all { it.why == Why.SIMILAR && it.stays?.place?.name == "2.jpg" })
        }

    @Test
    fun `photos that look alike but are of another day or are only dark all stay`() =
        runBlocking {
            val alike = mapOf("1.jpg" to one(), "2.jpg" to one())
            assertEquals(0, look(alike, moment = 10_000_000).last().found?.size)
            val dark = mapOf("3.jpg" to one(shape = 0), "4.jpg" to one(shape = 1))
            assertEquals(0, look(dark, moment = 1_000).last().found?.size)
        }

    @Test
    fun `a screenshot is known by its folder`() =
        runBlocking {
            val found = look(mapOf("a.png" to one()), folder = "Pictures/Screenshots").last().found
            assertEquals(Why.SCREENSHOT, found?.single()?.why)
        }

    @Test
    fun `only old photos that no rule claimed and no app owns are looked at`() =
        runBlocking {
            phone.big("DCIM/Camera/old.jpg", 50_000)
            phone.big("DCIM/Camera/new.jpg", 50_000, daysAgo = 5)
            phone.big("DCIM/.hidden/a.jpg", 50_000)
            phone.big("Pictures/icon.png", 900)
            phone.big("Pictures/huge.jpg", 200_000_000)
            phone.big("Android/media/com.phone.app1/cover.jpg", 50_000)
            val result = phone.scan()
            assertEquals(listOf("DCIM/Camera/old.jpg"), result.photos.files.map { it.place.inside })
            assertNotNull(result.on("Pictures/huge.jpg"))
        }

    @Test
    fun `the answers of the model`() {
        assertEquals(Why.CARD, junkOf(listOf(0.6f, 0.2f, 0.2f)))
        assertEquals(Why.SCREENSHOT, junkOf(listOf(0.1f, 0.8f, 0.1f)))
        assertNull(junkOf(listOf(0.5f, 0.1f, 0.4f)))
    }

    @Test
    fun `a broken line in the memory is not believed`() {
        assertEquals(one(Why.CARD), lookOf("CARD 20.0 $SHAPE"))
        assertNull(lookOf("CARD"))
        assertNull(lookOf("NONSENSE 1.0 2"))
    }

    private companion object {
        const val SHAPE = 0x0F0F33335555FF00
        const val OTHER = SHAPE.inv()
    }
}
