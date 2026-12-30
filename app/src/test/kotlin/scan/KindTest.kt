package com.cleancore.app.scan

import org.junit.Assert.assertEquals
import org.junit.Test

class KindTest {
    private fun kind(
        inside: String,
        group: Group = Group.OLD,
        isFolder: Boolean = false,
    ) = kindOf(Place("/storage/emulated/0", inside), group, isFolder)

    @Test
    fun `a file is what the person would call it`() {
        assertEquals(Kind.VIDEOS, kind("Movies/film.MP4"))
        assertEquals(Kind.PHOTOS, kind("DCIM/.trashed-1-photo.jpg"))
        assertEquals(Kind.AUDIO, kind("Music/song.mp3", Group.COPIES))
        assertEquals(Kind.DOCUMENTS, kind("Download/manual.pdf"))
        assertEquals(Kind.APPS, kind("Download/game.apk", Group.COPIES))
        assertEquals(Kind.OTHER, kind("Documents/trip.zip"))
        assertEquals(Kind.OTHER, kind("Documents/noending"))
    }

    @Test
    fun `where it was found can say more than its name`() {
        assertEquals(Kind.JUNK, kind("DCIM/.thumbnails/1.jpg", Group.TEMP))
        assertEquals(Kind.APPS, kind("Android/media/com.gone.game", Group.LEFT, isFolder = true))
        assertEquals("a folder is not a photo", Kind.OTHER, kind("Pictures/trip.jpg", isFolder = true))
    }

    @Test
    fun `the reason that frees the most comes first, and other types are not in it`() {
        fun one(
            name: String,
            size: Long,
            why: Why,
        ) = Finding(Place("/s", name), size, 0, Group.OLD, why)
        val found =
            listOf(
                one("a.mp4", 1, Why.TRASH),
                one("b.mp4", 5, Why.BIG),
                one("c.mp4", 2, Why.TRASH),
                one("d.pdf", 9, Why.BIG),
            )
        val reasons = found.reasonsOf(Kind.VIDEOS)
        assertEquals(listOf(Why.BIG, Why.TRASH), reasons.map { it.why })
        assertEquals(listOf(5L, 3L), reasons.map { it.size })
    }

    @Test
    fun `what the AI found comes before all other photos, also when it frees less`() {
        fun one(
            name: String,
            size: Long,
            why: Why,
            group: Group,
        ) = Finding(Place("/s", name), size, 0, group, why)
        val found =
            listOf(
                one("a.jpg", 900, Why.BIG, Group.OLD),
                one("b.jpg", 2, Why.CARD, Group.PHOTOS),
                one("c.jpg", 5, Why.PAPER, Group.PHOTOS),
            )
        assertEquals(listOf(Why.PAPER, Why.CARD, Why.BIG), found.reasonsOf(Kind.PHOTOS).map { it.why })
    }
}
