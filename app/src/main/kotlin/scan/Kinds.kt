package com.cleancore.app.scan

/** What the names of files and folders say. Each list is in one place, and all are in small letters. */
object Kinds {
    val pictures = setOf("jpg", "jpeg", "png", "gif", "webp", "heic", "heif", "avif", "bmp", "dng")
    val videos = setOf("mp4", "mkv", "mov", "3gp", "webm", "avi", "m4v", "ts", "flv", "wmv")
    val sounds = setOf("mp3", "m4a", "ogg", "opus", "wav", "flac", "aac", "amr", "wma")
    val documents =
        setOf(
            "pdf",
            "doc",
            "docx",
            "odt",
            "rtf",
            "txt",
            "md",
            "xls",
            "xlsx",
            "ods",
            "csv",
            "ppt",
            "pptx",
            "odp",
            "epub",
        )
    val packed = setOf("zip", "rar", "7z", "tar", "gz", "tgz", "bz2", "xz")
    val installers = setOf("apk", "apks", "xapk", "apkm")

    /** Never offered. Without them somebody can lose their money or their accounts. */
    val keys =
        setOf(
            "kdbx",
            "kdb",
            "key",
            "pem",
            "p12",
            "pfx",
            "jks",
            "keystore",
            "ppk",
            "ovpn",
            "gpg",
            "pgp",
            "asc",
            "kwallet",
            "wallet",
            "psafe3",
            "agilekeychain",
            "opvault",
            "1pif",
            "age",
        )
    val keyNames = setOf("wallet.dat", "id_rsa", "id_ed25519", "id_ecdsa")

    /** The folders that every phone has. They stay, also when they are empty. */
    val standard =
        setOf(
            "alarms",
            "android",
            "audiobooks",
            "dcim",
            "documents",
            "download",
            "downloads",
            "movies",
            "music",
            "notifications",
            "pictures",
            "podcasts",
            "recordings",
            "ringtones",
            "subtitles",
        )
}

/** What belongs to chat apps. */
object Chats {
    private val media =
        listOf(
            "android/media/com.whatsapp/whatsapp/media/",
            "android/media/com.whatsapp.w4b/whatsapp business/media/",
            "whatsapp/media/",
            "whatsapp business/media/",
            "android/media/org.telegram.messenger/telegram/",
            "android/media/com.viber.voip/",
            "telegram/",
            "download/telegram/",
            "pictures/telegram/",
            "viber/",
        )

    /** The person never chose these files, and the chat app needs them. */
    private val inner = listOf("sticker", "wallpaper", "profile photo", "avatar", "notification tone")
    private val backupFolders = setOf("databases", "backups")
    private val datedBackup = Regex("msgstore-\\d{4}-\\d{2}-\\d{2}.*")
    private val signalBackup = Regex("signal-.*\\.backup")

    fun isMedia(place: Place) = media.any(place.key::startsWith) && !isHidden(place) && inner.none { it in place.key }

    /** Android can bring back a chat only from these. */
    fun isBackup(place: Place): Boolean {
        val name = place.key.substringAfterLast('/')
        return signalBackup.matches(name) || ("whatsapp" in place.key && place.folders.any { it in backupFolders })
    }

    /** An older one beside a newer one. It has a date in its name. */
    fun isDated(place: Place) =
        place.key.substringAfterLast('/').let { datedBackup.matches(it) || signalBackup.matches(it) }
}

/** The file or one of its folders starts with a dot. */
fun isHidden(place: Place) = place.inside.startsWith('.') || "/." in place.inside
