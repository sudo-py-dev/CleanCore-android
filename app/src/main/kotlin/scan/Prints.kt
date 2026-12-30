package com.cleancore.app.scan

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

private const val BLOCK = 64 * 1024

/**
 * The fingerprints of files. What was read once is kept in [memory], so the next scan takes a moment.
 * The size and time are part of the key: a changed file is read again.
 */
class Prints(
    private val memory: File,
    private val open: (path: String) -> InputStream = { File(it).inputStream() },
) {
    private val known = ConcurrentHashMap<String, String>()
    private val used: MutableSet<String> = ConcurrentHashMap.newKeySet()

    suspend fun start(file: FileSeen): String? = print(file, BLOCK.toLong())

    suspend fun whole(file: FileSeen): String? = if (file.size <= BLOCK) start(file) else print(file, Long.MAX_VALUE)

    private suspend fun print(
        file: FileSeen,
        limit: Long,
    ): String? {
        val key = "${if (limit == BLOCK.toLong()) "s" else "w"}\t${file.size}\t${file.changed}\t${file.place.path}"
        used += key
        return known[key] ?: read(file.place.path, limit)?.also { known[key] = it }
    }

    /** Null when it cannot be read. */
    private suspend fun read(
        path: String,
        limit: Long,
    ): String? =
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            val block = ByteArray(BLOCK)
            open(path).use { input ->
                var left = limit // why: a plain read loop, for files of gigabytes
                while (left > 0) {
                    currentCoroutineContext().ensureActive()
                    val count = input.read(block, 0, minOf(left, BLOCK.toLong()).toInt())
                    if (count < 0) break
                    digest.update(block, 0, count)
                    left -= count
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (_: IOException) {
            null
        }

    fun load() {
        try {
            if (memory.exists()) {
                memory.forEachLine { line ->
                    val end = line.lastIndexOf('\t')
                    if (end > 0) known[line.take(end)] = line.drop(end + 1)
                }
            }
        } catch (_: IOException) {
            known.clear() // it is only faster with it
        }
    }

    /** Only what this scan asked for, so files that are gone are forgotten. */
    fun save() {
        val lines = known.filterKeys { it in used && '\n' !in it }.map { (key, print) -> "$key\t$print" }
        try {
            memory.parentFile?.mkdirs()
            val next = File(memory.path + ".new")
            next.writeText(lines.joinToString("\n"))
            next.renameTo(memory)
        } catch (_: IOException) {
            // a full phone. The next scan reads the files again
        }
        used.clear()
    }
}
