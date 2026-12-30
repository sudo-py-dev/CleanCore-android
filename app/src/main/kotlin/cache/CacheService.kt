package com.cleancore.app.cache

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.net.toUri
import com.cleancore.app.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Presses "Clear cache" in Android's settings, only while a cleaning runs. Android lets it see only the pages of the
 * settings, and between two cleanings it does nothing.
 */
class CacheService : AccessibilityService() {
    private val veil by lazy { Veil(this) }
    private val words by lazy { readWords(this) }

    override fun onServiceConnected() {
        now = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        forget()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        forget()
        super.onDestroy()
    }

    private fun forget() {
        veil.hide()
        if (now === this) now = null
    }

    /** It looks at the page by itself, when it needs to. */
    override fun onAccessibilityEvent(event: AccessibilityEvent) = Unit

    override fun onInterrupt() = Unit

    private suspend fun clear(
        id: String,
        name: String,
    ): Boolean? {
        veil.show(name)
        val known = withContext(Dispatchers.Default) { words }
        val page = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$id".toUri())
        startActivity(page.addFlags(FRESH))
        val steps = Steps(name, known)
        // After "Clear cache" some brands ask once more, a moment later. When nothing comes, it is done
        var quiet = 0 // why: counts within this one app
        repeat(LOOKS) {
            if (veil.isTouched) return null
            when (steps.next(texts())) {
                Step.NOTHING_TO_CLEAR -> return true
                Step.PRESSED -> delay(SETTLE_MS)
                Step.WAIT ->
                    if (!steps.isPressed) {
                        lookFurther(it)
                    } else if (++quiet > QUIET) {
                        return true
                    }
            }
            delay(LOOK_MS)
        }
        return false
    }

    /** The button can be further down on a low screen. */
    private fun lookFurther(look: Int) {
        if (look % SCROLL_EACH == SCROLL_EACH - 1) {
            nodes().firstOrNull { it.isScrollable }?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
        }
    }

    private fun nodes(): Sequence<AccessibilityNodeInfo> {
        val root = rootInActiveWindow?.takeIf { it.packageName?.toString() in SETTINGS_APPS } ?: return emptySequence()
        return inside(root, 0)
    }

    private fun inside(
        node: AccessibilityNodeInfo,
        depth: Int,
    ): Sequence<AccessibilityNodeInfo> =
        sequence {
            yield(node)
            if (depth < DEEPEST) {
                for (i in 0 until node.childCount) node.getChild(i)?.let { yieldAll(inside(it, depth + 1)) }
            }
        }

    private fun texts(): List<OnPage> =
        nodes()
            .mapNotNull { node ->
                val text = (node.text ?: node.contentDescription)?.toString()?.trim() ?: return@mapNotNull null
                val button = generateSequence(node) { it.parent }.take(ABOVE).firstOrNull { it.isClickable }
                OnPage(text, (button ?: node).isEnabled && node.isEnabled, button?.let { { it.performAction(PRESS) } })
            }.toList()

    private fun end() {
        if (!veil.isShown) return
        veil.hide()
        startActivity(Intent(this, MainActivity::class.java).addFlags(BACK))
    }

    /** The service runs or not, as Android and the person like it. Without it this way is not ready. */
    object Way : CacheWay {
        override val isReady get() = now != null

        override suspend fun clear(
            id: String,
            name: String,
        ) = withContext(Dispatchers.Main) { now?.clear(id, name) ?: if (now == null) false else null }

        override fun end() {
            now?.mainExecutor?.execute { now?.end() }
        }
    }

    companion object {
        /** Android makes the service itself, and tells only the service about it. */
        @Volatile
        private var now: CacheService? = null // why: see above

        private const val PRESS = AccessibilityNodeInfo.ACTION_CLICK
        private const val FRESH =
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or
                Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
        private const val BACK =
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        private const val LOOK_MS = 120L
        private const val SETTLE_MS = 350L
        private const val LOOKS = 45
        private const val SCROLL_EACH = 12
        private const val QUIET = 5
        private const val ABOVE = 4
        private const val DEEPEST = 40
    }
}
