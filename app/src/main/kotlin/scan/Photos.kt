package com.cleancore.app.scan

import java.util.concurrent.TimeUnit

/** Photos that no rule claimed. The AI looks at them after the scan, and [mayOffer] is Guard's last word. */
class Photos(
    val files: List<FileSeen> = emptyList(),
    val mayOffer: (Finding) -> Boolean = { true },
)

private val A_MONTH = TimeUnit.DAYS.toMillis(30)

/** Icons and stickers are smaller. They are not worth a look. */
private const val LEAST = 15_000L

/** The oldest are first. A new photo is still needed, and one in the folder of an app belongs to that app. */
internal fun photosIn(
    seen: Seen,
    owners: Owners,
    now: Long,
): List<FileSeen> =
    seen.files
        .filter { file ->
            file.place.ending in Kinds.pictures &&
                file.size >= LEAST &&
                file.changed < now - A_MONTH &&
                !isHidden(file.place) &&
                (Chats.isMedia(file.place) || !owners.isInstalled(file.place))
        }.sortedBy { it.changed }
