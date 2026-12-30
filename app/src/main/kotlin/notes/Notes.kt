package com.cleancore.app.notes

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.cleancore.app.MainActivity
import com.cleancore.app.R
import com.cleancore.app.ui.sizeText

/** Each kind has a switch of its own in Android's settings. */
enum class NoteKind(
    val id: Int,
    val channel: String,
    val title: Int,
) {
    WEEKLY(1, "weekly", R.string.weekly),
    SCANNING(2, "scan", R.string.scanning),
    SCANNED(3, "scan", R.string.scanning),
}

fun Context.canNote() = NotificationManagerCompat.from(this).areNotificationsEnabled()

/** A quiet note that opens the app. */
fun Context.noteOf(kind: NoteKind): NotificationCompat.Builder {
    val channel = NotificationChannel(kind.channel, getString(kind.title), NotificationManager.IMPORTANCE_LOW)
    getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    // The open screen stays as it is
    val open = Intent(this, MainActivity::class.java)
    open.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    return NotificationCompat
        .Builder(this, kind.channel)
        .setSmallIcon(R.drawable.ic_launcher_monochrome)
        .setContentIntent(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE))
        .setAutoCancel(true)
}

/** A new one takes the place of the old one of its kind. */
@SuppressLint("MissingPermission") // it is asked right before
fun Context.show(
    kind: NoteKind,
    note: NotificationCompat.Builder,
) {
    if (canNote()) NotificationManagerCompat.from(this).notify(kind.id, note.build())
}

fun Context.takeAway(kind: NoteKind) = NotificationManagerCompat.from(this).cancel(kind.id)

fun Context.junkNote(
    kind: NoteKind,
    size: Long,
) = noteOf(kind)
    .setContentTitle(getString(R.string.weekly_note, resources.sizeText(size)))
    .setContentText(getString(R.string.weekly_note_about))
