package com.cleancore.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.cleancore.app.Storage.Companion.NOW
import com.cleancore.app.clean.CleanupState
import com.cleancore.app.clean.Stage
import com.cleancore.app.scan.FileSeen
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Place
import com.cleancore.app.scan.Why
import com.cleancore.app.scan.appPlace
import com.cleancore.app.scan.cachePlace
import com.cleancore.app.storage.Used
import com.cleancore.app.storage.usedOf
import java.util.concurrent.TimeUnit

/** Made-up things for the pictures. */
object Samples {
    private const val MB = 1_000_000L
    private const val GB = 1_000 * MB
    private const val ROOT = "/storage/emulated/0"

    val used: Used = usedOf(total = 128 * GB, free = 17 * GB, photos = 41 * GB, files = 55 * GB, apps = 38 * GB)

    fun one(
        inside: String,
        size: Long,
        group: Group,
        why: Why,
        daysAgo: Long = 400,
    ) = Finding(Place(ROOT, inside), size, NOW - TimeUnit.DAYS.toMillis(daysAgo), group, why)

    private fun app(
        place: Place,
        name: String,
        size: Long,
        group: Group,
        why: Why,
    ) = Finding(place, size, NOW - TimeUnit.DAYS.toMillis(400), group, why, title = name)

    private val copy =
        one(
            "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video/VID-20250101-WA0003.mp4",
            310 * MB,
            Group.COPIES,
            Why.CHAT_COPY,
        ).let { it.copy(stays = FileSeen(Place(ROOT, "DCIM/Camera/VID_20250101_120000.mp4"), it.size, it.changed)) }

    val found =
        listOf(
            one("Movies/Holiday in the north, the whole film.mp4", 3_400 * MB, Group.OLD, Why.BIG),
            one("Download/Course", 1_200 * MB, Group.OLD, Why.OLD_FOLDER).copy(isFolder = true, files = 48),
            one("Download/manual of the washing machine.pdf", 48 * MB, Group.OLD, Why.OLD_DOWNLOAD),
            one("Documents/trip.zip", 640 * MB, Group.OLD, Why.UNPACKED),
            one("DCIM/.trashed-1-photo.jpg", 4 * MB, Group.OLD, Why.TRASH),
            one("Download/film.mp4.crdownload", 1_100 * MB, Group.TEMP, Why.BROKEN_DOWNLOAD),
            one("DCIM/.thumbnails/1.jpg", 82 * MB, Group.TEMP, Why.CACHE),
            one("Download/maps.apk", 92 * MB, Group.INSTALLED, Why.INSTALLED),
            one("Download/game.apk", 240 * MB, Group.INSTALLERS, Why.INSTALLER),
            one("Android/media/com.gone.game", 730 * MB, Group.LEFT, Why.APP_GONE).copy(isFolder = true, files = 12),
            copy,
            one("Movies/birthday.mp4", 412 * MB, Group.OLD, Why.BIG),
            one("Movies/lecture 4.mp4", 958 * MB, Group.OLD, Why.BIG),
            one("Movies/beach.mp4", 236 * MB, Group.OLD, Why.BIG),
            one("Download/Telegram/clip.mp4", 64 * MB, Group.OLD, Why.OLD_DOWNLOAD),
            one("Pictures/panorama.jpg", 410 * MB, Group.OLD, Why.BIG),
            one("Music/concert.flac", 290 * MB, Group.OLD, Why.BIG),
            one("DCIM/Camera/receipt.jpg", 5 * MB, Group.PHOTOS, Why.PAPER),
            one("DCIM/Camera/warranty.jpg", 4 * MB, Group.PHOTOS, Why.PAPER),
            one("WhatsApp Images/IMG-WA0001.jpg", 2 * MB, Group.PHOTOS, Why.CARD),
            one("WhatsApp Images/IMG-WA0002.jpg", 2 * MB, Group.PHOTOS, Why.CARD),
            one("Pictures/Screenshots/Screenshot_1.jpg", 3 * MB, Group.PHOTOS, Why.SCREENSHOT),
            app(cachePlace("org.chat"), "Chat", 1_300 * MB, Group.CACHE, Why.APP_CACHE),
            app(cachePlace("org.films"), "Films and series", 640 * MB, Group.CACHE, Why.APP_CACHE),
            app(cachePlace("org.maps"), "Maps", 96 * MB, Group.CACHE, Why.APP_CACHE),
            app(appPlace("org.race"), "Night Race 3", 1_800 * MB, Group.UNUSED, Why.UNUSED),
            app(appPlace("org.edit"), "Photo Editor", 260 * MB, Group.UNUSED, Why.UNUSED),
        ).sortedByDescending { it.size }

    val result =
        CleanupState(
            Stage.Found(isWhole = true),
            found,
            found.filter { it.group.isSafe }.map { it.id }.toSet() + "$ROOT/Movies/lecture 4.mp4",
        )

    /** Sky, sun and hills. */
    val photo: ImageBitmap by lazy {
        val bitmap = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.rgb(170, 205, 235))
        Canvas(bitmap).run {
            fun paint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).also { it.color = color }
            drawCircle(110f, 110f, 26f, paint(Color.rgb(255, 240, 200)))
            drawCircle(250f, 330f, 150f, paint(Color.rgb(90, 140, 120)))
            drawCircle(70f, 380f, 190f, paint(Color.rgb(60, 105, 95)))
        }
        bitmap.asImageBitmap()
    }

    val picture: PictureOf = { path, _ -> photo.takeIf { path.endsWith(".mp4") || path.endsWith(".jpg") } }
}
