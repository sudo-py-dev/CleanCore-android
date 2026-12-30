package com.cleancore.app.storage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.coerceAtLeast
import com.cleancore.app.ui.BIG_TEXT
import com.cleancore.app.ui.Page
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space

/** How much of the height is the planet. The rest is words and rows. */
private const val PLANET_PART = 0.45f

/**
 * The page of the first screen, the scan and the end. The planet has the same place on all three, so it stays while the
 * words change. In a wide window it stands beside them.
 */
@Composable
fun PlanetPage(
    title: String,
    planet: @Composable (Modifier) -> Unit,
    action: @Composable () -> Unit = {},
    buttons: @Composable () -> Unit,
    words: @Composable ColumnScope.() -> Unit,
) = BoxWithConstraints(Modifier.fillMaxSize(), Alignment.TopCenter) {
    // From the whole window, not from what the buttons leave, so it stands at the same place on every screen
    val high = minOf(maxHeight * PLANET_PART, maxHeight - Size.besidePlanet).coerceAtLeast(Size.planetSmall)
    if (maxWidth >= Size.twoPanes && maxWidth > maxHeight) {
        Row(Modifier.fillMaxSize()) {
            planet(Modifier.weight(1f).fillMaxHeight().windowInsetsPadding(WindowInsets.safeDrawing))
            Page(title, Modifier.weight(1f), action = action, bottom = buttons) { inside ->
                Column(inside.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m), content = words)
            }
        }
    } else {
        Page(title, action = action, bottom = buttons) { inside ->
            Column(
                inside.verticalScroll(rememberScrollState()).padding(bottom = Space.s),
                Arrangement.spacedBy(Space.m),
            ) {
                planet(Modifier.fillMaxWidth().height(high))
                words()
            }
        }
    }
}

/** The one number of the screen, and what it means. */
@Composable
fun BigNumber(
    number: String,
    meaning: String,
    modifier: Modifier = Modifier,
) = Column(modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
    val isBigText = LocalDensity.current.fontScale >= BIG_TEXT
    val type = MaterialTheme.typography
    Text(number, style = if (isBigText) type.headlineLarge else type.displayMedium)
    Text(meaning, color = MaterialTheme.colorScheme.onSurfaceVariant, style = type.bodyLarge)
}
