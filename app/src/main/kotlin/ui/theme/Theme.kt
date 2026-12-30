package com.cleancore.app.ui.theme

import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.cleancore.app.R

enum class Appearance(
    @param:StringRes val label: Int,
) {
    SYSTEM(R.string.same_as_phone),
    LIGHT(R.string.light),
    DARK(R.string.dark),
}

private class Palette(
    val background: Color,
    val card: Color,
    val text: Color,
    val quietText: Color,
    val main: Color,
    val onMain: Color,
    val second: Color,
    val onSecond: Color,
    val border: Color,
    val line: Color,
    val error: Color,
)

private val Light =
    Palette(
        background = Color(0xFFEEF1F4),
        card = Color(0xFFFFFFFF),
        text = Color(0xFF10171F),
        quietText = Color(0xFF56626F),
        main = Color(0xFFB5410C),
        onMain = Color(0xFFFFFFFF),
        second = Color(0xFFD9E0E7),
        onSecond = Color(0xFF10171F),
        border = Color(0xFF75818E),
        line = Color(0xFFDDE3E9),
        error = Color(0xFFA3162B),
    )

private val Dark =
    Palette(
        background = Color(0xFF080D13),
        card = Color(0xFF121A23),
        text = Color(0xFFEAEFF4),
        quietText = Color(0xFF94A2B1),
        main = Color(0xFFFF9259),
        onMain = Color(0xFF2D1000),
        second = Color(0xFF202C38),
        onSecond = Color(0xFFEAEFF4),
        border = Color(0xFF708090),
        line = Color(0xFF24303C),
        error = Color(0xFFFFB3B8),
    )

private fun Palette.colors() =
    lightColorScheme(
        primary = main,
        onPrimary = onMain,
        primaryContainer = main,
        onPrimaryContainer = onMain,
        inversePrimary = onMain,
        secondary = second,
        onSecondary = onSecond,
        secondaryContainer = second,
        onSecondaryContainer = onSecond,
        tertiary = main,
        onTertiary = onMain,
        tertiaryContainer = main,
        onTertiaryContainer = onMain,
        background = background,
        onBackground = text,
        surface = background,
        onSurface = text,
        surfaceVariant = line,
        onSurfaceVariant = quietText,
        surfaceTint = main,
        inverseSurface = text,
        inverseOnSurface = background,
        error = error,
        onError = background,
        errorContainer = error,
        onErrorContainer = background,
        outline = border,
        outlineVariant = line,
        scrim = Color.Black,
        surfaceBright = card,
        surfaceDim = background,
        surfaceContainerLowest = background,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = card,
        surfaceContainerHighest = card,
        primaryFixed = main,
        primaryFixedDim = main,
        onPrimaryFixed = onMain,
        onPrimaryFixedVariant = onMain,
        secondaryFixed = second,
        secondaryFixedDim = second,
        onSecondaryFixed = onSecond,
        onSecondaryFixedVariant = onSecond,
        tertiaryFixed = main,
        tertiaryFixedDim = main,
        onTertiaryFixed = onMain,
        onTertiaryFixedVariant = onMain,
    )

internal fun colorsFor(dark: Boolean) = (if (dark) Dark else Light).colors()

/** One file with every weight, for English and Hebrew. Its digits are equally wide, so a number that counts stands still. */
@OptIn(ExperimentalTextApi::class)
private val Heebo =
    FontFamily(
        listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map {
            Font(R.font.heebo, it, variationSettings = FontVariation.Settings(it, FontStyle.Normal))
        },
    )

private fun TextStyle.inHeebo(weight: FontWeight? = fontWeight) =
    copy(fontFamily = Heebo, fontWeight = weight, fontFeatureSettings = "tnum", letterSpacing = 0.sp)

private val AppType =
    Typography().run {
        Typography(
            displayLarge = displayLarge.inHeebo(FontWeight.Bold),
            displayMedium = displayMedium.inHeebo(FontWeight.Bold),
            displaySmall = displaySmall.inHeebo(FontWeight.Bold),
            headlineLarge = headlineLarge.inHeebo(FontWeight.Bold),
            headlineMedium = headlineMedium.inHeebo(FontWeight.SemiBold),
            headlineSmall = headlineSmall.inHeebo(FontWeight.SemiBold),
            titleLarge = titleLarge.inHeebo(FontWeight.SemiBold),
            titleMedium = titleMedium.inHeebo(FontWeight.SemiBold),
            titleSmall = titleSmall.inHeebo(FontWeight.SemiBold),
            bodyLarge = bodyLarge.inHeebo(),
            bodyMedium = bodyMedium.inHeebo(),
            bodySmall = bodySmall.inHeebo(),
            labelLarge = labelLarge.inHeebo(FontWeight.SemiBold),
            labelMedium = labelMedium.inHeebo(),
            labelSmall = labelSmall.inHeebo(),
        )
    }

@Composable
fun AppTheme(
    choice: Appearance,
    content: @Composable () -> Unit,
) {
    val dark =
        when (choice) {
            Appearance.SYSTEM -> isSystemInDarkTheme()
            Appearance.LIGHT -> false
            Appearance.DARK -> true
        }
    CompositionLocalProvider(LocalIsDark provides dark) {
        MaterialTheme(colorScheme = colorsFor(dark), typography = AppType) {
            ClockFor(dark)
            Surface(Modifier.fillMaxSize(), content = content)
        }
    }
}
