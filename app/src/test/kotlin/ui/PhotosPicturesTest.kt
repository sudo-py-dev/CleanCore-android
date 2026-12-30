package com.cleancore.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import com.cleancore.app.R
import com.cleancore.app.clean.CleanupState
import com.cleancore.app.clean.Stage
import com.cleancore.app.result.KindActions
import com.cleancore.app.result.KindScreen
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Kind
import com.cleancore.app.scan.Why
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.RuntimeEnvironment

/** The circles above photos and videos. */
class PhotosPicturesTest(
    private val look: Look,
) : Pictures(look) {
    private fun many(
        why: Why,
        group: Group,
        count: Int,
        size: Long,
    ) = List(count) { Samples.one("DCIM/$why/$it.jpg", size - it, group, why) }

    private val big = many(Why.BIG, Group.OLD, 60, 90_000_000)
    private val ai =
        many(Why.PAPER, Group.PHOTOS, 41, 5_000_000) +
            many(Why.CARD, Group.PHOTOS, 28, 2_000_000) +
            many(Why.BLURRY, Group.PHOTOS, 12, 4_000_000) +
            many(Why.SIMILAR, Group.PHOTOS, 33, 3_000_000) +
            many(Why.SCREENSHOT, Group.PHOTOS, 1_204, 1_000_000)
    private val copies = many(Why.CHAT_COPY, Group.COPIES, 62, 8_000_000)
    private var state by mutableStateOf(CleanupState(Stage.Found(true))) // why: the screen looks at it

    private fun photos(
        name: String,
        found: List<Finding>,
        ticked: List<Finding> = emptyList(),
        press: (ComposeContentTestRule) -> Unit = {},
    ) {
        state = CleanupState(Stage.Found(true), found, ticked.map { it.id }.toSet())
        draw(name, press) { KindScreen(Kind.PHOTOS, state, from = null, KindActions(), Samples.picture) }
    }

    private fun ComposeContentTestRule.circles() = onAllNodes(IS_CIRCLE).fetchSemanticsNodes().map { it.spoken() }

    private fun ComposeContentTestRule.open() = onNode(isSelected()).fetchSemanticsNode().spoken()

    private fun text(id: Int) = RuntimeEnvironment.getApplication().getString(id)

    private fun nameOf(why: Why) = text(why.label)

    private fun ComposeContentTestRule.press(
        why: Why,
        wait: Long = 1_500,
    ) {
        val name = nameOf(why)
        val one = SemanticsMatcher("circle $name") { IS_CIRCLE.matches(it) && it.spoken().startsWith(name) }
        onNode(one).performSemanticsAction(SemanticsActions.OnClick)
        mainClock.advanceTimeBy(wait)
    }

    private fun ComposeContentTestRule.nowFound(found: List<Finding>) {
        runOnUiThread {
            state = state.copy(found = found)
            Snapshot.sendApplyNotifications()
        }
        mainClock.advanceTimeBy(1_500)
    }

    @Test fun `what the AI found is open first`() =
        photos("4-photos", big + copies + ai) {
            assertTrue(it.open().startsWith(nameOf(Why.SCREENSHOT)))
            assertEquals(7, it.circles().size)
        }

    @Test fun `a circle says how many are chosen in it`() =
        photos("4-photos-other", big + copies + ai, ai.take(3)) {
            it.press(Why.BLURRY)
            assertTrue(it.open().startsWith(nameOf(Why.BLURRY)))
            val papers = it.circles().single { name -> name.startsWith(nameOf(Why.PAPER)) }
            assertTrue(papers, papers.endsWith(text(R.string.some_ticked)))
        }

    @Test fun `when the AI finds more the open photos stay`() =
        photos("4-photos-more", big + copies) {
            assertTrue(it.open().startsWith(nameOf(Why.BIG)))
            it.nowFound(big + copies + ai)
            assertTrue(it.open().startsWith(nameOf(Why.BIG)))
            assertEquals(7, it.circles().size)
        }

    @Test fun `when all of one circle went the next one opens`() =
        photos("4-photos-gone", big + ai) {
            it.press(Why.PAPER)
            it.nowFound(big + ai.filter { one -> one.why == Why.CARD })
            assertTrue(it.open().startsWith(nameOf(Why.CARD)))
        }

    @Test fun `scrolled far down the circles are still there`() =
        photos("4-photos-scrolled", big + copies + ai) {
            it.onNode(hasScrollToIndexAction()).performScrollToIndex(30)
        }

    @Test fun `photos come out of the pressed circle`() =
        photos("5-photos-came", big + copies + ai) {
            // On a turned phone the circles scroll away, so the photos have room
            if (look != Look.SIDEWAYS) it.onNode(hasScrollToIndexAction()).performScrollToIndex(30)
            it.press(Why.PAPER, wait = 0)
            moments("5-photos-come")
        }

    @Test fun `one reason needs no circle`() =
        photos("4-photos-one", big.take(4)) { assertEquals(emptyList<String>(), it.circles()) }
}

private val IS_CIRCLE = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

private fun SemanticsNode.spoken() = config[SemanticsProperties.ContentDescription].joinToString()
