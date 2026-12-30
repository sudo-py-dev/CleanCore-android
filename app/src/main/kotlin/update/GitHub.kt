package com.cleancore.app.update

import java.io.IOException
import java.io.Reader
import java.net.HttpURLConnection
import java.net.URI

internal const val WAIT_MS = 10_000
private const val MOST_LETTERS = 200_000

/** Only our own page, and only with https. Without a name, Android would send the name of the phone. */
internal fun connectionTo(page: String) =
    (URI(page).toURL().openConnection() as HttpURLConnection).apply {
        connectTimeout = WAIT_MS
        readTimeout = WAIT_MS
        setRequestProperty("User-Agent", "CleanCore")
    }

/** Null when the page is not there. */
@Throws(IOException::class)
internal fun askGitHub(page: String): String? {
    val connection = connectionTo(page)
    return try {
        when (connection.responseCode) {
            HttpURLConnection.HTTP_OK -> connection.inputStream.reader().use { it.readAtMost(MOST_LETTERS) }
            HttpURLConnection.HTTP_NOT_FOUND -> null
            else -> throw IOException("GitHub said ${connection.responseCode}")
        }
    } finally {
        connection.disconnect()
    }
}

private fun Reader.readAtMost(letters: Int): String =
    buildString {
        val some = CharArray(DEFAULT_BUFFER_SIZE)
        while (length < letters) {
            val count = read(some)
            if (count < 0) break
            append(some, 0, count)
        }
    }
