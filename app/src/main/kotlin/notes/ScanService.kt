package com.cleancore.app.notes

import android.app.ActivityManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.cleancore.app.CleanCoreApp
import com.cleancore.app.R
import com.cleancore.app.clean.Cleanup
import com.cleancore.app.clean.Stage
import com.cleancore.app.settings.inLanguage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

private const val STOP = "stop"

/** No scan needs so long. If something hangs, the battery is safe. */
private val AWAKE_MS = TimeUnit.HOURS.toMillis(1)

/** Tells Android that the person waits for the scan, so it goes on in the background. The scan itself is not here. */
class ScanService : Service() {
    private val app get() = application as CleanCoreApp
    private val words get() = inLanguage(app.settings.state.value.language)
    private var work: Job? = null // why: a second start must not follow twice, and Android can end it
    private var last = 0 // why: only the newest start may end the service
    private val awake by lazy {
        val name = "CleanCore:scan"
        val lock = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, name)
        lock.apply { setReferenceCounted(false) } // two scans in a row need one release
    }

    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        last = startId
        if (intent?.action == STOP) app.cleanup.stopScan()
        if (work?.isActive != true) follow()
        return START_NOT_STICKY
    }

    private fun follow() {
        val news =
            app.cleanup.state.value
                .takeIf { it.isLooking }
                ?.news() ?: return stopSelf(last)
        try {
            val type = ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            ServiceCompat.startForeground(this, NoteKind.SCANNING.id, working(news).build(), type)
        } catch (_: IllegalStateException) {
            // The person left in this moment. The scan goes on as long as Android lets it
            return stopSelf(last)
        }
        awake.acquire(AWAKE_MS)
        work =
            app.background.launch {
                val end = app.cleanup.state.follow { show(NoteKind.SCANNING, working(it)) }
                leave()
                if (end != null && !isSeen()) show(NoteKind.SCANNED, words.noteOf(end))
            }
    }

    private fun working(news: ScanNews): NotificationCompat.Builder {
        val stop = Intent(this, ScanService::class.java).setAction(STOP)
        val press = PendingIntent.getService(this, 0, stop, PendingIntent.FLAG_IMMUTABLE)
        return words
            .noteOf(news)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(R.drawable.ic_close, words.getString(R.string.stop), press)
    }

    private fun leave() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf(last)
    }

    /** Android gives this work 6 hours a day. */
    override fun onTimeout(
        startId: Int,
        fgsType: Int,
    ) = leave()

    override fun onDestroy() {
        work?.cancel()
        if (awake.isHeld) awake.release()
    }

    /** In the app the result is there already. */
    private fun isSeen(): Boolean {
        val me = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(me)
        return me.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    }
}

/** Only what the note is about. A cleaning beside it goes on. */
private fun Cleanup.stopScan() = if (state.value.stage is Stage.Scanning) stop() else stopLook()

/** Starts the service with each scan. Without it the scan works too, only not for long in the background. */
fun CleanCoreApp.keepScanAlive(cleanup: Cleanup) {
    background.launch {
        cleanup.state.map { it.isLooking }.distinctUntilChanged().collect { isLooking ->
            if (isLooking) startScanService()
        }
    }
}

private fun Context.startScanService() {
    try {
        startService(Intent(this, ScanService::class.java))
    } catch (_: IllegalStateException) {
        // Android does not allow it when the person left already
        return
    }
}
