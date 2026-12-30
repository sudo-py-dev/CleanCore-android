package com.cleancore.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.performClick
import com.cleancore.app.Storage.Companion.NOW
import com.cleancore.app.clean.CleanupState
import com.cleancore.app.clean.Report
import com.cleancore.app.clean.Stage
import com.cleancore.app.result.KindActions
import com.cleancore.app.result.KindScreen
import com.cleancore.app.result.ResultActions
import com.cleancore.app.result.ResultScreen
import com.cleancore.app.rocks.ROCK_TAG
import com.cleancore.app.rocks.RockMemory
import com.cleancore.app.scan.Kind
import org.junit.Assert.assertEquals
import org.junit.Test

/** The main motion: a rock breaks into its files, the chosen ones go into the button, and a smaller rock comes back. */
class RockPicturesTest(
    look: Look,
) : Pictures(look) {
    private val memory = RockMemory()
    private var open by mutableStateOf<Kind?>(null) // why: it changes while the pictures are drawn
    private var state by mutableStateOf(Samples.result) // why: the same

    @Composable
    private fun App() =
        when (val kind = open) {
            null -> ResultScreen(state, true, memory, ResultActions(onOpen = { open = it }))
            else ->
                KindScreen(
                    kind,
                    state,
                    memory.brokeAt,
                    KindActions(onClean = ::clean, onEmpty = { open = null }, onBack = { open = null }),
                    Samples.picture,
                )
        }

    private fun clean() {
        val gone = state.chosen.filter { it.kind == open }
        state = CleanupState(Stage.Found(true), state.found - gone.toSet(), emptySet(), Report(gone, batch = NOW))
    }

    @Test fun rock() {
        draw("7-rock") { App() }
        val rocks = compose.onAllNodes(hasTestTag(ROCK_TAG))
        // With big text they are rows
        if (rocks.fetchSemanticsNodes().isEmpty()) return
        rocks[0].performClick()
        moments("7-rock-1-breaks")
        assertEquals(Kind.VIDEOS, open)
        compose.onNode(hasText("958", substring = true) and hasClickAction() and isToggleable().not()).performClick()
        moments("7-rock-2-goes")
        open = null
        moments("7-rock-3-back")
    }
}
