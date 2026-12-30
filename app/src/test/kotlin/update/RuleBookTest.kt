package com.cleancore.app.update

import com.cleancore.app.Storage
import com.cleancore.app.on
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.JunkFolder
import com.cleancore.app.scan.Rules
import com.cleancore.app.scan.Why
import com.cleancore.app.scan.rulesIn
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.IOException
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class RuleBookTest {
    @get:Rule val phone = Storage()

    private val inside =
        RuntimeEnvironment
            .getApplication()
            .assets
            .open("rules.json")
            .use { it.reader().readText() }
    private var time = TimeUnit.DAYS.toMillis(20_000) // why: the test moves the clock

    private fun rules(
        junk: String = "",
        folders: String = "",
        format: Int = 1,
    ) = """{"format": $format, "folders": {$folders}, "junk": [$junk]}"""

    private fun book(ask: () -> String?) = RuleBook({ inside }, phone.root.resolve("rules.json"), { time }, ask)

    @Test
    fun `new rules cannot tick`() =
        runBlocking {
            phone.file("NewPhone/dumps/a.bin")
            phone.file("NewApp/a.bin")
            val book =
                book { rules("""{"folder": "NewPhone/dumps", "days": 30}""", """"NewApp": ["org.new.app"]""") }
            book.renewIfDue()
            val result = phone.scan(rules = book.rules())
            assertEquals(Why.KNOWN, result.on("NewPhone/dumps/a.bin")?.why)
            assertEquals(Why.APP_GONE, result.on("NewApp")?.why)
            listOf(Group.OLD, Group.LEFT).forEach { assertFalse(it.isSafe || it.isGone) }
        }

    @Test
    fun `new rules never touch what every phone has, and not what the guard keeps`() =
        runBlocking {
            val strange = listOf("DCIM/Camera", "documents", "../secret", "", "Android/media", ".cleancore/bin", "a//b")
            val bad = strange.joinToString { """{"folder": "$it", "days": 30}""" }
            val taken = rulesIn(rules(bad, """"DCIM": ["org.gone.app"], "a/b": ["org.gone.app"]"""))
            assertEquals(Rules(), taken)
            assertEquals(Rules(), rulesIn(rules("""{"folder": "NewPhone", "days": 1}""")))
            phone.file("NewPhone/key.pem")
            phone.file("NewPhone/new.bin", daysAgo = 5)
            val result = phone.scan(rules = Rules(junk = listOf(JunkFolder("newphone", 30))))
            assertNull(result.on("NewPhone/key.pem"))
            assertNull(result.on("NewPhone/new.bin"))
        }

    @Test
    fun `offline finds the same`() {
        val offline = book { throw IOException() }
        offline.renewIfDue()
        val own = rulesIn(inside)
        assertEquals(own, offline.rules())
        assertTrue(own?.folders?.containsKey("WhatsApp") == true && own.junk.isNotEmpty())
    }

    @Test
    fun `a strange answer changes nothing, and new rules take none away`() {
        listOf("<html>", rules(format = 2), "{}").forEach { answer ->
            book { answer }.renewIfDue()
            assertEquals(rulesIn(inside), book { null }.rules())
        }
        book { rules(folders = """"WhatsApp": ["org.other"]""") }.renewIfDue()
        assertEquals(listOf("com.whatsapp", "org.other"), book { null }.rules().folders["WhatsApp"])
    }

    @Test
    fun `it asks once a week`() {
        val asked = ArrayList<Long>()
        val book =
            book {
                asked += time
                rules()
            }
        repeat(3) { book.renewIfDue() }
        time += TimeUnit.DAYS.toMillis(8)
        book.renewIfDue()
        assertEquals(2, asked.size)
        assertNotNull(book.rules())
    }
}
