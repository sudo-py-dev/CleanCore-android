package com.cleancore.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.cleancore.app.ui.theme.Motion

/** Work comes in steps. What is shown runs from one to the next without a stop, starting at the first one. */
@Composable
fun gliding(step: Float) = animateFloatAsState(step, Motion.glide(), label = "glide")

/** How far the work is, [part] from 0 to 1. */
@Composable
fun SmoothBar(part: Float) {
    val shown = gliding(part)
    LinearProgressIndicator({ shown.value }, Modifier.fillMaxWidth())
}
