package com.cleancore.app.result

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.cleancore.app.R
import com.cleancore.app.scan.Finding
import com.cleancore.app.ui.Picture
import com.cleancore.app.ui.PictureOf
import com.cleancore.app.ui.iconOf
import com.cleancore.app.ui.sizeText
import com.cleancore.app.ui.theme.Corner
import com.cleancore.app.ui.theme.Motion
import com.cleancore.app.ui.theme.OnPicture
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space
import com.cleancore.app.ui.together

/** A photo or video. A press chooses it, and the small button shows it big. */
@Composable
internal fun FileTile(
    one: Finding,
    isTicked: Boolean,
    onTick: (Boolean) -> Unit,
    onShow: () -> Unit,
    picture: PictureOf,
    modifier: Modifier = Modifier,
) {
    val chosen = animateFloatAsState(if (isTicked) 1f else 0f, Motion.touch(), label = "tick")
    val shape = RoundedCornerShape(Corner.picture)
    val main = MaterialTheme.colorScheme.primary
    val name = "${together(one.place.name)}, ${sizeText(one.size)}"
    val show = stringResource(R.string.show_file, together(one.place.name))
    Box(
        modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = 1 - SHRINKS * chosen.value
                scaleY = scaleX
            }.clip(shape)
            .toggleable(isTicked, role = Role.Checkbox, onValueChange = onTick)
            .semantics { contentDescription = name },
    ) {
        Picture(one.id, iconOf(one.place, one.isFolder), Modifier.fillMaxSize()) { picture(one.id, Size.tile) }
        Box(Modifier.fillMaxSize().background(SHADE))
        if (isTicked) Box(Modifier.fillMaxSize().border(Size.ring, main, shape))
        Text(
            sizeText(one.size),
            Modifier.align(Alignment.BottomStart).padding(Space.s),
            color = OnPicture.text,
            maxLines = 1,
            style = MaterialTheme.typography.labelLarge,
        )
        Tick(isTicked, main, Modifier.align(Alignment.TopEnd).padding(Space.m)) { chosen.value }
        IconButton(
            onShow,
            Modifier.align(Alignment.TopStart).size(Size.touchMin).semantics { contentDescription = show },
        ) {
            Box(Modifier.size(Size.tick).background(DIM, CircleShape), Alignment.Center) {
                Icon(painterResource(R.drawable.ic_open_in_full), null, Modifier.size(Size.iconTiny), OnPicture.text)
            }
        }
    }
}

@Composable
private fun Tick(
    isOn: Boolean,
    color: Color,
    modifier: Modifier,
    chosen: () -> Float,
) = Box(
    modifier
        .size(Size.tick)
        .background(DIM, CircleShape)
        .border(Size.edge, OnPicture.text, CircleShape),
    Alignment.Center,
) {
    if (!isOn) return@Box
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = chosen()
                scaleY = chosen()
            }.background(color, CircleShape),
        Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_check),
            null,
            Modifier.size(Size.iconSmall),
            MaterialTheme.colorScheme.onPrimary,
        )
    }
}

private const val SHRINKS = 0.07f

/** So a small white sign is seen on every photo. */
private val DIM = OnPicture.shade.copy(alpha = 0.45f)

/** So the white size is readable on a white photo. */
private val SHADE = Brush.verticalGradient(0.5f to Color.Transparent, 1f to OnPicture.shade.copy(alpha = 0.7f))
