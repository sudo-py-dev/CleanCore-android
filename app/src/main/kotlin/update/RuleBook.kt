package com.cleancore.app.update

import com.cleancore.app.scan.Rules
import com.cleancore.app.scan.rulesIn
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/** The same file that is inside the app, as it is now on the page of the project. */
private const val NEWEST =
    "https://raw.githubusercontent.com/sudo-py-dev/CleanCore-android/main/app/src/main/assets/rules.json"
private val EACH = TimeUnit.DAYS.toMillis(7)

/** The rules inside the app, and what came to them since. Without internet, those inside are enough. */
class RuleBook(
    private val inside: () -> String,
    private val saved: File,
    private val now: () -> Long,
    private val ask: () -> String? = { askGitHub(NEWEST) },
) {
    fun rules(): Rules = (rulesIn(inside()) ?: Rules()) + (savedRules() ?: Rules())

    /** Once a week. Only a list that can be read takes the place of the last one. */
    fun renewIfDue() {
        if (now() - saved.lastModified() in 0..<EACH) return
        try {
            val text = ask() ?: return
            if (rulesIn(text) == null) return
            val next = File(saved.path + ".new")
            next.writeText(text)
            next.setLastModified(now())
            next.renameTo(saved)
        } catch (_: IOException) {
            // No internet, or no space. It asks again the next time
        }
    }

    private fun savedRules(): Rules? =
        try {
            if (saved.exists()) rulesIn(saved.readText()) else null
        } catch (_: IOException) {
            null
        }
}
