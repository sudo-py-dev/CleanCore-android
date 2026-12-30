package com.cleancore.app.planet

import com.cleancore.app.storage.Part
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShapeTest {
    private val parts = mapOf(Part.SYSTEM to 25L, Part.APPS to 0L, Part.PHOTOS to 50L, Part.OTHER to 25L)

    @Test
    fun `a layer is as big as its part, and an empty one is not there`() {
        val layers = layers(parts)
        assertEquals(listOf(Part.SYSTEM, Part.PHOTOS, Part.OTHER), layers.map { it.first })
        assertEquals(0.5f, layers.first().second, 0.001f) // a quarter of the area is half of the radius
        assertEquals(1f, layers.last().second, 0.001f)
        assertEquals(emptyList<Any>(), layers(emptyMap()))
    }

    @Test
    fun `a finger finds the layer only on the open side`() {
        val layers = layers(parts)
        assertEquals(Part.SYSTEM, layerAt(layers, 0.3f, 0f))
        assertEquals(Part.OTHER, layerAt(layers, 0.95f, 0f))
        assertNull(layerAt(layers, -0.3f, 0f))
        assertNull(layerAt(layers, 1.2f, 0f))
    }

    @Test
    fun `at the end every rock is burned`() {
        assertTrue(ROCKS.indices.all { burnOf(it, 0f) == 0f && burnOf(it, 1f) == 1f })
        assertTrue(burnOf(0, 0.3f) > burnOf(ROCKS.lastIndex, 0.3f))
    }

    @Test
    fun `found junk is seen, and nothing found is no junk`() {
        assertEquals(0, Junk.found(0).orange)
        assertTrue((1..6).all { Junk.found(it).orange in 3..ROCKS.size })
        assertTrue((0..6).all { groups -> Junk.searching(groups).let { it.orange + it.grey } == ROCKS.size })
    }
}
