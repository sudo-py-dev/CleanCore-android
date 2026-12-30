package com.cleancore.app.ui.theme

import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.dp

object Space {
    val none = 0.dp
    val hair = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

object Corner {
    val picture = 12.dp
    val card = 20.dp

    /** Buttons, chips and fields: half as round as they are high, so their ends are round. */
    val control = 28.dp
    val sheet = 28.dp
}

/** What can be pressed is never under [touchMin], also when it looks smaller. */
object Size {
    val touchMin = 48.dp
    val mainButton = 56.dp
    val row = 60.dp
    val iconTiny = 14.dp
    val iconSmall = 20.dp
    val icon = 24.dp

    /** A little more than an icon to press, because it is a picture to press. */
    val thumb = 52.dp
    val logo = 88.dp
    val preview = 240.dp

    /** Less than this, and the rocks of the planet are only dots. */
    val planetSmall = 176.dp

    /** The title, the big number, what each color is and two rows of buttons. On a low screen they come before a big planet. */
    val besidePlanet = 460.dp

    /** How far a rock goes from its middle. The name has to fit on the smallest one. */
    val rockLeast = 42.dp
    val rockMost = 140.dp

    /** From here on a rock has room for bigger letters. */
    val rockBig = 60.dp
    val rockHuge = 100.dp

    /** The rocks need so much height. On a lower screen the page scrolls. */
    val rockField = 300.dp
    val rockFieldOfFew = 150.dp
    val rockFieldMost = 560.dp

    /** The total and two lines, above the rocks. */
    val aboveRocks = 140.dp
    val rockInHeader = 104.dp
    val tile = 140.dp
    val tick = 24.dp

    /** One reason above the photos, and the room for its name. On a phone half of the next one is seen. */
    val circle = 64.dp
    val circleRoom = 76.dp

    /** From here on the circles stay in sight while the photos scroll. */
    val keepsCircles = 400.dp
    val dot = 10.dp
    val bar = 3.dp
    val line = 1.dp

    /** Around a small thing on a picture. */
    val edge = 1.5.dp
    val ring = 3.dp
    val contentMax = 640.dp

    /** Less than this, and the words of three buttons in a row are broken. */
    val threeButtons = 280.dp

    /** From here on the planet stands beside the rest. */
    val twoPanes = 720.dp
}

object Motion {
    /** The parts of the planet and the free space. */
    const val LAYER_MS = 500

    /** All rocks burn up, one after the other. */
    const val BURN_MS = 900

    /** Once around the planet, while the phone really works. */
    const val ORBIT_MS = 24_000

    /** A rock breaks, and the others leave. */
    const val BREAK_MS = 380

    /** The files spring out of it, one after the other. */
    const val SPRING_OUT_MS = 1_000

    /** The photos of a pressed circle come out of it. Shorter, because it is pressed often. */
    const val CHANGE_MS = 600

    /** The chosen files go into the button. */
    const val LEAVE_MS = 650
    const val COUNT_MS = 600

    /** Once up and down, for a rock that floats. */
    const val FLOAT_MS = 6_000

    /** What a finger touched, and numbers. */
    fun <T> touch() = spring<T>(dampingRatio = 0.6f, stiffness = 800f)

    /** How far the work is. It keeps its speed when the next step comes, and never goes back. */
    fun <T> glide() = spring<T>(dampingRatio = 1f, stiffness = 25f)

    /** The planet, when the finger lets it go. */
    fun <T> planet() = spring<T>(dampingRatio = 0.55f, stiffness = 60f)
}
