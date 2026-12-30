package com.cleancore.app.bin

import com.cleancore.app.Storage
import com.cleancore.app.scan.Place
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BinKeeperTest {
    @get:Rule val phone = Storage()

    private val bin by lazy { Bin({ listOf(phone.top) }, { Storage.NOW }) }

    private fun put(vararg names: String): Long {
        val batch = bin.newBatch()
        names.forEach {
            phone.file(it)
            bin.put(Place(phone.top, it), batch)
        }
        return batch
    }

    private fun TestScope.keeper(bin: Bin): BinKeeper {
        val thread = StandardTestDispatcher(testScheduler)
        return BinKeeper(bin, CoroutineScope(thread), thread)
    }

    @Test
    fun `only the ticked ones come back`() =
        runTest {
            put("a.pdf", "b.pdf")
            val keeper =
                BinKeeper(
                    bin,
                    CoroutineScope(StandardTestDispatcher(testScheduler)),
                    StandardTestDispatcher(testScheduler),
                )
            keeper.refresh()
            advanceUntilIdle()
            val a =
                keeper.state.value.files
                    .orEmpty()
                    .first { it.home.inside == "a.pdf" }
            keeper.tick(a.path, true)
            keeper.restore()
            advanceUntilIdle()
            assertTrue(phone.has("a.pdf"))
            val state = keeper.state.value
            assertEquals(listOf("b.pdf"), state.files?.map { it.home.inside })
            assertEquals(BinNews(restored = 1), state.news)
            assertEquals(emptySet<String>(), state.ticked)
        }

    @Test
    fun `emptying one run leaves the others`() =
        runTest {
            put("a.pdf")
            val second = put("b.pdf", "c.pdf")
            val keeper =
                BinKeeper(
                    bin,
                    CoroutineScope(StandardTestDispatcher(testScheduler)),
                    StandardTestDispatcher(testScheduler),
                )
            keeper.deleteBatch(second)
            advanceUntilIdle()
            assertEquals(
                listOf("a.pdf"),
                keeper.state.value.files
                    ?.map { it.home.inside },
            )
            assertEquals(BinNews(deleted = 2), keeper.state.value.news)
        }

    @Test
    fun `a bin that cannot be read is not shown as empty`() =
        runTest {
            val broken = Bin({ error("no storage") }, { Storage.NOW })
            val keeper =
                BinKeeper(
                    broken,
                    CoroutineScope(StandardTestDispatcher(testScheduler)),
                    StandardTestDispatcher(testScheduler),
                )
            keeper.refresh()
            advanceUntilIdle()
            assertTrue(keeper.state.value.hasFailed)
        }
}
