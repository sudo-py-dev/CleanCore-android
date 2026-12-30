package com.cleancore.app.apps

import com.cleancore.app.scan.Age
import com.cleancore.app.scan.Finder
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Seen
import com.cleancore.app.scan.Why
import com.cleancore.app.scan.appPlace

/**
 * Apps that were not opened for long. An app that Android knows nothing about counts from the day it was installed.
 * Its cache is a finding of its own, so it is not counted here. Keyboards, widgets and the like work without being opened, so [isNeeded] leaves them out.
 */
class UnusedFinder(
    private val apps: () -> List<InstalledApp>,
    private val age: Age,
    private val isNeeded: (id: String) -> Boolean,
) : Finder {
    override suspend fun find(seen: Seen): List<Finding> =
        apps()
            .filter { !it.isSystem && age.isOld(maxOf(it.lastUsed, it.installed)) && !isNeeded(it.id) }
            .map {
                val last = maxOf(it.lastUsed, it.installed)
                Finding(
                    appPlace(it.id),
                    (it.size - it.cache).coerceAtLeast(0),
                    last,
                    Group.UNUSED,
                    Why.UNUSED,
                    title = it.name,
                )
            }
}
