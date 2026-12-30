package com.cleancore.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.cleancore.app.ui.theme.Motion

/** A size that counts up or down to [size], the first time [from] what was shown before. */
@Composable
fun counted(
    size: Long,
    from: Long = size,
): Long {
    val now = remember { Animatable(from.toFloat()) }
    LaunchedEffect(size) { now.animateTo(size.toFloat(), tween(Motion.COUNT_MS)) }
    // Big numbers are not exact while they run, so the end is the real one
    return if (now.isRunning || now.targetValue != size.toFloat()) now.value.toLong() else size
}
