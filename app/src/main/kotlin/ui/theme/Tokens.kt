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
    val iconSmall = 20.dp
    val icon = 24.dp

    /** A little more than an icon to press, because it is a picture to press. */
    val thumb = 52.dp
    val logo = 88.dp
    val preview = 240.dp

    /** Less than this, and the rocks of the planet are only dots. */
    val planetSmall = 176.dp

    /** The title, the big number and two buttons. On a low screen they come before a big planet. */
    val besidePlanet = 400.dp
    val dot = 10.dp
    val bar = 3.dp
    val line = 1.dp
    val contentMax = 640.dp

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

    /** What a finger touched, and numbers. */
    fun <T> touch() = spring<T>(dampingRatio = 0.6f, stiffness = 800f)

    /** The planet, when the finger lets it go. */
    fun <T> planet() = spring<T>(dampingRatio = 0.55f, stiffness = 60f)
}
