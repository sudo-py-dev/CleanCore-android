package com.cleancore.app.scan

import com.cleancore.app.Storage
import com.cleancore.app.names
import com.cleancore.app.on
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

/** The same file twice: one always stays, and it is the right one. */
class CopiesTest {
    @get:Rule val phone = Storage()

    @Test
    fun `the gallery copy stays`() =
        runBlocking {
            val photo = "x".repeat(20_000)
            phone.file("DCIM/Camera/a.jpg", photo, daysAgo = 10)
            phone.file(CHAT_PHOTO, photo, daysAgo = 300)
            val result = phone.scan()
            val copy = result.on(CHAT_PHOTO)
            assertEquals(Why.CHAT_COPY, copy?.why)
            assertEquals("DCIM/Camera/a.jpg", copy?.stays?.place?.inside)
            assertNull(result.on("DCIM/Camera/a.jpg"))
        }

    @Test
    fun `one copy always stays`() =
        runBlocking {
            val text = "y".repeat(20_000)
            val all = listOf("Download/a.pdf", "Download/b.pdf", "Documents/c.pdf", "Mystery/d.pdf")
            all.forEach { phone.file(it, text) }
            val found = phone.scan().found
            assertEquals(all.toSet() - "Documents/c.pdf", found.names())
            assertTrue(found.all { it.stays?.place?.inside == "Documents/c.pdf" })
        }

    @Test
    fun `the same size and start is not the same file`() =
        runBlocking {
            val start = "z".repeat(70_000)
            phone.file("Documents/a.bin", start + "1")
            phone.file("Documents/b.bin", start + "2")
            assertEquals(emptySet<String>(), phone.scan().found.names())
        }

    @Test
    fun `the second scan does not read the files again`() =
        runBlocking {
            repeat(2) { phone.file("Documents/$it.pdf", "p".repeat(100_000)) }
            val memory = File(phone.root, ".CleanCore/prints")
            var reads = 0 // why: counts what the scan opens

            fun prints() =
                Prints(memory) {
                    reads++
                    File(it).inputStream()
                }
            assertEquals(1, phone.scan(prints = prints()).found.size)
            val first = reads
            assertEquals(1, phone.scan(prints = prints()).found.size)
            assertEquals(first, reads)
        }

    private companion object {
        const val CHAT_PHOTO = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/IMG-1.jpg"
    }
}
