package com.cleancore.app.apps

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.provider.Settings
import android.view.inputmethod.InputMethodManager

/** Apps that work without being opened: keyboards, helpers, guards, and all that have nothing to open. */
fun Context.neededApps(): (String) -> Boolean {
    val keyboards = getSystemService(InputMethodManager::class.java).enabledInputMethodList.map { it.packageName }
    val guards = getSystemService(DevicePolicyManager::class.java).activeAdmins.orEmpty().map { it.packageName }
    val helpers =
        listOf("enabled_accessibility_services", "enabled_notification_listeners")
            .flatMap {
                Settings.Secure
                    .getString(contentResolver, it)
                    .orEmpty()
                    .split(':')
            }.map { it.substringBefore('/') }
    val needed = (keyboards + guards + helpers).toSet()
    return { it in needed || packageManager.getLaunchIntentForPackage(it) == null }
}
