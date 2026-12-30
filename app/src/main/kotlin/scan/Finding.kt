package com.cleancore.app.scan

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.cleancore.app.R

/** What belongs together on the result. [isSafe]: ticked from the start. [isGone]: deleted at once, without the bin. */
enum class Group(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    val isSafe: Boolean = false,
    val isGone: Boolean = false,
) {
    TEMP(R.string.group_temp, R.drawable.ic_auto_delete, isSafe = true, isGone = true),
    INSTALLED(R.string.group_installed, R.drawable.ic_android, isSafe = true),
    INSTALLERS(R.string.group_installers, R.drawable.ic_android),
    OLD(R.string.group_old, R.drawable.ic_hourglass),
    COPIES(R.string.group_copies, R.drawable.ic_copy),
    LEFT(R.string.group_left, R.drawable.ic_folder_off),
}

/** The reason that the person reads. */
enum class Why(
    @param:StringRes val label: Int,
) {
    TEMP(R.string.why_temp),
    BROKEN_DOWNLOAD(R.string.why_broken_download),
    LOG(R.string.why_log),
    CRASH(R.string.why_crash),
    CACHE(R.string.why_cache),
    COMPUTER(R.string.why_computer),
    EMPTY_FILE(R.string.why_empty_file),
    EMPTY_FOLDER(R.string.why_empty_folder),
    INSTALLED(R.string.why_installed),
    INSTALLER(R.string.why_installer),
    BROKEN_INSTALLER(R.string.why_broken_installer),
    NEWER_INSTALLER(R.string.why_newer_installer),
    BIG(R.string.why_big),
    OLD_DOWNLOAD(R.string.why_old_download),
    CHAT_MEDIA(R.string.why_chat_media),
    OLD_BACKUP(R.string.why_old_backup),
    UNPACKED(R.string.why_unpacked),
    TRASH(R.string.why_trash),
    OLD_FOLDER(R.string.why_old_folder),
    COPY(R.string.why_copy),
    CHAT_COPY(R.string.why_chat_copy),
    APP_GONE(R.string.why_app_gone),
}

/** One thing that can go. It holds what the scan saw, so a later change is noticed. */
data class Finding(
    val place: Place,
    val size: Long,
    val changed: Long,
    val group: Group,
    val why: Why,
    /** Over 0: a folder with so many files. An empty folder has [isFolder] and 0. */
    val files: Int = 0,
    val isFolder: Boolean = false,
    /** Of a copy: the same file that stays. */
    val stays: FileSeen? = null,
) {
    val id get() = place.path

    /** The folder that the person means with "this folder". Null for a file at the top of the storage. */
    val home get() = if (isFolder) place.path else place.folder.ifEmpty { null }?.let { "${place.root}/$it" }
}

fun FileSeen.asFinding(
    group: Group,
    why: Why,
    stays: FileSeen? = null,
) = Finding(place, size, changed, group, why, stays = stays)

fun FolderSeen.asFinding(
    group: Group,
    why: Why,
) = Finding(place, size, changed, group, why, files, isFolder = true)

/** Looks for one kind of junk. It only reads. */
fun interface Finder {
    suspend fun find(seen: Seen): List<Finding>
}
