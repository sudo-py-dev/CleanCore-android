package com.cleancore.app.clean

import com.cleancore.app.scan.Finding

/** Answers in order, instead of a phone. */
class FakeApps : AppWork {
    val answers = ArrayDeque<AppResult>()
    var hasEnded = false // why: the test asks for it at the end
        private set

    override suspend fun clean(finding: Finding) = answers.removeFirst()

    override fun end() {
        hasEnded = true
    }
}
