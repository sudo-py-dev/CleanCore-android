package com.cleancore.app.scan

import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/** What was found out about files, one line for each, so it is found out only once. Losing it costs only time. */
class Remembered(
    private val file: File,
) {
    private val known = ConcurrentHashMap<String, String>()
    private val used: MutableSet<String> = ConcurrentHashMap.newKeySet()

    operator fun get(key: String): String? {
        used += key
        return known[key]
    }

    operator fun set(
        key: String,
        value: String,
    ) {
        used += key
        known[key] = value
    }

    fun load() {
        try {
            if (file.exists()) {
                file.forEachLine { line ->
                    val end = line.lastIndexOf('\t')
                    if (end > 0) known.putIfAbsent(line.take(end), line.drop(end + 1))
                }
            }
        } catch (_: IOException) {
            known.clear() // it is only faster with it
        }
    }

    /** After whole work only what it asked for stays, so files that are gone are forgotten. */
    fun save(isWhole: Boolean = true) {
        val lines = known.filterKeys { (!isWhole || it in used) && '\n' !in it }.map { (key, one) -> "$key\t$one" }
        try {
            file.parentFile?.mkdirs()
            val next = File(file.path + ".new")
            next.writeText(lines.joinToString("\n"))
            next.renameTo(file)
        } catch (_: IOException) {
            // a full phone. Next time the files are read again
        }
        used.clear()
    }
}

/** A changed file is looked at again. */
internal fun FileSeen.keyFor(what: String) = "$what\t$size\t$changed\t${place.path}"
