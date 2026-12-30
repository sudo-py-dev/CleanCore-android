package com.cleancore.app.rocks

import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Kind
import com.cleancore.app.scan.Place
import com.cleancore.app.scan.Why
import org.junit.Assert.assertEquals
import org.junit.Test

class RockTest {
    private fun one(
        name: String,
        size: Long,
    ) = Finding(Place("/s", name), size, 0, Group.OLD, Why.BIG)

    @Test
    fun `the biggest type is first, and its ring is the part that is ticked`() {
        val rocks = rocksOf(listOf(one("a.pdf", 5), one("b.mp4", 30), one("c.mp4", 10)), setOf("/s/c.mp4"))
        assertEquals(listOf(Rock(Kind.VIDEOS, 40, 0.25f), Rock(Kind.DOCUMENTS, 5, 0f)), rocks)
    }

    @Test
    fun `empty files that are ticked have a ring too`() =
        assertEquals(
            listOf(Rock(Kind.DOCUMENTS, 0, 0.5f)),
            rocksOf(listOf(one("a.txt", 0), one("b.txt", 0)), setOf("/s/a.txt")),
        )
}
