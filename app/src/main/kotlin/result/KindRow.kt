package com.cleancore.app.result

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.cleancore.app.R
import com.cleancore.app.rocks.Rock
import com.cleancore.app.rocks.RockPicture
import com.cleancore.app.rocks.drawRock
import com.cleancore.app.rocks.tickedText
import com.cleancore.app.ui.sizeText
import com.cleancore.app.ui.theme.OnPicture
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space

/** The same as a rock in space, for big text: the words need more room than a rock has. */
@Composable
internal fun KindRow(
    rock: Rock,
    onClick: () -> Unit,
) = Surface(onClick, Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainer) {
    Row(
        Modifier.padding(horizontal = Space.l, vertical = Space.m),
        Arrangement.spacedBy(Space.m),
        Alignment.CenterVertically,
    ) {
        val picture = remember(rock.kind) { RockPicture.of(rock.kind) }
        Box(Modifier.size(Size.thumb), Alignment.Center) {
            Canvas(Modifier.size(Size.thumb)) { drawRock(picture, center, size.minDimension / 2, 0f) }
            Icon(painterResource(rock.kind.icon), null, Modifier.size(Size.iconSmall), OnPicture.text)
        }
        Column(Modifier.weight(1f)) {
            val type = MaterialTheme.typography
            Text(stringResource(rock.kind.label), style = type.bodyLarge)
            Text(sizeText(rock.size), style = type.titleMedium)
            tickedText(
                rock.ticked,
            )?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = type.bodyMedium) }
        }
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            null,
            Modifier.size(Size.iconSmall),
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
