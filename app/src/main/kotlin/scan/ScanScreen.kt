package com.cleancore.app.scan

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.cleancore.app.R
import com.cleancore.app.planet.Junk
import com.cleancore.app.planet.Planet
import com.cleancore.app.storage.BigNumber
import com.cleancore.app.storage.PlanetPage
import com.cleancore.app.storage.Used
import com.cleancore.app.storage.planetAbout
import com.cleancore.app.ui.SideButton
import com.cleancore.app.ui.counted
import com.cleancore.app.ui.gliding
import com.cleancore.app.ui.sizeText
import com.cleancore.app.ui.together
import kotlin.math.roundToInt

@Composable
fun ScanScreen(
    used: Used?,
    progress: Progress,
    isStopping: Boolean,
    onStop: () -> Unit,
) = PlanetPage(
    stringResource(R.string.scanning),
    planet = { modifier ->
        val groups = progress.found.distinctBy { it.group }.size
        Planet(used?.parts.orEmpty(), Junk.searching(groups), planetAbout(used), modifier, isWorking = true)
    },
    buttons = { SideButton(R.drawable.ic_close, stringResource(R.string.stop), onStop) },
) {
    BigNumber(sizeText(counted(progress.found.sumOf { it.size })), stringResource(R.string.scan_found))
    Files(progress.files)
    Text(
        when {
            isStopping -> stringResource(R.string.scan_stopping)
            progress.now == null -> stringResource(R.string.scan_comparing)
            else -> together(progress.now)
        },
        Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        // A way through folders goes from left to right, also in Hebrew. The words before it do not
        textAlign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) TextAlign.Right else TextAlign.Left,
        overflow = TextOverflow.StartEllipsis,
        maxLines = 1,
        style =
            MaterialTheme.typography.bodyMedium.run {
                if (isStopping || progress.now == null) this else copy(textDirection = TextDirection.Ltr)
            },
    )
}

/** Alone, so only this line is drawn again while the number runs. */
@Composable
private fun Files(count: Int) {
    val shown by gliding(count.toFloat())
    val files = shown.roundToInt()
    Text(pluralStringResource(R.plurals.scan_files, files, files))
}
