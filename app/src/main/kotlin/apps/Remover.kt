package com.cleancore.app.apps

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Application
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.IntentSender
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.net.toUri
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

enum class Removed { GONE, KEPT, REFUSED }

/** So long a question may stay open. After that the work goes on without an answer. */
private const val PATIENCE_MS = 120_000L

/** After a yes Android still needs a moment. */
private const val LAST_WAIT_MS = 5_000L
private const val LOOK_AGAIN_MS = 200L

fun Context.hasApp(id: String): Boolean =
    try {
        packageManager.getApplicationInfo(id, 0).let { true }
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

/** Android always asks the person itself, so no app can go by mistake. */
class Remover(
    private val context: Context,
) {
    private val installer get() = context.packageManager.packageInstaller
    private val number = AtomicInteger()

    /** Some phones refuse apps that came with them, and yet let them go when the question comes the way of the settings. */
    suspend fun remove(id: String): Removed {
        val answer = answered { installer.uninstall(id, it) }
        if (answer == Removed.REFUSED && context.hasApp(id)) askLikeSettings(id)
        return if (context.hasApp(id)) answer else Removed.GONE
    }

    /** This question gives no answer. So it waits until the app is gone, or until CleanCore is on top again. */
    private suspend fun askLikeSettings(id: String) {
        val app = context.applicationContext as Application
        val back = CompletableDeferred<Unit>()
        val watch =
            object : NoCallbacks {
                override fun onActivityResumed(activity: Activity) = back.complete(Unit).let { }
            }
        app.registerActivityLifecycleCallbacks(watch)
        try {
            val question = Intent(Intent.ACTION_DELETE, "package:$id".toUri())
            context.startActivity(question.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            withTimeoutOrNull(PATIENCE_MS) { back.await() }
            withTimeoutOrNull(LAST_WAIT_MS) { while (context.hasApp(id)) delay(LOOK_AGAIN_MS) }
        } catch (_: ActivityNotFoundException) {
            return // nobody can ask, so the app stays
        } finally {
            app.unregisterActivityLifecycleCallbacks(watch)
        }
    }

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

/** Android wants all seven, and only one matters here. */
private interface NoCallbacks : Application.ActivityLifecycleCallbacks {
    override fun onActivityCreated(
        activity: Activity,
        savedInstanceState: Bundle?,
    ) = Unit

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(
        activity: Activity,
        outState: Bundle,
    ) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit
}
