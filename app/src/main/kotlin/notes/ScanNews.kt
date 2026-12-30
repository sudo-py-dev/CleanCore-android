package com.cleancore.app.notes

import android.content.Context
import com.cleancore.app.R
import com.cleancore.app.clean.CleanupState
import com.cleancore.app.clean.Stage
import com.cleancore.app.ui.sizeText
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** Small steps look smooth. Android drops notes that change more than 5 times a second. */
internal const val EACH_MS = 500L

/** What there is to say about a scan to somebody who is not in the app. */
sealed interface ScanNews {
    data class Files(
        val files: Int,
        val isStopping: Boolean,
    ) : ScanNews

    data class Photos(
        val done: Int,
        val total: Int,
        val size: Long,
    ) : ScanNews

    data class Found(
        val size: Long,
    ) : ScanNews

    data object Failed : ScanNews
}

/** The AI belongs to the scan: without it the result is not whole. */
val CleanupState.isLooking get() = stage is Stage.Scanning || looking != null

/** Null when there is nothing to say: the person stopped it, or went on already. */
fun CleanupState.news(): ScanNews? {
    val stage = stage
    return when {
        stage is Stage.Scanning -> ScanNews.Files(stage.progress.files, stage.isStopping)
        looking != null -> ScanNews.Photos(looking.done, looking.total, found.sumOf { it.size })
        stage is Stage.Failed -> ScanNews.Failed
        stage is Stage.Found && stage.isWhole && looked != null -> ScanNews.Found(found.sumOf { it.size })
        else -> null
    }
}

/** Tells the news until the scan and the AI are done, and gives back the last ones. */
suspend fun StateFlow<CleanupState>.follow(tell: (ScanNews) -> Unit): ScanNews? {
    var last: ScanNews? = null // why: the same words again are only work for the phone
    while (value.isLooking) {
        value.news()?.takeIf { it != last }?.let(tell)
        last = value.news()
        withTimeoutOrNull(EACH_MS) { first { !it.isLooking } }
    }
    return value.news()
}

fun Context.noteOf(news: ScanNews) =
    when (news) {
        is ScanNews.Files ->
            noteOf(NoteKind.SCANNING)
                .setContentTitle(getString(R.string.scanning))
                .setContentText(
                    if (news.isStopping) {
                        getString(R.string.scan_stopping)
                    } else {
                        resources.getQuantityString(R.plurals.scan_files, news.files, news.files)
                    },
                ).setProgress(0, 0, true)
        is ScanNews.Photos ->
            noteOf(NoteKind.SCANNING)
                .setContentTitle(getString(R.string.looking_at_photos, news.done, news.total))
                .setContentText(getString(R.string.weekly_note, resources.sizeText(news.size)).takeIf { news.size > 0 })
                .setProgress(news.total, news.done, false)
        is ScanNews.Found ->
            if (news.size > 0) {
                junkNote(NoteKind.SCANNED, news.size)
            } else {
                noteOf(NoteKind.SCANNED).setContentTitle(getString(R.string.nothing_found))
            }
        ScanNews.Failed -> noteOf(NoteKind.SCANNED).setContentTitle(getString(R.string.scan_failed))
    }
