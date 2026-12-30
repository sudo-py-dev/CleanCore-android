package com.cleancore.app

import com.cleancore.app.clean.Stage
import com.cleancore.app.scan.Kind
import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenStackTest {
    @Test
    fun `after Android closed the app, a list without its scan is not shown`() {
        val stack = ScreenStack(listOf(Screen.HOME, Screen.RESULT, Screen.VIDEOS))
        assertEquals(Screen.HOME, stack.shownFor(Stage.Ready))
        assertEquals(Screen.VIDEOS, stack.shownFor(Stage.Found(isWhole = true)))
        assertEquals(Screen.BIN, ScreenStack(listOf(Screen.HOME, Screen.BIN)).shownFor(Stage.Ready))
    }

    @Test
    fun `every type has its screen, and back ends at the first one`() {
        Kind.entries.forEach { assertEquals(it, Screen.of(it).kind) }
        val stack = ScreenStack()
        stack.open(Screen.SETTINGS)
        stack.open(Screen.SETTINGS)
        repeat(3) { stack.back() }
        assertEquals(Screen.HOME, stack.top)
    }
}
