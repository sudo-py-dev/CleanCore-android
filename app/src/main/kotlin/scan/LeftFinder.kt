package com.cleancore.app.scan

/** Folders of apps that are not on the phone any more. */
class LeftFinder(
    private val owners: Owners,
) : Finder {
    override suspend fun find(seen: Seen): List<Finding> =
        seen.folders
            .filter { it.files > 0 && owners.of(it.place) == Owner.Gone }
            .map { it.asFinding(Group.LEFT, Why.APP_GONE) }
}
