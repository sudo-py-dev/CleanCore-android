package com.cleancore.app.access

import android.app.AppOpsManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.Process
import android.provider.Settings
import androidx.core.net.toUri

/** What the person let the app see. Android can take it back at any time, so it is asked again each time. */
data class Access(
    val files: Boolean,
    val usage: Boolean,
) {
    val count get() = listOf(files, usage).count { it }

    companion object {
        const val ALL = 2
    }
}

fun Context.readAccess(): Access {
    val usage =
        getSystemService(AppOpsManager::class.java)
            .checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
    return Access(Environment.isExternalStorageManager(), usage == AppOpsManager.MODE_ALLOWED)
}

/** Opens the page with the switch, or the list with all apps where a phone has no such page. False: it has neither. */
fun Context.askForFiles() =
    openFirst(
        ownPage(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION),
        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION),
    )

fun Context.askForUsage() =
    openFirst(ownPage(Settings.ACTION_USAGE_ACCESS_SETTINGS), Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))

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
