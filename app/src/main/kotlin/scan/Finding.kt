package com.cleancore.app.scan

import androidx.annotation.StringRes
import com.cleancore.app.R

/** Which finder found it. [isSafe]: ticked from the start. [isGone]: deleted at once, without the bin. */
enum class Group(
    val isSafe: Boolean = false,
    val isGone: Boolean = false,
) {
    TEMP(isSafe = true, isGone = true),
    INSTALLED(isSafe = true),
    INSTALLERS,
    OLD,
    COPIES,
    LEFT,

    /** A guess of the AI, so it is never ticked. */
    PHOTOS,

    /** Ticked only when CleanCore can press the button for it. */
    CACHE(isSafe = true, isGone = true),

    /** Android asks for each one. */
    UNUSED(isGone = true),
}

/** The reason that the person reads. The files of one type are sorted by it. */
enum class Why(
    @param:StringRes val label: Int,
    @param:StringRes val about: Int,
    /** Under a small circle, where the whole name has no room. */
    @param:StringRes val short: Int = label,
) {
    TEMP(R.string.why_temp, R.string.why_temp_about),
    BROKEN_DOWNLOAD(R.string.why_broken_download, R.string.why_broken_download_about),
    LOG(R.string.why_log, R.string.why_log_about),
    CRASH(R.string.why_crash, R.string.why_crash_about),
    CACHE(R.string.why_cache, R.string.why_cache_about),
    COMPUTER(R.string.why_computer, R.string.why_computer_about),
    EMPTY_FILE(R.string.why_empty_file, R.string.why_empty_file_about),
    EMPTY_FOLDER(R.string.why_empty_folder, R.string.why_empty_folder_about),
    INSTALLED(R.string.why_installed, R.string.why_installed_about),
    INSTALLER(R.string.why_installer, R.string.why_installer_about),
    BROKEN_INSTALLER(R.string.why_broken_installer, R.string.why_broken_installer_about),
    NEWER_INSTALLER(R.string.why_newer_installer, R.string.why_newer_installer_about),
    BIG(R.string.why_big, R.string.why_big_about),
    OLD_DOWNLOAD(R.string.why_old_download, R.string.why_old_download_about, R.string.why_old_download_short),
    CHAT_MEDIA(R.string.why_chat_media, R.string.why_chat_media_about, R.string.why_chat_media_short),
    OLD_BACKUP(R.string.why_old_backup, R.string.why_old_backup_about),
    UNPACKED(R.string.why_unpacked, R.string.why_unpacked_about),
    TRASH(R.string.why_trash, R.string.why_trash_about, R.string.why_trash_short),
    KNOWN(R.string.why_known, R.string.why_known_about, R.string.why_known_short),
    OLD_FOLDER(R.string.why_old_folder, R.string.why_old_folder_about),
    COPY(R.string.why_copy, R.string.why_copy_about, R.string.why_copy_short),
    CHAT_COPY(R.string.why_chat_copy, R.string.why_chat_copy_about, R.string.why_chat_copy_short),
    APP_GONE(R.string.why_app_gone, R.string.why_app_gone_about),
    CARD(R.string.why_card, R.string.why_card_about, R.string.why_card_short),
    SCREENSHOT(R.string.why_screenshot, R.string.why_screenshot_about, R.string.why_screenshot_short),
    PAPER(R.string.why_paper, R.string.why_paper_about, R.string.why_paper_short),
    BLURRY(R.string.why_blurry, R.string.why_blurry_about, R.string.why_blurry_short),
    SIMILAR(R.string.why_similar, R.string.why_similar_about, R.string.why_similar_short),
    APP_CACHE(R.string.why_app_cache, R.string.why_app_cache_about),
    UNUSED(R.string.why_unused, R.string.why_unused_about),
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
    /** The name of an app. */
    val title: String? = null,
) {
    val id get() = place.path
    val name get() = title ?: place.name
    val kind = kindOf(place, group, isFolder)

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
