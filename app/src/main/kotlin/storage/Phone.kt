package com.cleancore.app.storage

import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import android.os.storage.StorageManager
import android.provider.MediaStore
import android.provider.MediaStore.Files.FileColumns
import com.cleancore.app.access.Access
import com.cleancore.app.scan.InstallerState
import java.io.IOException

/** What Android knows about this phone. It only reads, and each answer can take a moment. */
class Phone(
    private val context: Context,
) {
    /** The inner storage first, then memory cards. */
    fun roots(): List<String> =
        context
            .getSystemService(StorageManager::class.java)
            .storageVolumes
            .sortedByDescending { it.isPrimary }
            .mapNotNull { it.directory?.path }

    fun installed(): Set<String> = context.packageManager.getInstalledPackages(0).mapTo(HashSet()) { it.packageName }

    fun used(access: Access): Used {
        val stats = context.getSystemService(StorageStatsManager::class.java)
        val total = stats.getTotalBytes(StorageManager.UUID_DEFAULT)
        val free = stats.getFreeBytes(StorageManager.UUID_DEFAULT)
        if (!access.files) return Used(total, free, emptyMap(), knowsApps = false)
        val (photos, files) = media()
        return usedOf(total, free, photos, files, if (access.usage) apps(stats) else null)
    }

    private fun apps(stats: StorageStatsManager): Long? =
        try {
            stats.queryStatsForUser(StorageManager.UUID_DEFAULT, Process.myUserHandle()).let {
                it.appBytes +
                    it.dataBytes
            }
        } catch (_: SecurityException) {
            null
        } catch (_: IOException) {
            null
        }

    /** The size of all photos and videos, and that of all files with them. Android has both in its list already. */
    private fun media(): Pair<Long, Long> {
        val list = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val columns = arrayOf(FileColumns.SIZE, FileColumns.MEDIA_TYPE)
        val sizes = HashMap<Boolean, Long>()
        context.contentResolver.query(list, columns, null, null, null)?.use { rows ->
            while (rows.moveToNext()) {
                sizes.merge(rows.getInt(1) in PICTURES, rows.getLong(0), Long::plus)
            }
        }
        val photos = sizes[true] ?: 0
        return photos to photos + (sizes[false] ?: 0)
    }

    fun installer(path: String): InstallerState {
        val apps = context.packageManager
        val inside = apps.getPackageArchiveInfo(path, 0) ?: return InstallerState.BROKEN
        return try {
            val there = apps.getPackageInfo(inside.packageName, 0).longVersionCode
            if (there >= inside.longVersionCode) InstallerState.INSTALLED else InstallerState.NEWER
        } catch (_: PackageManager.NameNotFoundException) {
            InstallerState.NOT_INSTALLED
        }
    }

    private companion object {
        val PICTURES = setOf(FileColumns.MEDIA_TYPE_IMAGE, FileColumns.MEDIA_TYPE_VIDEO)
    }
}
