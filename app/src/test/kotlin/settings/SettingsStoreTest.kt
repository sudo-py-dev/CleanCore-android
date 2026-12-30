package com.cleancore.app.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.cleancore.app.ui.theme.Appearance
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsStoreTest {
    @get:Rule val temporary = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val file by lazy {
        PreferenceDataStoreFactory.create(scope = scope) { temporary.root.resolve("test.preferences_pb") }
    }

    @After
    fun close() = scope.cancel()

    @Test
    fun `every choice is kept`() =
        runBlocking {
            val store = SettingsStore(file, scope)
            store.setAppearance(Appearance.DARK).join()
            store.setOldMonths(12).join()
            store.leaveAlone("/a").join()
            store.leaveAlone("/b").join()
            store.lookAgain("/a").join()
            val wanted = Settings(Appearance.DARK, oldMonths = 12, leaveAlone = setOf("/b"))
            assertEquals(wanted, SettingsStore(file, scope).state.value)
        }

    @Test
    fun `a value from another version is the first one`() =
        runBlocking {
            file.edit { it[intPreferencesKey("oldMonths")] = 0 }
            assertEquals(Settings(), SettingsStore(file, scope).state.value)
        }
}
