package com.cleancore.app.notes

import android.app.Notification
import androidx.core.app.NotificationCompat
import com.cleancore.app.R
import com.cleancore.app.clean.CleanupState
import com.cleancore.app.clean.Looked
import com.cleancore.app.clean.Looking
import com.cleancore.app.clean.Stage
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Place
import com.cleancore.app.scan.Progress
import com.cleancore.app.scan.Why
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ScanNewsTest {
    private val app = RuntimeEnvironment.getApplication()
    private val junk = Place("/storage", "a.tmp")
    private val found = listOf(Finding(junk, 3_000_000_000, 0, Group.TEMP, Why.TEMP))
    private val whole = CleanupState(Stage.Found(isWhole = true), found, looked = Looked())

    private fun title(news: ScanNews) = NotificationCompat.getContentTitle(app.noteOf(news).build()).toString()

    private fun text(news: ScanNews) = NotificationCompat.getContentText(app.noteOf(news).build())?.toString()

    @Test
    fun `it is at work until the AI is done too`() {
        assertEquals(true, CleanupState(Stage.Scanning()).isLooking)
        assertEquals(true, whole.copy(looking = Looking(1, 9), looked = null).isLooking)
        assertEquals(false, whole.isLooking)
    }

    @Test
    fun `a stop by the person needs no news at the end`() {
        assertNull(whole.copy(stage = Stage.Found(isWhole = false)).news())
        assertNull(whole.copy(looked = null).news())
        assertNull(CleanupState().news())
    }

    @Test
    fun `the end is told once, right when it comes`() =
        runBlocking {
            val state = MutableStateFlow(CleanupState(Stage.Scanning(Progress(files = 5))))
            val told = ArrayList<ScanNews>()
            val end = async(Dispatchers.Default) { state.follow { synchronized(told) { told += it } } }
            withTimeout(20_000) { while (synchronized(told) { told.isEmpty() }) delay(5) }
            state.value = whole
            assertEquals(ScanNews.Found(3_000_000_000), withTimeout(20_000) { end.await() })
            assertEquals(ScanNews.Files(5, isStopping = false), told.distinct().single())
        }

    @Test
    fun `each note says what happens`() {
        assertEquals(app.getString(R.string.scanning), title(ScanNews.Files(5, false)))
        assertEquals(app.getString(R.string.scan_stopping), text(ScanNews.Files(5, true)))
        assertEquals(app.getString(R.string.looking_at_photos, 2, 9), title(ScanNews.Photos(2, 9, 0)))
        assertNull(text(ScanNews.Photos(2, 9, 0)))
        assertEquals(app.getString(R.string.nothing_found), title(ScanNews.Found(0)))
        assertEquals(app.getString(R.string.scan_failed), title(ScanNews.Failed))
    }

    @Test
    fun `no note names a file`() {
        val state = CleanupState(Stage.Scanning(Progress(5, "secret/folder")))
        val note: Notification = app.noteOf(checkNotNull(state.news())).build()
        assertEquals(false, note.extras.toString().contains("secret"))
    }
}
