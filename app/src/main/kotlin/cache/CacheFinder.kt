package com.cleancore.app.cache

import com.cleancore.app.apps.InstalledApp
import com.cleancore.app.scan.Finder
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Seen
import com.cleancore.app.scan.Why
import com.cleancore.app.scan.cachePlace

/** Below this it is soon there again, and clearing it takes longer than it is worth. */
private const val WORTH = 20_000_000L

/** The pages that clear the cache belong to these, so they stay open. */
internal val SETTINGS_APPS = setOf("com.android.settings", "com.miui.securitycenter")

/** Apps with a big cache. It is not in the storage that the scan can see, so Android is asked. */
class CacheFinder(
    private val apps: () -> List<InstalledApp>,
) : Finder {
    override suspend fun find(seen: Seen): List<Finding> =
        apps()
            .filter { it.cache >= WORTH && it.id !in SETTINGS_APPS }
            .map { Finding(cachePlace(it.id), it.cache, changed = 0, Group.CACHE, Why.APP_CACHE, title = it.name) }
}
