package com.cleancore.app.apps

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.IntentSender
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

enum class Removed { GONE, KEPT, REFUSED }

/** So long a question may stay open. After that the work goes on without an answer. */
private const val PATIENCE_MS = 120_000L

/** Android always asks the person itself, so no app can go by mistake. */
class Remover(
    private val context: Context,
) {
    private val installer get() = context.packageManager.packageInstaller
    private val number = AtomicInteger()

    suspend fun remove(id: String): Removed = answered { installer.uninstall(id, it) }

    /** Removes the app and keeps its data and its place. A tap brings it back from its store. */
    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    suspend fun archive(id: String): Removed =
        answered {
            try {
                installer.requestArchive(id, it)
            } catch (e: PackageManager.NameNotFoundException) {
                throw IOException(e)
            }
        }

    private suspend fun answered(ask: (IntentSender) -> Unit): Removed {
        val answer = CompletableDeferred<Removed>()
        // New each time, so a late answer to an older question is not taken for this one
        val action = "${context.packageName}.REMOVED.${number.incrementAndGet()}"
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    from: Context,
                    intent: Intent,
                ) = read(intent)?.let { answer.complete(it) }.let { }
            }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(action),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        return try {
            ask(sender(action))
            withTimeoutOrNull(PATIENCE_MS) { answer.await() } ?: Removed.KEPT
        } catch (_: IOException) {
            Removed.REFUSED
        } catch (_: SecurityException) {
            Removed.REFUSED
        } finally {
            context.unregisterReceiver(receiver)
        }
    }

    // why: Android writes its answer into it, so it cannot be immutable. It goes only to this app
    @SuppressLint("MutableImplicitPendingIntent")
    private fun sender(action: String): IntentSender {
        val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val intent = Intent(action).setPackage(context.packageName)
        return PendingIntent.getBroadcast(context, 0, intent, mutable).intentSender
    }

    /** Null while Android still asks the person. */
    private fun read(intent: Intent): Removed? =
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val question = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
                if (question != null) context.startActivity(question.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                if (question == null) Removed.REFUSED else null
            }
            PackageInstaller.STATUS_SUCCESS -> Removed.GONE
            PackageInstaller.STATUS_FAILURE_ABORTED -> Removed.KEPT
            else -> Removed.REFUSED
        }
}
