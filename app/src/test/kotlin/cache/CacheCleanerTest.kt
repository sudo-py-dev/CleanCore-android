package com.cleancore.app.cache

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class CacheCleanerTest {
    private val sizes = mutableMapOf("a" to 100L, "b" to 100L, "c" to 100L)
    private val asked = ArrayList<String>()

    private fun way(
        isReady: Boolean = true,
        work: (String) -> Boolean?,
    ) = object : CacheWay {
        override val isReady = isReady

        override suspend fun clear(
            id: String,
            name: String,
        ) = work(id).also { asked += id }
    }

    @Test
    fun `it says how much is really gone`() =
        runTest {
            val cleaner = CacheCleaner(listOf(way { sizes.put(it, 5).let { true } })) { sizes[it] }
            assertEquals(Cleared.Gone(95), cleaner.clear("a", "A"))
        }

    @Test
    fun `a pressed button without less cache is not called done`() =
        runTest {
            assertEquals(Cleared.Refused, CacheCleaner(listOf(way { true })) { sizes[it] }.clear("a", "A"))
        }

    @Test
    fun `the next way is tried when the first one fails`() =
        runTest {
            val ways =
                listOf(way { false }, way(isReady = false) { error("not ready") }, way { sizes.remove(it) != null })
            val cleaner = CacheCleaner(ways) { sizes.getOrDefault(it, 0) }
            assertEquals(Cleared.Gone(100), cleaner.clear("a", "A"))
        }

    @Test
    fun `after two that did not work it does not open the others`() =
        runTest {
            val cleaner = CacheCleaner(listOf(way { false })) { sizes[it] }
            listOf("a", "b", "c").forEach { assertEquals(Cleared.Refused, cleaner.clear(it, it)) }
            assertEquals(listOf("a", "b"), asked)
            cleaner.end()
            cleaner.clear("c", "C")
            assertEquals(listOf("a", "b", "c"), asked)
        }

    @Test
    fun `a touch stops the cache`() =
        runTest { assertEquals(Cleared.Stopped, CacheCleaner(listOf(way { null })) { sizes[it] }.clear("a", "A")) }
}
