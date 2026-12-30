package com.cleancore.app.photos

import com.cleancore.app.scan.FileSeen
import java.util.concurrent.TimeUnit

/** So many of the 64 answers may differ. */
private const val NEAR = 7

/** Photos of the same moment are taken one after the other. */
private val MOMENT = TimeUnit.MINUTES.toMillis(2)

/** A photo with nearly no answers is a wall or the dark, and all of those look alike. */
private const val TOO_PLAIN = 8

/**
 * Photos of the same moment that look nearly alike, each with the one that stays. That is the sharpest, and of equal
 * ones the biggest. Each is compared only with those of its folder, so a copy in a chat is a matter for the copies.
 */
internal fun similar(photos: List<Pair<FileSeen, Look>>): Map<FileSeen, FileSeen> =
    photos
        .filter { (_, look) -> look.shape.countOneBits() in TOO_PLAIN..Long.SIZE_BITS - TOO_PLAIN }
        .groupBy { (file, _) -> file.place.root to file.place.folder }
        .values
        .flatMap(::moments)
        .flatMap { moment ->
            val best = moment.maxWith(compareBy({ it.second.sharpness }, { it.first.size })).first
            moment.map { it.first }.filter { it != best }.map { it to best }
        }.toMap()

/** Every photo of a moment looks like its first one, so a slow walk does not become one moment. */
private fun moments(folder: List<Pair<FileSeen, Look>>): List<List<Pair<FileSeen, Look>>> {
    val moments = ArrayList<ArrayList<Pair<FileSeen, Look>>>()
    folder.sortedBy { it.first.changed }.forEach { photo ->
        val mine =
            moments
                .asReversed()
                .asSequence()
                .takeWhile { photo.first.changed - it.last().first.changed <= MOMENT }
                .firstOrNull { (it.first().second.shape xor photo.second.shape).countOneBits() <= NEAR }
        if (mine == null) moments += arrayListOf(photo) else mine += photo
    }
    return moments.filter { it.size > 1 }
}
