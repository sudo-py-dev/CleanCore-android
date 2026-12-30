package com.cleancore.app.cache

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StepsTest {
    private val pressed = ArrayList<String>()
    private val words = Words(setOf("Clear cache"), setOf("Storage & cache"), emptySet(), setOf("OK"))
    private val miui = Words(setOf("Clear cache"), setOf("Storage"), setOf("Clear data"), setOf("OK"))

    private fun button(
        text: String,
        isOn: Boolean = true,
    ) = OnPage(text, isOn) { pressed.add(text) }

    private fun steps(
        words: Words = this.words,
        vararg pages: List<OnPage>,
    ) = Steps("Chat", words).let { steps -> pages.map(steps::next) }

    @Test
    fun `storage, then clear cache`() {
        steps(
            words,
            listOf(OnPage("Chat"), button("Uninstall"), button("Storage & cache")),
            listOf(OnPage("Chat"), button("Clear storage"), button("Clear cache")),
        )
        assertEquals(listOf("Storage & cache", "Clear cache"), pressed)
    }

    @Test
    fun `a brand that asks what to clear gets only the cache`() {
        steps(
            miui,
            listOf(OnPage("Chat"), button("Clear data")),
            listOf(button("Clear all data"), button("Clear cache")),
            listOf(OnPage("Clear cache?"), button("Cancel"), button("OK")),
        )
        assertEquals(listOf("Clear data", "Clear cache", "OK"), pressed)
    }

    @Test
    fun `without a choice for the cache the data stays`() {
        steps(
            miui,
            listOf(OnPage("Chat"), button("Clear data")),
            listOf(OnPage("Clear all data?"), button("Cancel"), button("OK")),
        )
        assertEquals(listOf("Clear data"), pressed)
    }

    @Test
    fun `an unknown page is not pressed`() {
        assertEquals(listOf(Step.WAIT), steps(words, listOf(OnPage("Chat"), button("Format"), button("OK"))))
        assertTrue(pressed.isEmpty())
    }

    @Test
    fun `the page of another app is not pressed`() {
        steps(words, listOf(OnPage("Bank"), button("Clear cache")))
        assertTrue(pressed.isEmpty())
    }

    @Test
    fun `a grey button means that there is nothing to clear`() =
        assertEquals(
            listOf(Step.NOTHING_TO_CLEAR),
            steps(words, listOf(OnPage("Chat"), button("Clear cache", isOn = false))),
        )

    @Test
    fun `after the press a grey button says that it worked`() {
        val steps =
            steps(
                words,
                listOf(OnPage("Chat"), button("Clear cache")),
                listOf(OnPage("Chat"), button("Clear cache", isOn = false)),
            )
        assertEquals(listOf(Step.PRESSED, Step.NOTHING_TO_CLEAR), steps)
    }

    @Test
    fun `names that are about more than the cache are left out`() {
        assertTrue(isCacheName("clear_cache_btn_text"))
        assertFalse(isCacheName("clear_data_and_cache"))
        assertFalse(isCacheName("clear_all_cache"))
        assertTrue(isMenuName("app_manager_clear_data"))
        assertFalse(isMenuName("app_manager_clear_all_data"))
        assertFalse(isMenuName("clear_user_data_text"))
    }
}
