package com.cleancore.app.apps

import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Process
import androidx.core.graphics.drawable.toBitmap
import java.io.IOException
import java.util.concurrent.TimeUnit

/** What Android says about one app. [lastUsed] is 0 when it does not know. */
data class InstalledApp(
    val id: String,
    val name: String,
    val size: Long,
    val cache: Long,
    val lastUsed: Long,
    val installed: Long,
    /** It came with the phone, so it cannot be removed. */
    val isSystem: Boolean,
)

/** Reads sizes and times. That works only with usage access, and without it there are no apps here. */
class InstalledApps(
    private val context: Context,
    private val hasAccess: () -> Boolean,
    private val now: () -> Long,
) {
    private val packages get() = context.packageManager
    private val stats get() = context.getSystemService(StorageStatsManager::class.java)

    fun all(): List<InstalledApp> {
        if (!hasAccess()) return emptyList()
        val used = lastUsed()
        return packages.getInstalledPackages(0).mapNotNull { one ->
            val about = one.applicationInfo?.takeIf { one.packageName != context.packageName } ?: return@mapNotNull null
            val sizes = sizes(about) ?: return@mapNotNull null
            InstalledApp(
                one.packageName,
                about.loadLabel(packages).toString(),
                sizes.first,
                sizes.second,
                used[one.packageName] ?: 0,
                one.firstInstallTime,
                about.flags and ApplicationInfo.FLAG_SYSTEM != 0,
            )
        }
    }

    fun icon(
        id: String,
        px: Int,
    ): Bitmap? =
        try {
            packages.getApplicationIcon(id).toBitmap(px, px)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }

    /** Null when Android does not say it. */
    fun cacheOf(id: String): Long? =
        try {
            sizes(packages.getApplicationInfo(id, 0))?.second
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }

    /** All of the app, and its cache alone. */
    private fun sizes(app: ApplicationInfo): Pair<Long, Long>? =
        try {
            val sizes = stats.queryStatsForPackage(app.storageUuid, app.packageName, Process.myUserHandle())
            sizes.appBytes + sizes.dataBytes to sizes.cacheBytes
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }

    private fun lastUsed(): Map<String, Long> =
        context
            .getSystemService(UsageStatsManager::class.java)
            .queryUsageStats(UsageStatsManager.INTERVAL_YEARLY, now() - TWO_YEARS, now())
            .orEmpty()
            .groupBy({ it.packageName }, { it.lastTimeUsed })
            .mapValues { it.value.max() }

    private companion object {
        val TWO_YEARS = TimeUnit.DAYS.toMillis(730)
    }
}
