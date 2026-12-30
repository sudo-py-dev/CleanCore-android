package com.cleancore.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.cleancore.app.settings.Settings
import com.cleancore.app.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SmoothBarTest {
    @get:Rule val compose = createComposeRule()

    private var part by mutableFloatStateOf(0f) // why: the work goes on

    private fun shown(): Float {
        val bar = SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)
        val range: ProgressBarRangeInfo =
            compose.onNode(bar).fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]
        return range.current
    }

    @Test
    fun `big steps become an even way that never goes back`() {
        compose.mainClock.autoAdvance = false
        compose.setContent { AppTheme(Settings().appearance) { SmoothBar(part) } }
        val way =
            (0 until 150).map { frame ->
                if (frame % 30 == 0) part = minOf(1f, part + 0.2f)
                compose.mainClock.advanceTimeByFrame()
                shown()
            }
        val steps = way.zipWithNext { a, b -> b - a }
        assertTrue(steps.min() >= 0f)
        assertTrue("a jump of ${steps.max()}", steps.max() < 0.02f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(1f, shown(), 0.001f)
    }
}
