package com.cleancore.app.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChosenFolderTest {
    private val roots = listOf("/storage/emulated/0", "/storage/1A2B-3C4D")

    @Test
    fun `a chosen folder is found in the phone and on a card`() {
        assertEquals("/storage/emulated/0/Download/Taxes", pathOf("primary:Download/Taxes", roots))
        assertEquals("/storage/1A2B-3C4D/Photos", pathOf("1A2B-3C4D:Photos", roots))
        assertEquals("/storage/emulated/0/Download/x", pathOf("raw:/storage/emulated/0/Download/x", roots))
    }

    @Test
    fun `a whole storage or a folder of another app is refused`() {
        listOf("primary:", "1A2B-3C4D:", "home:", "FFFF-0000:Photos", "msd:12", "downloads").forEach {
            assertNull(it, pathOf(it, roots))
        }
    }

    @Test
    fun `folders are shown without the start that nobody knows`() {
        val shown = aloneFolders(setOf("/storage/emulated/0/Taxes", "/gone/x"), roots).map { it.shown }
        assertEquals(listOf("/gone/x", "Taxes"), shown)
    }
}
