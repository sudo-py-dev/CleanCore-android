package com.cleancore.app.weekly

import com.cleancore.app.Storage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WeeklyScanTest {
    @get:Rule val phone = Storage()

    private val notes = ArrayList<Long>()

    private fun run(isStopped: Boolean = false) =
        runBlocking { WeeklyScan({ phone.scan(isStopped = it) }, notes::add).run { isStopped } }

    @Test
    fun `the weekly scan deletes nothing`() {
        phone.big("Movies/film.mp4", 600_000_000)
        phone.file("Music/a.tmp")
        run()
        assertEquals(1, notes.size)
        assertTrue(phone.has("Movies/film.mp4") && phone.has("Music/a.tmp"))
    }

    @Test
    fun `little is not worth a note, and half a look is not true`() {
        phone.big("Movies/film.mp4", 200_000_000)
        run()
        phone.big("Movies/long.mp4", 900_000_000)
        run(isStopped = true)
        assertEquals(emptyList<Long>(), notes)
    }

    @Test
    fun `an error is quiet`() =
        runBlocking {
            val errors = ArrayList<Throwable>()
            WeeklyScan({ error("no storage") }, notes::add, errors::add).run { false }
            assertEquals(1, errors.size)
        }
}
