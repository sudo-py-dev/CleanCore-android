package com.cleancore.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.cleancore.app.scan.Kind

internal val LocalIsDark = staticCompositionLocalOf { false }

/** The colors of the planet. The layers go from the core to the outside. */
class PlanetColors(
    val core: Color,
    val apps: Color,
    val photos: Color,
    val other: Color,
    val light: Color,
    val middle: Color,
    val shade: Color,
    val star: Color,
    val orbit: Color,
    /** Found junk. The one orange that means "this can go". */
    val junk: Color,
    val junkLight: Color,
) {
    val spark = Color(0xFFFFE9D6)
    val stone = Color(0xFF6F7C88)
    val stoneLight = Color(0xFFA9B5BF)
}

private val LightPlanet =
    PlanetColors(
        core = Color(0xFFFF9A52),
        apps = Color(0xFFDB5F2C),
        photos = Color(0xFF9C3F28),
        other = Color(0xFF5E3431),
        light = Color(0xFF8FA5B5),
        middle = Color(0xFF4F6778),
        shade = Color(0xFF22323F),
        star = Color(0xFFB9C4CE),
        orbit = Color(0xFF8B99A6),
        junk = Color(0xFFD9541A),
        junkLight = Color(0xFFFFC9A6),
    )

private val DarkPlanet =
    PlanetColors(
        core = Color(0xFFFFA562),
        apps = Color(0xFFE0622D),
        photos = Color(0xFF9A3D26),
        other = Color(0xFF6B3D3D),
        light = Color(0xFF8198AA),
        middle = Color(0xFF3C5364),
        shade = Color(0xFF0F1A23),
        star = Color(0xFF5D6C7B),
        orbit = Color(0xFF4E5D6B),
        junk = Color(0xFFFF9259),
        junkLight = Color(0xFFFFD9C2),
    )

val planetColors @Composable get() = if (LocalIsDark.current) DarkPlanet else LightPlanet

/** The stone of each type. It is the same in light and dark, because a rock has its own light. */
val Kind.stone
    get() =
        when (this) {
            Kind.VIDEOS -> Color(0xFFF0803F)
            Kind.PHOTOS -> Color(0xFFD9A441)
            Kind.AUDIO -> Color(0xFF8F83B5)
            Kind.DOCUMENTS -> Color(0xFF6E9DB5)
            Kind.APPS -> Color(0xFFC0594B)
            Kind.JUNK -> Color(0xFF8796A5)
            Kind.CACHE -> Color(0xFF5CA39B)
            Kind.UNUSED -> Color(0xFFB57F9E)
            Kind.OTHER -> Color(0xFF7F9A72)
        }

/** What is written on a picture or a rock, and the shade below it that keeps it readable. */
object OnPicture {
    val text = Color.White
    val shade = Color.Black
}
