package com.cleancore.app.cache

/** A text on a page of Android's settings. [press] is null when nothing happens by pressing it. */
class OnPage(
    val text: String,
    val isOn: Boolean = true,
    val press: (() -> Boolean)? = null,
)

/** The words of this phone, in its language. Only these are ever pressed. */
class Words(
    /** "Clear cache". */
    val cache: Set<String>,
    /** The row that leads to that button. */
    val storage: Set<String>,
    /** On some brands a button "Clear data" asks first what to clear. Empty on all others. */
    val menu: Set<String>,
    /** "OK", only after "Clear cache" was pressed. */
    val yes: Set<String>,
)

enum class Step { PRESSED, WAIT, NOTHING_TO_CLEAR }

/**
 * Finds the way to "Clear cache" for one app. It presses nothing it does not know, and nothing at all before it
 * sees the name of the app, so the page of another app is safe. "Clear data" is pressed only where [Words.menu] says
 * that it opens a choice, and in that choice only "Clear cache".
 */
class Steps(
    private val app: String,
    private val words: Words,
) {
    private val done = HashSet<Set<String>>()
    val isPressed get() = words.cache in done

    fun next(page: List<OnPage>): Step {
        val cache = page.filter { it.text in words.cache }
        val isEmpty = cache.isNotEmpty() && cache.none { it.isOn }
        if (isPressed) return pressOnce(page, words.yes) ?: if (isEmpty) Step.NOTHING_TO_CLEAR else Step.WAIT
        // From the page of the right app a press leads only to its own pages
        val isRightApp = done.isNotEmpty() || page.any { it.text == app }
        return when {
            !isRightApp -> Step.WAIT
            isEmpty -> Step.NOTHING_TO_CLEAR
            else ->
                pressOnce(page, words.cache) ?: pressOnce(page, words.storage) ?: pressOnce(page, words.menu)
                    ?: Step.WAIT
        }
    }

    private fun pressOnce(
        page: List<OnPage>,
        known: Set<String>,
    ): Step? {
        if (known in done) return null
        val press = page.firstNotNullOfOrNull { one -> one.press?.takeIf { one.isOn && one.text in known } }
        if (press == null || !press()) return null
        done += known
        return Step.PRESSED
    }
}
