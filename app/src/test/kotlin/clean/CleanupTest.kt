package com.cleancore.app.clean

import com.cleancore.app.Storage
import com.cleancore.app.bin.Bin
import com.cleancore.app.names
import com.cleancore.app.scan.Kind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.CountDownLatch

class CleanupTest {
    @get:Rule val phone = Storage()

    private val scope = CoroutineScope(Dispatchers.Default)
    private val cleaner by lazy { Cleaner(Bin({ listOf(phone.top) }, { Storage.NOW }), Dispatchers.IO, FakeApps()) }
    private val cleanup by lazy { Cleanup(scope, { stop, _ -> phone.scan(isStopped = stop) }, cleaner) }

    @After
    fun close() = scope.cancel()

    private suspend fun waitFor(test: (CleanupState) -> Boolean) = withTimeout(20_000) { cleanup.state.first(test) }

    private suspend fun scanned(): CleanupState {
        cleanup.startScan()
        return waitFor { it.stage is Stage.Found }
    }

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
