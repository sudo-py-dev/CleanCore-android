package com.cleancore.app

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import com.cleancore.app.clean.Stage
import com.cleancore.app.scan.Group

/** The places that a press opens. A scan, its result and the end are not here: they follow what the app does. */
enum class Screen(
    val group: Group? = null,
) {
    HOME,
    RESULT,
    TEMP(Group.TEMP),
    INSTALLED(Group.INSTALLED),
    INSTALLERS(Group.INSTALLERS),
    OLD(Group.OLD),
    COPIES(Group.COPIES),
    LEFT(Group.LEFT),
    BIN,
    SETTINGS,
    FOLDERS,
    ACCESS,
    ABOUT,
    ;

    /** Without a scan there is nothing to show on these. So it is after Android closed the app. */
    val needsScan get() = this == RESULT || group != null

    companion object {
        fun of(group: Group) = entries.first { it.group == group }
    }
}

/** The open screens, the first one below. Android can close the app, and they are still here after that. */
class ScreenStack(
    start: List<Screen> = listOf(Screen.HOME),
) {
    private val open = mutableStateListOf(*start.toTypedArray())
    val top get() = open.last()
    val canGoBack get() = open.size > 1

    fun open(screen: Screen) {
        if (top != screen) open += screen
    }

    fun back() {
        if (canGoBack) open.removeAt(open.lastIndex)
    }

    fun home() = open.removeRange(1, open.size)

    /** What is really shown for [stage]. */
    fun shownFor(stage: Stage): Screen = if (top.needsScan && stage is Stage.Ready) Screen.HOME else top

    companion object {
        val Saver = listSaver<ScreenStack, Screen>({ it.open.toList() }, ::ScreenStack)
    }
}
