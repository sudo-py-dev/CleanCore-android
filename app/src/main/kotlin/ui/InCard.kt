package com.cleancore.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.cleancore.app.ui.theme.Corner

/** A row of a long list, so that all of them together look like one card. */
@Composable
fun InCard(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    row: @Composable () -> Unit,
) {
    val round = CornerSize(Corner.card)
    val flat = CornerSize(0)
    val top = if (index == 0) round else flat
    val bottom = if (index == count - 1) round else flat
    Surface(
        modifier.fillMaxWidth(),
        RoundedCornerShape(top, top, bottom, bottom),
        MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column {
            if (index > 0) RowLine()
            row()
        }
    }
}
