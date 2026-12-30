package com.cleancore.app

import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.InstallerState
import com.cleancore.app.scan.Prints
import com.cleancore.app.scan.Progress
import com.cleancore.app.scan.Rules
import com.cleancore.app.scan.ScanResult
import com.cleancore.app.scan.ScanWishes
import com.cleancore.app.scan.Scanner
import kotlinx.coroutines.Dispatchers
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit

/** Real files in a folder that stands for the storage of a phone. The clock stands still. */
class Storage : TemporaryFolder() {
    val top get() = root.path
    private val memory by lazy { File(root.parentFile, "${root.name}-prints") }
    val prints by lazy { Prints(memory) }

    override fun after() {
        memory.delete()
        super.after()
    }

    /** A file that was changed [daysAgo]. Its folders look as old as it. */
    fun file(
        path: String,
        text: String = path,
        daysAgo: Int = 400,
    ): File =
        root.resolve(path).apply {
            parentFile?.mkdirs()
            writeText(text)
            aged(this, daysAgo)
        }

    fun big(
        path: String,
        size: Long,
        daysAgo: Int = 400,
    ): File =
        file(path).apply {
            RandomAccessFile(this, "rw").use { it.setLength(size) }
            aged(this, daysAgo)
        }

    fun folder(
        path: String,
        daysAgo: Int = 400,
    ): File =
        root.resolve(path).apply {
            mkdirs()
            aged(this, daysAgo)
        }

    private fun aged(
        file: File,
        daysAgo: Int,
    ) = generateSequence(file) { it.parentFile }.takeWhile { it != root }.forEach {
        it.setLastModified(NOW - TimeUnit.DAYS.toMillis(daysAgo.toLong()))
    }

    fun has(path: String) = root.resolve(path).exists()

    suspend fun scan(
        installed: Set<String> = APPS,
        leaveAlone: Set<String> = emptySet(),
        installer: (String) -> InstallerState = { InstallerState.NOT_INSTALLED },
        isStopped: () -> Boolean = { false },
        prints: Prints = this.prints,
        rules: Rules = RULES,
        now: () -> Long = { NOW },
        tell: (Progress) -> Unit = {},
    ): ScanResult =
        Scanner(Dispatchers.IO, prints, now, installer) {
            ScanWishes(listOf(top), installed, leaveAlone.mapTo(HashSet()) { "$top/$it" }, 6, rules)
        }.scan(isStopped, tell)

    companion object {
        /** The first minute of 2026. */
        const val NOW = 1_767_225_600_000

        val RULES = Rules(mapOf("Xender" to listOf("cn.xender"), "WhatsApp" to listOf("com.whatsapp")))

        /** A phone has many apps. With fewer the scan does not believe the list. */
        val APPS = (1..30).mapTo(HashSet()) { "com.phone.app$it" } + "com.whatsapp"
    }
}

fun List<Finding>.names() = map { it.place.inside }.toSet()

fun ScanResult.on(path: String) = found.find { it.place.inside == path }
