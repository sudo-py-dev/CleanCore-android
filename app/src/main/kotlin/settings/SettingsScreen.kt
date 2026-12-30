package com.cleancore.app.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleancore.app.R
import com.cleancore.app.access.Access
import com.cleancore.app.ui.ChoiceDialog
import com.cleancore.app.ui.Group
import com.cleancore.app.ui.Page
import com.cleancore.app.ui.PressRow
import com.cleancore.app.ui.RowLine
import com.cleancore.app.ui.SwitchRow
import com.cleancore.app.ui.theme.Appearance
import com.cleancore.app.ui.theme.Space
import com.cleancore.app.update.UpdateRows
import com.cleancore.app.update.UpdateState

class SettingsActions(
    val onAppearance: (Appearance) -> Unit = {},
    val onLanguage: (String) -> Unit = {},
    val onMonths: (Int) -> Unit = {},
    val onWeekly: (Boolean) -> Unit = {},
    val onTurnUpdates: (Boolean) -> Unit = {},
    val onLookForUpdate: () -> Unit = {},
    val onShowUpdate: () -> Unit = {},
    val onFolders: () -> Unit = {},
    val onAccess: () -> Unit = {},
    val onAbout: () -> Unit = {},
    val onBack: () -> Unit = {},
)

private enum class Asked { THEME, LANGUAGE, MONTHS }

/** [language] is the chosen one, or empty for the one of the phone. */
@Composable
fun SettingsScreen(
    settings: Settings,
    language: String,
    access: Access,
    updates: UpdateState,
    actions: SettingsActions,
) {
    var asked by rememberSaveable { mutableStateOf<Asked?>(null) } // why: Compose keeps the open question in here
    Page(stringResource(R.string.settings), onBack = actions.onBack) { modifier ->
        Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = Space.l)) {
            Group(stringResource(R.string.appearance)) {
                val theme = stringResource(settings.appearance.label)
                PressRow(R.drawable.ic_contrast, stringResource(R.string.theme), theme) { asked = Asked.THEME }
                RowLine()
                val name = nameOrPhone(language)
                PressRow(R.drawable.ic_language, stringResource(R.string.language), name) { asked = Asked.LANGUAGE }
            }
            Group(stringResource(R.string.cleaning)) {
                val old = monthsText(settings.oldMonths)
                PressRow(R.drawable.ic_hourglass, stringResource(R.string.old_files), old) { asked = Asked.MONTHS }
                RowLine()
                val count = settings.leaveAlone.size
                val folders =
                    if (count ==
                        0
                    ) {
                        stringResource(R.string.none)
                    } else {
                        pluralStringResource(R.plurals.folders, count, count)
                    }
                PressRow(
                    R.drawable.ic_block,
                    stringResource(R.string.folders_alone),
                    folders,
                    onClick = actions.onFolders,
                )
            }
            Group(stringResource(R.string.weekly)) {
                SwitchRow(
                    R.drawable.ic_notifications,
                    stringResource(R.string.weekly_tell),
                    stringResource(R.string.weekly_about),
                    settings.weekly,
                    actions.onWeekly,
                )
            }
            UpdateRows(updates, actions.onTurnUpdates, actions.onLookForUpdate, actions.onShowUpdate)
            Group(stringResource(R.string.support)) {
                val on = stringResource(R.string.access_count, access.count, Access.ALL)
                PressRow(R.drawable.ic_shield, stringResource(R.string.access), on, onClick = actions.onAccess)
                RowLine()
                PressRow(R.drawable.ic_info, stringResource(R.string.about), null, onClick = actions.onAbout)
            }
        }
    }
    Question(asked, settings, language, actions) { asked = null }
}

@Composable
private fun Question(
    asked: Asked?,
    settings: Settings,
    language: String,
    actions: SettingsActions,
    onClose: () -> Unit,
) = when (asked) {
    null -> Unit
    Asked.THEME ->
        ChoiceDialog(
            stringResource(R.string.theme),
            Appearance.entries.map { it to stringResource(it.label) },
            settings.appearance,
            {
                actions.onAppearance(it)
                onClose()
            },
            onClose,
        )
    Asked.LANGUAGE ->
        ChoiceDialog(
            stringResource(R.string.language),
            (listOf("") + languages).map { it to nameOrPhone(it) },
            language,
            {
                actions.onLanguage(it)
                onClose()
            },
            onClose,
        )
    Asked.MONTHS ->
        ChoiceDialog(
            stringResource(R.string.old_files),
            OLD_MONTHS.map { it to monthsText(it) },
            settings.oldMonths,
            {
                actions.onMonths(it)
                onClose()
            },
            onClose,
        )
}

@Composable
private fun nameOrPhone(code: String) =
    if (code.isEmpty()) stringResource(R.string.same_as_phone) else languageName(code)

@Composable
private fun monthsText(months: Int) = pluralStringResource(R.plurals.months_old, months, months)
