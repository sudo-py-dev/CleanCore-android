package com.cleancore.app.access

import android.app.AppOpsManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.Process
import android.provider.Settings
import androidx.core.net.toUri
import com.cleancore.app.CleanCoreApp
import com.cleancore.app.cache.CacheService
import com.cleancore.app.shizuku.Shizuku

/** What the person let the app see. Android can take it back at any time, so it is asked again each time. */
data class Access(
    val files: Boolean,
    val usage: Boolean,
    /** The service that presses "Clear cache". */
    val cache: Boolean = false,
    val shizuku: Shizuku.State = Shizuku.State.MISSING,
) {
    val canClearCache get() = cache || shizuku == Shizuku.State.READY
    val count get() = listOf(files, usage, cache).count { it }

    companion object {
        const val ALL = 3
    }
}

fun Context.readAccess(): Access {
    val usage =
        getSystemService(AppOpsManager::class.java)
            .checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
    val helpers = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
    val own = ComponentName(this, CacheService::class.java)
    return Access(
        Environment.isExternalStorageManager(),
        usage == AppOpsManager.MODE_ALLOWED,
        helpers.split(':').any { ComponentName.unflattenFromString(it) == own },
        (applicationContext as CleanCoreApp).shizuku.state,
    )
}

/** Opens the page with the switch, or the list with all apps where a phone has no such page. False: it has neither. */
fun Context.askForFiles() =
    openFirst(
        ownPage(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION),
        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION),
    )

fun Context.askForUsage() =
    openFirst(ownPage(Settings.ACTION_USAGE_ACCESS_SETTINGS), Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))

fun Context.askForCache() = openFirst(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

/** The page of an app. "Allow restricted settings" is there, and the way to clear its cache by hand. */
fun Context.openAppPage(id: String = packageName) =
    tryToOpen(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$id".toUri()))

/** Its own question, its app where a person starts it, or the page that explains it. */
fun Context.askForShizuku(): Boolean {
    val shizuku = (applicationContext as CleanCoreApp).shizuku
    return when (shizuku.state) {
        Shizuku.State.MISSING -> tryToOpen(Intent(Intent.ACTION_VIEW, Shizuku.PAGE.toUri()))
        Shizuku.State.NOT_ALLOWED -> shizuku.ask().let { true }
        else -> packageManager.getLaunchIntentForPackage(Shizuku.APP)?.let(::tryToOpen) ?: false
    }
}

private fun Context.ownPage(action: String) = Intent(action, "package:$packageName".toUri())

private fun Context.openFirst(vararg pages: Intent) = pages.any(::tryToOpen)

/** False when no app on this phone can do it. */
fun Context.tryToOpen(intent: Intent): Boolean =
    try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false // an app that answers, but not to us
    }
