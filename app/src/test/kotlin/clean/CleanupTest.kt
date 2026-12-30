package com.cleancore.app.clean

import com.cleancore.app.Storage
import com.cleancore.app.bin.Bin
import com.cleancore.app.names
import com.cleancore.app.photos.PhotoSteps
import com.cleancore.app.scan.FileSeen
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Kind
import com.cleancore.app.scan.Photos
import com.cleancore.app.scan.Place
import com.cleancore.app.scan.Why
import com.cleancore.app.scan.appPlace
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger

class CleanupTest {
    @get:Rule val phone = Storage()

    private val scope = CoroutineScope(Dispatchers.Default)
    private val cleaner by lazy { Cleaner(Bin({ listOf(phone.top) }, { Storage.NOW }), Dispatchers.IO, FakeApps()) }
    private val changes = AtomicInteger()
    private val cleanup by lazy {
        Cleanup(scope, { stop, _ -> phone.scan(isStopped = stop) }, cleaner, onChange = changes::incrementAndGet)
    }

    @After
    fun close() = scope.cancel()

    private suspend fun waitFor(test: (CleanupState) -> Boolean) = withTimeout(20_000) { cleanup.state.first(test) }

    private suspend fun scanned(): CleanupState {
        cleanup.startScan()
        return waitFor { it.stage is Stage.Found }
    }

    private val seen by lazy { FileSeen(Place(phone.top, "a/1.jpg"), 9, 0) }

    private fun someJunk() {
        phone.file("Music/a.tmp")
        phone.big("Download/old.pdf", 2_000_000)
        phone.big("Download/older.pdf", 3_000_000)
    }

    @Test
    fun `only what is safe is ticked, and the biggest is first`() =
        runBlocking {
            someJunk()
            val state = scanned()
            assertEquals(setOf("Music/a.tmp"), state.chosen.names())
            assertEquals(
                "Download/older.pdf",
                state.found
                    .first()
                    .place.inside,
            )
        }

    @Test
    fun `photos of the AI come later, are not ticked, and stay out of folders that were left out`() =
        runBlocking {
            someJunk()

            fun photo(name: String) = Finding(Place(phone.top, name), 9, 0, Group.PHOTOS, Why.CARD)
            val goOn = CompletableDeferred<Unit>()
            val withAi =
                Cleanup(scope, { stop, _ ->
                    phone
                        .scan(
                            isStopped = stop,
                        ).copy(photos = Photos(listOf(seen)))
                }, cleaner, photos = {
                    _,
                    tell,
                    ->
                    tell(PhotoSteps(1, 3, listOf(photo("a/1.jpg"))))
                    goOn.await()
                    tell(PhotoSteps(3, 3, listOf(photo("a/1.jpg"), photo("a/2.jpg"), photo("b/3.jpg"))))
                })
            withAi.startScan()
            withTimeout(20_000) { withAi.state.first { it.looking != null } }
            withAi.leaveOut { it.place.folder == "a" }
            goOn.complete(Unit)
            val state = withTimeout(20_000) { withAi.state.first { it.stage is Stage.Found && it.looking == null } }
            assertEquals(Looked(photos = 1, found = 1), state.looked)
            assertEquals(setOf("b/3.jpg"), state.found.filter { it.group == Group.PHOTOS }.names())
            assertEquals(setOf("Music/a.tmp"), state.chosen.names())
        }

    @Test
    fun `without the AI the rest is still there`() =
        runBlocking {
            someJunk()
            val broken =
                Cleanup(scope, { stop, _ ->
                    phone
                        .scan(
                            isStopped = stop,
                        ).copy(photos = Photos(listOf(seen)))
                }, cleaner, photos = {
                    _,
                    _,
                    ->
                    error("no model")
                })
            broken.startScan()
            val state = withTimeout(20_000) { broken.state.first { it.stage is Stage.Found && it.looking == null } }
            assertEquals(3, state.found.size)
            assertEquals(Looked(hasFailed = true), state.looked)
        }

    @Test
    fun `without old photos it says that the AI had nothing to look at`() =
        runBlocking { assertEquals(Looked(), scanned().looked) }

    @Test
    fun `the bin hears about a cleaning and about undo`() =
        runBlocking {
            someJunk()
            val found = scanned().found
            cleanup.tick(found.mapTo(HashSet()) { it.id }, true)
            cleanup.clean(Kind.DOCUMENTS)
            waitFor { it.moved != null }
            withTimeout(20_000) { while (changes.get() < 1) delay(5) }
            cleanup.undo()
            withTimeout(20_000) { while (changes.get() < 2) delay(5) }
        }

