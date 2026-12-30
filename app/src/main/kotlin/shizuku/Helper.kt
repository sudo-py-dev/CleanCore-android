package com.cleancore.app.shizuku

import androidx.annotation.Keep
import com.cleancore.app.bin.Mover
import com.cleancore.app.scan.FolderSeen
import com.cleancore.app.scan.Walk
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/** The name of an app as Android allows it. Nothing else ever gets into a command. */
private val APP_ID = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+")
private const val SECONDS = 20L

/** Android's own folders for the files of apps. */
internal val HIDDEN = listOf("Android/data", "Android/obb")

/** Lives in a process that Shizuku starts. There is no app around it, only files and commands. */
@Keep
class Helper : IHelper.Stub() {
    override fun clearCache(app: String): Boolean {
        if (!APP_ID.matches(app)) return false
        return try {
            val work = ProcessBuilder("pm", "clear", "--cache-only", app).redirectErrorStream(true).start()
            val said = work.inputStream.bufferedReader().use { it.readText() }
            work.waitFor(SECONDS, TimeUnit.SECONDS) && work.exitValue() == 0 && "Success" in said
        } catch (_: IOException) {
            false
        }
    }

    override fun hiddenFolders(root: String): List<String> =
        HIDDEN.flatMap { hidden ->
            val names = File(root, hidden).list().orEmpty()
            names.mapNotNull { name -> seen("$root/$hidden/$name")?.let { "$hidden/$name\n$it" } }
        }

    override fun look(folder: String): String = seen(folder).orEmpty()

    private fun seen(folder: String): String? =
        runBlocking { Walk(listOf(folder), { false }) { _, _ -> true }.top() }?.asText()

    override fun move(
        from: String,
        to: String,
    ): String? =
        if (HIDDEN.none { "/$it/" in from || "/$it/" in to } || ".." in from + to) {
            "Not mine"
        } else {
            try {
                Mover().move(File(from), File(to)).let { null }
            } catch (e: IOException) {
                e.javaClass.name
            }
        }

    override fun destroy(): Unit = exitProcess(0)
}

private fun FolderSeen.asText() = "$files\n$size\n$changed"
