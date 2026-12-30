package com.cleancore.app.scan

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** What Android says about an installer. */
enum class InstallerState { INSTALLED, NEWER, NOT_INSTALLED, BROKEN }

/** Installers that were left after they did their work. Ticked only when the app is there, in this version or newer. */
class InstallerFinder(
    private val owners: Owners,
    private val read: (path: String) -> InstallerState,
) : Finder {
    override suspend fun find(seen: Seen): List<Finding> =
        seen.files
            .filter { it.place.ending in Kinds.installers && !owners.isInstalled(it.place) }
            .map { file ->
                currentCoroutineContext().ensureActive()
                // Android reads only the plain kind. The others are several files in one
                when (if (file.place.ending == "apk") read(file.place.path) else null) {
                    InstallerState.INSTALLED -> file.asFinding(Group.INSTALLED, Why.INSTALLED)
                    InstallerState.NEWER -> file.asFinding(Group.INSTALLERS, Why.NEWER_INSTALLER)
                    InstallerState.BROKEN -> file.asFinding(Group.INSTALLERS, Why.BROKEN_INSTALLER)
                    InstallerState.NOT_INSTALLED, null -> file.asFinding(Group.INSTALLERS, Why.INSTALLER)
                }
            }
}
