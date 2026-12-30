package com.cleancore.app

import com.cleancore.app.clean.Stage
import com.cleancore.app.scan.Group
import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenStackTest {
    @Test
    fun `after Android closed the app, a list without its scan is not shown`() {
        val stack = ScreenStack(listOf(Screen.HOME, Screen.RESULT, Screen.OLD))
        assertEquals(Screen.HOME, stack.shownFor(Stage.Ready))
        assertEquals(Screen.OLD, stack.shownFor(Stage.Found(isWhole = true)))
        assertEquals(Screen.BIN, ScreenStack(listOf(Screen.HOME, Screen.BIN)).shownFor(Stage.Ready))
    }

    @Test
    fun `every group has its screen, and back ends at the first one`() {
        Group.entries.forEach { assertEquals(it, Screen.of(it).group) }
        val stack = ScreenStack()
        stack.open(Screen.SETTINGS)
        stack.open(Screen.SETTINGS)
        repeat(3) { stack.back() }
        assertEquals(Screen.HOME, stack.top)
    }
}
