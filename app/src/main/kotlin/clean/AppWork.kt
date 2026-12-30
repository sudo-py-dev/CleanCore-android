package com.cleancore.app.clean

import com.cleancore.app.apps.Removed
import com.cleancore.app.apps.Remover
import com.cleancore.app.cache.CacheCleaner
import com.cleancore.app.cache.Cleared
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group

/** What became of a thing that is an app and not a file. */
sealed interface AppResult {
    data class Done(
        val size: Long,
    ) : AppResult

    data class Stays(
        val problem: Problem,
    ) : AppResult

    /** The person stopped everything. */
    data object Stop : AppResult
}

/** Android does these, not CleanCore: it clears the cache of an app, and removes one after it asked. */
interface AppWork {
    suspend fun clean(finding: Finding): AppResult

    fun end() = Unit
}

class PhoneAppWork(
    private val caches: CacheCleaner,
    private val remover: Remover,
) : AppWork {
    override suspend fun clean(finding: Finding): AppResult {
        val id = finding.place.inside
        if (finding.group == Group.UNUSED) {
            return when (remover.remove(id)) {
                Removed.GONE -> AppResult.Done(finding.size)
                Removed.KEPT -> AppResult.Stays(Problem.KEPT)
                Removed.REFUSED -> AppResult.Stays(Problem.REFUSED)
            }
        }
        return when (val end = caches.clear(id, finding.name)) {
            is Cleared.Gone -> AppResult.Done(end.size)
            Cleared.Refused -> AppResult.Stays(Problem.CACHE)
            Cleared.Stopped -> AppResult.Stop
        }
    }

    override fun end() = caches.end()
}
