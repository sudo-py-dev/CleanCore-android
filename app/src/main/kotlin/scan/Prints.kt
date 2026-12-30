package com.cleancore.app.scan

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

private const val BLOCK = 64 * 1024

/**
 * The fingerprints of files. What was read once is kept in [memory], so the next scan takes a moment.
 * The size and time are part of the key: a changed file is read again.
 */
class Prints(
    memory: File,
    private val open: (path: String) -> InputStream = { File(it).inputStream() },
) {
    private val known = Remembered(memory)

    suspend fun start(file: FileSeen): String? = print(file, BLOCK.toLong())

    suspend fun whole(file: FileSeen): String? = if (file.size <= BLOCK) start(file) else print(file, Long.MAX_VALUE)

    private suspend fun print(
        file: FileSeen,
        limit: Long,
    ): String? {
        val key = file.keyFor(if (limit == BLOCK.toLong()) "s" else "w")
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

    fun load() = known.load()

    fun save() = known.save()
}
