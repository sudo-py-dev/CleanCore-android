package com.cleancore.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.cleancore.app.planet.Junk
import com.cleancore.app.planet.Planet
import com.cleancore.app.ui.theme.Size
import org.junit.Test

/** The main motion: junk burns up. */
class BurnPicturesTest(
    look: Look,
) : Pictures(look) {
    private var junk by mutableStateOf(Junk.found(5)) // why: it changes while the picture is drawn

    @Test fun burn() {
        draw("5-burn") {
            Planet(Samples.used.parts, junk, "", Modifier.fillMaxWidth().height(Size.planetSmall * 2))
        }
        junk = junk.copy(isBurned = true)
        moments("5-burn")
    }
}
