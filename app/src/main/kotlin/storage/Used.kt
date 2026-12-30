package com.cleancore.app.storage

import androidx.annotation.StringRes
import com.cleancore.app.R

/** What fills the storage, from the core of the planet to its outside. */
enum class Part(
    @param:StringRes val label: Int,
) {
    SYSTEM(R.string.part_system),
    APPS(R.string.part_apps),
    PHOTOS(R.string.part_photos),
    OTHER(R.string.part_other),
}

/** [parts] and [free] together are always [total]. */
data class Used(
    val total: Long,
    val free: Long,
    val parts: Map<Part, Long>,
    /** False: Android did not say how big the apps are, so they are counted with the system. */
    val knowsApps: Boolean,
)

/** What Android says does not always fit together, because each number comes from another place. Here it does. */
fun usedOf(
    total: Long,
    free: Long,
    photos: Long,
    files: Long,
    apps: Long?,
): Used {
    val used = (total - free).coerceAtLeast(0)
    val pictures = photos.coerceIn(0, used)
    val other = (files - photos).coerceIn(0, used - pictures)
    val known = (apps ?: 0).coerceIn(0, used - pictures - other)
    val parts =
        mapOf(
            Part.SYSTEM to used - pictures - other - known,
            Part.APPS to known,
            Part.PHOTOS to pictures,
            Part.OTHER to other,
        )
    return Used(total, free, parts, knowsApps = apps != null)
}
