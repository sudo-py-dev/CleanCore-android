package com.cleancore.app.rocks

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.random.Random

class PackingTest {
    private val phone = Field(width = 380f, height = 420f, gap = 8f, least = 42f)

    private fun check(
        spots: List<Spot>,
        field: Field,
    ) {
        spots.forEach {
            assertTrue("$it is out of $field", it.x - it.radius >= -0.1f && it.x + it.radius <= field.width + 0.1f)
            assertTrue("$it is out of $field", it.y - it.radius >= -0.1f && it.y + it.radius <= field.height + 0.1f)
        }
        spots.forEachIndexed { index, a ->
            spots.drop(index + 1).forEach { b ->
                assertTrue("$a and $b touch", hypot(a.x - b.x, a.y - b.y) >= a.radius + b.radius + field.gap - 0.1f)
            }
        }
    }

    @Test
    fun `no rock lies on another or outside, whatever the sizes are`() {
        val random = Random(1)
        val fields = listOf(phone, phone.copy(width = 288f, height = 260f), phone.copy(width = 420f, height = 200f))
        repeat(300) { round ->
            val sizes = List(random.nextInt(1, 8)) { random.nextLong(1, 10_000_000_000) shr random.nextInt(20) }
            val field = fields[round % fields.size]
            check(pack(sizes, field), field)
        }
    }

    @Test
    fun `more space is a bigger rock, and a small one can still be pressed`() {
        val spots = pack(listOf(300_000_000, 3_700_000_000, 1_200_000_000), phone)
        assertTrue(spots[1].radius > spots[2].radius && spots[2].radius > spots[0].radius)
        assertEquals(phone.least, spots[0].radius, 0.1f)
    }

    @Test
    fun `nothing, no size and no room are no problem`() {
        assertEquals(emptyList<Spot>(), pack(emptyList(), phone))
        assertEquals(1, pack(listOf(0L), phone).size)
        assertEquals(emptyList<Spot>(), pack(listOf(5L), phone.copy(height = 0f)))
        check(pack(List(7) { 5L }, phone.copy(height = 90f)), phone.copy(height = 90f))
    }
}