    @Test
    fun `what somebody else removed leaves the list and its tick`() =
        runBlocking {
            someJunk()
            scanned()
            cleanup.forgetGone { it.place.name == "a.tmp" }
            val state = cleanup.state.value
            assertEquals(setOf("Download/old.pdf", "Download/older.pdf"), state.found.names())
            assertEquals(emptySet<String>(), state.ticked)
        }

    @Test
    fun `nothing is said to have stayed when it is gone by now`() {
        val app = Finding(appPlace("compass"), 9, 0, Group.UNUSED, Why.UNUSED)
        val state = CleanupState(found = listOf(app), moved = Report(problems = listOf(app to Problem.KEPT)))
        assertEquals(CleanupState(), state.without(setOf(app.id)))
        assertEquals(state, state.without(emptySet()))
    }

    @Test
    fun `cleaning one type leaves the other ticks and can be undone`() =
        runBlocking {
            someJunk()
            scanned()
            val ids =
                cleanup.state.value.found
                    .filter { it.kind == Kind.DOCUMENTS }
            cleanup.tick(ids.mapTo(HashSet()) { it.id }, true)
            cleanup.clean(Kind.DOCUMENTS)
            val after = waitFor { it.moved != null }
            assertEquals(Stage.Found(isWhole = true), after.stage)
            assertEquals(setOf("Music/a.tmp"), after.found.names())
            assertEquals(setOf("Music/a.tmp"), after.chosen.names())
            cleanup.undo()
            waitFor { it.found.size == 3 }
            assertTrue(phone.has("Download/old.pdf"))
        }

    @Test
    fun `what cannot go leaves the list and its ticks`() =
        runBlocking {
            phone.big("Download/old.pdf", 2_000_000)
            phone.big("Download/older.pdf", 3_000_000)
            val found = scanned().found
            phone.root.resolve("Download/older.pdf").delete() // somebody else was quicker
            phone.file(".CleanCore", "in the way") // so nothing can go into the bin
            cleanup.tick(found.mapTo(HashSet()) { it.id }, true)
            cleanup.clean(Kind.DOCUMENTS)
            val after = waitFor { it.moved != null }
            assertEquals(
                setOf(Problem.GONE, Problem.REFUSED),
                after.moved
                    ?.problems
                    ?.map { it.second }
                    ?.toSet(),
            )
            assertEquals(0, after.found.size)
            assertEquals(emptySet<String>(), after.ticked)
        }

    @Test
    fun `the end says what happened and keeps the rest`() =
        runBlocking {
            someJunk()
            scanned()
            cleanup.clean()
            val done = waitFor { it.stage is Stage.Done }
            assertEquals(1, (done.stage as Stage.Done).report.done.size)
            cleanup.showRest()
            assertEquals(2, waitFor { it.stage is Stage.Found }.found.size)
        }

    @Test
    fun `a stop keeps the rest ticked`() =
        runBlocking {
            someJunk()
            val mayStart = CountDownLatch(1)
            val bin =
                Bin({ listOf(phone.top) }, {
                    mayStart.await() // the cleaning waits here, so the stop always comes in the middle
                    Storage.NOW
                })
            val slow =
                Cleanup(scope, { stop, _ -> phone.scan(isStopped = stop) }, Cleaner(bin, Dispatchers.IO, FakeApps()))
            slow.startScan()
            withTimeout(20_000) { slow.state.first { it.stage is Stage.Found } }
            slow.clean()
            slow.stop()
            mayStart.countDown()
            val end = withTimeout(20_000) { slow.state.first { it.stage is Stage.Done } }
            assertEquals(setOf("Music/a.tmp"), end.chosen.names())
            assertTrue(phone.has("Music/a.tmp"))
        }

    @Test
    fun `a folder that is left alone leaves the list and the ticks`() =
        runBlocking {
            someJunk()
            scanned()
            cleanup.leaveOut { it.place.folder == "Music" }
            assertEquals(2, cleanup.state.value.found.size)
            assertEquals(emptySet<String>(), cleanup.state.value.ticked)
        }

    @Test
    fun `a broken scan is not shown as a clean phone`() =
        runBlocking {
            val broken = Cleanup(scope, { _, _ -> error("broken") }, cleaner)
            broken.startScan()
            withTimeout(5_000) { broken.state.first { it.stage is Stage.Failed } }
            Unit
        }

    @Test
    fun `one scan at a time`() =
        runBlocking {
            var starts = 0 // why: counts the scans
            val slow =
                Cleanup(CoroutineScope(Dispatchers.Unconfined), { _, _ ->
                    starts++
                    awaitCancellation()
                }, cleaner)
            repeat(3) { slow.startScan() }
            assertEquals(1, starts)
        }
}
