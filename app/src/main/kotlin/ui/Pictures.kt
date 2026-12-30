package com.cleancore.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.cleancore.app.ui.theme.Corner
import com.cleancore.app.ui.theme.Size

/** A picture that comes a little later. Until then, or when there is none, the icon says what it is. */
@Composable
fun Picture(
    key: Any,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    scale: ContentScale = ContentScale.Crop,
    load: suspend () -> ImageBitmap?,
) {
    val picture by produceState<ImageBitmap?>(null, key) { value = load() }
    val empty = MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier
            .clip(RoundedCornerShape(Corner.picture))
            .background(if (scale == ContentScale.Fit && picture != null) Color.Transparent else empty),
        Alignment.Center,
    ) {
        when (val now = picture) {
            null ->
                Icon(
                    painterResource(icon),
                    null,
                    Modifier.size(Size.icon),
                    MaterialTheme.colorScheme.onSurfaceVariant,
                )
            else -> Image(now, null, Modifier.fillMaxSize(), contentScale = scale)
        }
    }
}
