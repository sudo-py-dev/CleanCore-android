package com.cleancore.app.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.cleancore.app.ui.theme.Appearance
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.IOException

/** After so many months without a change, a file is old. */
val OLD_MONTHS = listOf(3, 6, 12, 24)

data class Settings(
    val appearance: Appearance = Appearance.SYSTEM,
    /** A language code, or empty for the language of the phone. Android 13 and newer keep it themselves. */
    val language: String = "",
    val oldMonths: Int = 6,
    /** Look once a week what could go, and say it. */
    val weekly: Boolean = false,
    /** The full ways of folders where nothing is ever looked at. */
    val leaveAlone: Set<String> = emptySet(),
)

class SettingsStore(
    private val store: DataStore<Preferences>,
    private val scope: CoroutineScope,
) {
    private val saved = store.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }.map(::read)

    // why: the first screen needs the theme and language at once, or it would blink. The file is tiny
    val state: StateFlow<Settings> = saved.stateIn(scope, SharingStarted.Eagerly, runBlocking { saved.first() })

    fun setAppearance(value: Appearance) = change { it[APPEARANCE] = value.name }

    fun setLanguage(value: String) = change { it[LANGUAGE] = value }

    fun setOldMonths(value: Int) = change { it[MONTHS] = value }

    fun setWeekly(value: Boolean) = change { it[WEEKLY] = value }

    fun leaveAlone(folder: String) = change { it[ALONE] = it[ALONE].orEmpty() + folder }

    fun lookAgain(folder: String) = change { it[ALONE] = it[ALONE].orEmpty() - folder }

    private fun change(edit: (MutablePreferences) -> Unit) =
        scope.launch {
            try {
                store.edit(edit)
            } catch (_: IOException) {
                // a full phone. The old choice stays, and the screen shows it
            }
        }

    private fun read(saved: Preferences): Settings {
        val first = Settings()
        return Settings(
            appearance = Appearance.entries.find { it.name == saved[APPEARANCE] } ?: first.appearance,
            language = saved[LANGUAGE] ?: first.language,
            oldMonths = saved[MONTHS]?.takeIf { it in OLD_MONTHS } ?: first.oldMonths,
            weekly = saved[WEEKLY] ?: first.weekly,
            leaveAlone = saved[ALONE] ?: first.leaveAlone,
        )
    }

    private companion object {
        val APPEARANCE = stringPreferencesKey("appearance")
        val LANGUAGE = stringPreferencesKey("language")
        val MONTHS = intPreferencesKey("oldMonths")
        val WEEKLY = booleanPreferencesKey("weekly")
        val ALONE = stringSetPreferencesKey("leaveAlone")
    }
}
