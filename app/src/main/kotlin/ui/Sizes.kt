package com.cleancore.app.ui

import android.content.res.Resources
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import com.cleancore.app.R
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val THOUSAND = 1_000.0

/** 14.2 GB, counted in thousands as Android's own settings do. It stays on one line, and in Hebrew from left to right. */
fun Resources.sizeText(bytes: Long): String {
    val units = listOf(R.string.bytes, R.string.kilobytes, R.string.megabytes, R.string.gigabytes)
    val steps = generateSequence(bytes.toDouble()) { it / THOUSAND }.take(units.size).toList()
    // 999.96 would be written as 1,000
    val level = steps.indexOfFirst { it < THOUSAND - 0.5 }.takeIf { it >= 0 } ?: units.lastIndex
    val number = NumberFormat.getInstance(configuration.locales[0])
    number.maximumFractionDigits = if (level < 2 || steps[level] >= 100) 0 else 1
    return together(getString(units[level], number.format(steps[level])).replace(' ', '\u00A0'))
}

/** A number, a name or a way through folders inside a sentence. Without it, it jumps to the wrong side in Hebrew. */
fun together(text: String) = "\u2068$text\u2069"

/** A long file name may go on in the next line after a sign, and not in the middle of a word. */
fun withBreaks(name: String) = name.replace(Regex("(?<=[-_/])"), "\u200B")

/** 6 January, or 6 Jan 2023 with [hasYear]. */
fun Resources.dayText(
    time: Long,
    hasYear: Boolean = false,
): String {
    val locale = configuration.locales[0]
    val form = DateFormat.getBestDateTimePattern(locale, if (hasYear) "dMMMy" else "dMMMM")
    return DateTimeFormatter.ofPattern(form, locale).withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(time))
}

@Composable
fun sizeText(bytes: Long): String = LocalResources.current.sizeText(bytes)
