package com.cleancore.app.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.cleancore.app.rocks.ROCK_TAG
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space
import kotlin.math.abs

private const val BARS_PX = 96

/** A phone with a clock at the top and three buttons at the bottom. */
val PHONE_BARS: WindowInsetsCompat =
    WindowInsetsCompat
        .Builder()
        .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(0, BARS_PX / 2, 0, BARS_PX))
        .build()

/**
 * What a person would call "not aligned", "too small", "cut off" or "3 of what?". An empty list: the screen is neat.
 * [hasKeys]: a calculator, a code or a calendar, where a number alone is right.
 */
fun ComposeContentTestRule.crooked(hasKeys: Boolean = false): List<String> {
    val page = onAllNodes(isRoot()).fetchSemanticsNodes().first().boundsInRoot
    val seen = onAllNodes(hasClickAction()).fetchSemanticsNodes().map { Thing(it, page) }
    val all = seen.filter { it.isWhole }
    // What lies on another one, such as a small button on a photo, has its place from that one
    val things = all.filterNot { one -> seen.any { it.isAround(one) } }
    val texts = onAllNodes(HAS_TEXT, useUnmergedTree = true).fetchSemanticsNodes()
    val isPhonePage = onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty() && page.width < 600 * density.density
    return texts.mapNotNull(::brokenText) +
        all.filter { it.isTiny }.map { "${it.name}: too small" } +
        (if (hasKeys) emptyList() else all.filter { it.isBareNumber }.map { "${it.name}: a number of what?" }) +
        if (isPhonePage) places(things.filterNot { it.isRock }, page) else emptyList()
}

private fun places(
    things: List<Thing>,
    page: Rect,
): List<String> =
    things.flatMap { one ->
        val row = things.filter { it.box.top < one.box.center.y && it.box.bottom > one.box.center.y }
        val beside = row.filter { it.box.right <= one.box.left || it.box.left >= one.box.right }
        val first = (beside + one).minBy { it.start }
        val last = (beside + one).minBy { it.end }
        val isInMiddle = abs(first.start - last.end) < 1 && first.start >= Space.l.value * 3
        val isGrid =
            one.isTile ||
                things.any {
                    it.box.bottom <= one.box.top &&
                        it.box.left == one.box.left &&
                        it.box.width == one.box.width
                }
        // A small thing alone in its row, such as a menu, stands on one of the two lines
        val isSmallAlone = beside.isEmpty() && one.box.width < page.width / 2
        val isOneEnough = isSmallAlone && (isOnLine(one.start) || isOnLine(one.end))
        val isFree = isInMiddle || isOneEnough || one.isBesideMore
        listOfNotNull(
            "under Android's bar".takeIf { !one.scrolls && one.box.bottom > page.bottom - BARS_PX },
            "not in the middle of its row".takeIf { beside.any { abs(it.box.center.y - one.box.center.y) > 1 } },
            "does not start on the line of the page".takeIf { !isFree && one == first && !isOnLine(one.start) },
            "does not end on the line of the page".takeIf { !isFree && !isGrid && one == last && !isOnLine(one.end) },
        ).map { "${one.name}: $it" }
    }

/** There are two lines: the edge of the page, and the inside of a card. */
private fun isOnLine(place: Float) = listOf(Space.l, Space.l * 2).any { abs(it.value - place) < 1 }

private class Thing(
    private val node: SemanticsNode,
    private val page: Rect,
) {
    private val dp = node.layoutInfo.density.density
    private val words = node.config.getOrNull(SemanticsProperties.Text)?.joinToString()
    val name = words ?: node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: "No name"
    val isBareNumber = words.orEmpty().let { text -> text.isNotEmpty() && text.all(Char::isDigit) }
    val isRock = node.config.getOrNull(SemanticsProperties.TestTag) == ROCK_TAG

    /** A photo in a grid. The last row can be half full. */
    val isTile = node.size.width == node.size.height && node.size.width > Size.touchMin.value * dp + 1
    private val around = generateSequence(node.parent) { it.parent }
    val scrolls = around.any { SemanticsProperties.VerticalScrollAxisRange in it.config }

    /** In a row that goes on to the side, so what is seen of it can start and end anywhere. */
    val isBesideMore = around.any { SemanticsProperties.HorizontalScrollAxisRange in it.config }
    val isWhole =
        node.boundsInRoot.size.let {
            abs(it.width - node.size.width) < 1 &&
                abs(it.height - node.size.height) < 1
        }
    val isTiny = minOf(node.size.width, node.size.height) < Size.touchMin.value * dp - 1

    // Of an icon alone the icon counts, not the empty space to press around it
    private val isIcon = words == null && node.size.width <= Size.touchMin.value * dp + 1
    val box = node.boundsInRoot.let { if (isIcon) it.deflate((it.width - Size.icon.value * dp) / 2) else it }
    private val isRtl = node.layoutInfo.layoutDirection == LayoutDirection.Rtl
    val start = (if (isRtl) page.right - box.right else box.left) / dp
    val end = (if (isRtl) box.left else page.right - box.right) / dp

    fun isAround(other: Thing) =
        other !== this &&
            node.size.width > other.node.size.width &&
            box.contains(other.box.center) &&
            box.overlaps(other.box)
}

private val HAS_TEXT = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)

private fun brokenText(node: SemanticsNode): String? {
    val found = mutableListOf<TextLayoutResult>()
    val isRead = node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(found) ?: false
    val layout = found.firstOrNull().takeIf { isRead } ?: return null
    val text = layout.layoutInput.text.text
    val lines = 0 until layout.lineCount
    val isEllipsized = lines.any(layout::isLineEllipsized)
    val isWider = lines.any { layout.getLineRight(it) - layout.getLineLeft(it) > node.size.width + 1 }
    val isHigher = layout.getLineBottom(layout.lineCount - 1) > node.size.height + 1
    val isInWord = { at: Int ->
        at in 1 until text.length &&
            text[at - 1].isLetterOrDigit() &&
            text[at].isLetterOrDigit()
    }
    return when {
        !isEllipsized && (isWider || isHigher) -> "\"$text\": cut off"
        !isEllipsized && lines.any { isInWord(layout.getLineEnd(it)) } -> "\"$text\": a word is broken in two"
        else -> null
    }
}
