package com.cleancore.app.shizuku

import com.cleancore.app.scan.FEWEST_APPS
import com.cleancore.app.scan.Finder
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.FolderSeen
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Seen
import com.cleancore.app.scan.Why
import com.cleancore.app.scan.asFinding

/** Folders of removed apps in the part that Android hides. Their name is the id of the app, so nothing is guessed. */
class HiddenFinder(
    private val installed: Set<String>,
    private val folders: () -> List<FolderSeen>,
) : Finder {
    override suspend fun find(seen: Seen): List<Finding> =
        if (installed.size < FEWEST_APPS) {
            emptyList()
        } else {
            folders()
                .filter { it.files > 0 && '.' in it.place.name && it.place.name !in installed }
                .map { it.asFinding(Group.LEFT, Why.APP_GONE) }
        }
}
