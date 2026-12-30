package com.cleancore.app.result

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import com.cleancore.app.clean.CleanupState
import com.cleancore.app.clean.Stage
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Kind
import com.cleancore.app.scan.Why
import com.cleancore.app.settings.Settings
import com.cleancore.app.ui.Samples
import com.cleancore.app.ui.theme.AppTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

/** The circles stay in sight while a finger moves the photos below them. In 0.1.0 that could end the app. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class PhotoListTest {
    @get:Rule val compose = createComposeRule()

    private fun many(
        why: Why,
        group: Group,
        count: Int,
        size: Long,
    ) = List(count) { Samples.one("DCIM/$why/$it.jpg", size - it, group, why) }

    private val photos =
        many(Why.BIG, Group.OLD, 60, 90_000_000) +
            many(Why.SCREENSHOT, Group.PHOTOS, 200, 1_000_000) +
            many(Why.PAPER, Group.PHOTOS, 30, 1_000_000)
    private var state by mutableStateOf(CleanupState(Stage.Found(true), photos)) // why: photos leave it
    private val grid by lazy { compose.onNode(hasScrollToIndexAction()) }

    /** These moves ended the app within 30 swipes. */
    private val moves = Random(9)

    @Before
    fun open() =
        compose.setContent {
            AppTheme(Settings().appearance) { KindScreen(Kind.PHOTOS, state, null, KindActions(), Samples.picture) }
        }

    private fun SemanticsNodeInteraction.swipe() {
        val isUp = moves.nextInt(3) == 0
        val far = moves.nextFloat()
        performTouchInput {
            if (isUp) {
                swipeUp(bottom * 0.9f, bottom * far * 0.8f, durationMillis = 200)
            } else {
                swipeDown(bottom * 0.3f, bottom * (0.35f + far * 0.6f), durationMillis = 200)
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `up and down again never ends the app`() {
        repeat(60) { grid.swipe() }
        grid.assertExists()
    }

    @Test
    fun `photos that leave while it is scrolled never end the app`() {
        repeat(40) { round ->
            grid.swipe()
            if (round % 4 == 0) compose.runOnUiThread { state = state.copy(found = state.found.drop(4)) }
        }
        grid.assertExists()
    }
}
