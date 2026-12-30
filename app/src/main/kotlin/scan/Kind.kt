package com.cleancore.app.scan

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.cleancore.app.R

/** What a thing is for the person who owns it. On the result each type is one rock. */
enum class Kind(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    /** Its files are looked at, so they are shown as pictures. */
    val hasPictures: Boolean = false,
    /** All of it goes at once, without the bin. */
    val isGone: Boolean = false,
) {
    VIDEOS(R.string.kind_videos, R.drawable.ic_movie, hasPictures = true),
    PHOTOS(R.string.kind_photos, R.drawable.ic_image, hasPictures = true),
    AUDIO(R.string.kind_audio, R.drawable.ic_music),
    DOCUMENTS(R.string.kind_documents, R.drawable.ic_description),
    APPS(R.string.kind_apps, R.drawable.ic_android),

    /** What apps and computers left. No person made any of it, so it goes at once. */
    JUNK(R.string.kind_junk, R.drawable.ic_auto_delete, isGone = true),
    OTHER(R.string.kind_other, R.drawable.ic_folder),
    CACHE(R.string.kind_cache, R.drawable.ic_cached, isGone = true),

    /** Android removes them, and asks for each one. */
    UNUSED(R.string.kind_unused, R.drawable.ic_apps, isGone = true),
}

private val APPS = setOf(Group.INSTALLED, Group.INSTALLERS, Group.LEFT)

internal fun kindOf(
    place: Place,
    group: Group,
    isFolder: Boolean,
): Kind =
    when {
        group == Group.TEMP -> Kind.JUNK
        group == Group.CACHE -> Kind.CACHE
        group == Group.UNUSED -> Kind.UNUSED
        group in APPS -> Kind.APPS
        isFolder -> Kind.OTHER
        place.ending in Kinds.videos -> Kind.VIDEOS
        place.ending in Kinds.pictures -> Kind.PHOTOS
        place.ending in Kinds.sounds -> Kind.AUDIO
        place.ending in Kinds.documents -> Kind.DOCUMENTS
        place.ending in Kinds.installers -> Kind.APPS
        else -> Kind.OTHER
    }

/** The things of one type with the same reason. */
data class Reason(
    val why: Why,
    val found: List<Finding>,
) {
    val size = found.sumOf { it.size }
    val ids = found.mapTo(HashSet()) { it.id }
    val isFromAi = found.any { it.group == Group.PHOTOS }
}

/** What the AI found comes first, because it is small and would be far below. Then what frees the most. */
fun List<Finding>.reasonsOf(kind: Kind): List<Reason> =
    filter { it.kind == kind }
        .groupBy { it.why }
        .map { (why, found) ->
            Reason(why, found)
        }.sortedWith(compareByDescending<Reason> { it.isFromAi }.thenByDescending { it.size })
