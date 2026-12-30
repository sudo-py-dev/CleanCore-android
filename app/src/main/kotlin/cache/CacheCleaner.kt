package com.cleancore.app.cache

import kotlinx.coroutines.delay

/** What became of the cache of one app. */
sealed interface Cleared {
    data class Gone(
        val size: Long,
    ) : Cleared

    /** The person touched the phone. What is cleared stays cleared, and the rest stays ticked. */
    data object Stopped : Cleared

    /** The page of this phone is another one, or Android did not do it. */
    data object Refused : Cleared
}

/** One way to clear the cache of an app. */
interface CacheWay {
    val isReady: Boolean

    /** True when it did all that is needed. Null when the person stopped it. */
    suspend fun clear(
        id: String,
        name: String,
    ): Boolean?

    /** The last app is done, or there was a stop. */
    fun end() = Unit
}

/**
 * Takes the first way that is ready, and believes it only when Android says that the cache is smaller now. When two
 * apps in a row did not work the others would not either, so it does not try the patience of the person.
 */
class CacheCleaner(
    private val ways: List<CacheWay>,
    private val cacheOf: (id: String) -> Long?,
) {
    val isReady get() = ways.any { it.isReady }
    private var refused = 0 // why: counts within one cleaning

    suspend fun clear(
        id: String,
        name: String,
    ): Cleared {
        if (refused >= GIVES_UP) return Cleared.Refused
        val before = cacheOf(id) ?: return Cleared.Refused
        for (way in ways.filter { it.isReady }) {
            val isDone = way.clear(id, name) ?: return Cleared.Stopped
            val freed = if (isDone) freed(id, before) else 0
            if (freed > 0) {
                refused = 0
                return Cleared.Gone(freed)
            }
        }
        refused++
        return Cleared.Refused
    }

    fun end() {
        refused = 0
        ways.forEach { it.end() }
    }

    /** Android counts again a moment later. */
    private suspend fun freed(
        id: String,
        before: Long,
    ): Long {
        repeat(LOOKS) {
            val freed = before - (cacheOf(id) ?: before)
            if (freed > 0) return freed
            delay(LOOK_MS)
        }
        return 0
    }

    private companion object {
        const val GIVES_UP = 2
        const val LOOKS = 10
        const val LOOK_MS = 200L
    }
}
