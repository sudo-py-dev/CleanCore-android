package com.cleancore.app.weekly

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

private const val CHANNEL = "weekly"
private const val NOTE = 1

fun Context.canNote() = NotificationManagerCompat.from(this).areNotificationsEnabled()

/** One quiet note. A new one takes the place of the old one. */
@SuppressLint("MissingPermission") // it is asked right before
fun Context.noteJunk(size: Long) {
    if (!canNote()) return
    val name = getString(R.string.weekly)
    val notes = getSystemService(NotificationManager::class.java)
    notes.createNotificationChannel(NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_LOW))
    val open = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
    val note =
        NotificationCompat
            .Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(getString(R.string.weekly_note, resources.sizeText(size)))
            .setContentText(getString(R.string.weekly_note_about))
            .setContentIntent(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE))
            .setAutoCancel(true)
            .build()
    NotificationManagerCompat.from(this).notify(NOTE, note)
}
