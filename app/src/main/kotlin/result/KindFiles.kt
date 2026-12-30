package com.cleancore.app.result

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridPrefetchStrategy
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import com.cleancore.app.R
import com.cleancore.app.scan.Finding
import com.cleancore.app.scan.Group
import com.cleancore.app.scan.Kind
import com.cleancore.app.scan.Reason
import com.cleancore.app.ui.BIG_TEXT
import com.cleancore.app.ui.FileRow
import com.cleancore.app.ui.InCard
import com.cleancore.app.ui.PictureOf
import com.cleancore.app.ui.dayText
import com.cleancore.app.ui.theme.Motion
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space
import kotlinx.coroutines.launch

/**
 * Photos and videos as pictures side by side, and only those of one reason, so nobody scrolls past the others.
 * Everything else has a name to read, so it is a list with all of its reasons.
 */
@Composable
internal fun KindFiles(
    kind: Kind,
    reasons: List<Reason>,
    ticked: Set<String>,
    flight: Flight,
    onTick: (Set<String>, Boolean) -> Unit,
    onShow: (Finding) -> Unit,
    picture: PictureOf,
    modifier: Modifier = Modifier,
) = BoxWithConstraints(modifier) {
    val columns = if (LocalDensity.current.fontScale >= BIG_TEXT) 2 else (maxWidth / Size.tile).toInt().coerceAtLeast(3)
    val hasCircles = kind.hasPictures && reasons.size > 1
    // Kept by its name: when the AI finds more, other photos do not come under the finger
    var openWhy by rememberSaveable { mutableStateOf(reasons.firstOrNull()?.why) } // why: a circle changes it
    val open = reasons.find { it.why == openWhy } ?: reasons.firstOrNull()
    LaunchedEffect(open?.why) { if (open != null) openWhy = open.why }
    val shown = if (hasCircles) listOfNotNull(open) else reasons
    val grid = rememberSafeGrid()
    val scope = rememberCoroutineScope()
    val circles: @Composable () -> Unit = {
        if (open != null) {
            ReasonCircles(reasons, open, ticked, picture) { one, place ->
                if (one.why != open.why) {
                    openWhy = one.why
                    val came = flight.startAgain(place)
                    scope.launch { came.animateTo(1f, tween(Motion.CHANGE_MS, easing = LinearEasing)) }
                    // Its first photos, not where the last ones were scrolled to
                    scope.launch { if (grid.firstVisibleItemIndex > 0) grid.scrollToItem(CIRCLES_AT) }
                }
            }
        }
    }
    val staysInSight = maxHeight >= Size.keepsCircles
    LazyVerticalGrid(
        GridCells.Fixed(columns),
        state = grid,
        contentPadding = PaddingValues(bottom = Space.s),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        wide("sum") { KindSum(kind, reasons, ticked) }
        if (hasCircles) {
            if (staysInSight) stickyHeader(CIRCLES) { circles() } else wide(CIRCLES, circles)
        }
        shown.forEachIndexed { number, reason ->
            wide(reason.why.name) { ReasonHeader(reason, ticked) { onTick(reason.ids, it) } }
            val before = shown.take(number).sumOf { it.found.size }
            itemsIndexed(
                reason.found,
                key = { _, one -> one.id },
                span = { _, _ -> GridItemSpan(if (kind.hasPictures) 1 else maxLineSpan) },
                contentType = { _, _ -> kind.hasPictures },
            ) { index, one ->
                val isOn = one.id in ticked
                val flying = Modifier.animateItem().flying(flight, before + index, isOn)
                val tick = { on: Boolean -> onTick(setOf(one.id), on) }
                if (kind.hasPictures) {
                    FileTile(one, isOn, tick, { onShow(one) }, picture, flying.padding(bottom = Space.s))
                } else {
                    InCard(index, reason.found.size, flying) {
                        FileRow(
                            one.name,
                            one.place,
                            one.id,
                            one.isFolder,
                            one.size,
                            about(one),
                            isOn,
                            tick,
                            { onShow(one) },
                            picture,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The grid of Compose 1.13 keeps rows ready around the screen. It gives circles that stay in sight the row -1, asks for
 * that row on the way back up, and the app ends. The older way to get rows ready does not keep any.
 */
@OptIn(ExperimentalFoundationApi::class)
@Suppress("DEPRECATION")
@Composable
private fun rememberSafeGrid() = rememberLazyGridState(prefetchStrategy = remember { LazyGridPrefetchStrategy() })

private const val CIRCLES = "circles"

/** Right after the sum. */
private const val CIRCLES_AT = 1

private fun LazyGridScope.wide(
    key: String,
    content: @Composable () -> Unit,
) = item(key, { GridItemSpan(maxLineSpan) }) { Box(Modifier.animateItem()) { content() } }

/** The reason stands above all of them, so a row says only what is its own. */
@Composable
private fun about(one: Finding): String {
    // Android does not say since when a cache is there
    if (one.group == Group.CACHE) return ""
    val day = LocalResources.current.dayText(one.changed, hasYear = true)
    val files = if (one.files > 0) pluralStringResource(R.plurals.files, one.files, one.files) + "  " else ""
    return "$files$day" + staysText(one)?.let { "\n$it" }.orEmpty()
}
