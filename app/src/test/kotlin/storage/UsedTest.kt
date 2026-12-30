package com.cleancore.app.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsedTest {
    @Test
    fun `the parts are always the whole`() {
        val used = usedOf(total = 128, free = 17, photos = 41, files = 55, apps = 38)
        assertEquals(mapOf(Part.SYSTEM to 18L, Part.APPS to 38L, Part.PHOTOS to 41L, Part.OTHER to 14L), used.parts)
        assertEquals(128 - 17L, used.parts.values.sum())
    }

    @Test
    fun `numbers that do not fit together never go below zero`() {
        val used = usedOf(total = 100, free = 50, photos = 45, files = 90, apps = 70)
        assertTrue(used.parts.values.all { it >= 0 })
        assertEquals(50L, used.parts.values.sum())
    }

    @Test
    fun `without the size of apps they are counted with the system`() {
        val used = usedOf(total = 100, free = 50, photos = 10, files = 20, apps = null)
        assertFalse(used.knowsApps)
        assertEquals(30L, used.parts[Part.SYSTEM])
    }
}
