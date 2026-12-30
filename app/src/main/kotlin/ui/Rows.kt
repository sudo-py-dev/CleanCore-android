package com.cleancore.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import com.cleancore.app.R
import com.cleancore.app.ui.theme.Corner
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space

/** With text this big, there is no place for two things side by side. */
const val BIG_TEXT = 1.5f

/** Rows that belong together, in one card. */
@Composable
fun RowsCard(
    modifier: Modifier = Modifier,
    rows: @Composable ColumnScope.() -> Unit,
) = Surface(
    modifier.fillMaxWidth(),
    RoundedCornerShape(Corner.card),
    MaterialTheme.colorScheme.surfaceContainer,
) { Column(content = rows) }

/** The same, under their name. */
@Composable
fun Group(
    title: String,
    rows: @Composable ColumnScope.() -> Unit,
) = Column {
    Text(
        title,
        Modifier.padding(start = Space.xs, top = Space.l, bottom = Space.s).semantics { heading() },
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleSmall,
    )
    RowsCard(rows = rows)
}

@Composable
fun RowLine() =
    HorizontalDivider(Modifier.padding(horizontal = Space.l), Size.line, MaterialTheme.colorScheme.outlineVariant)

/** A whole row to press. [about] is its value now. */
@Composable
fun PressRow(
    @DrawableRes icon: Int,
    title: String,
    about: String?,
    modifier: Modifier = Modifier,
    @DrawableRes end: Int = R.drawable.ic_chevron_right,
    control: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) = Surface(onClick, modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainer) {
    Row(
        Modifier.heightIn(min = Size.row).padding(horizontal = Space.l, vertical = Space.s),
        Arrangement.spacedBy(Space.m),
        Alignment.CenterVertically,
    ) {
        val quiet = MaterialTheme.colorScheme.onSurfaceVariant
        Icon(painterResource(icon), null, Modifier.size(Size.icon), quiet)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (about != null) Text(about, color = quiet, style = MaterialTheme.typography.bodyMedium)
        }
        if (control != null) control() else Icon(painterResource(end), null, Modifier.size(Size.iconSmall), quiet)
    }
}

/** On or off. The whole row is the switch. */
@Composable
fun SwitchRow(
    @DrawableRes icon: Int,
    title: String,
    about: String,
    isOn: Boolean,
    onTurn: (Boolean) -> Unit,
) {
    val feel = rememberFeel()
    PressRow(
        icon,
        title,
        about,
        Modifier.semantics {
            role = Role.Switch
            toggleableState = ToggleableState(isOn)
        },
        control = { Switch(isOn, onCheckedChange = null) },
    ) {
        feel.turned(!isOn)
        onTurn(!isOn)
    }
}

/** Things that are set together. */
@Composable
fun ChoiceCard(content: @Composable () -> Unit) =
    Surface(
        shape = RoundedCornerShape(Corner.card),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.fillMaxWidth().padding(Space.l), Arrangement.spacedBy(Space.m)) { content() }
    }
