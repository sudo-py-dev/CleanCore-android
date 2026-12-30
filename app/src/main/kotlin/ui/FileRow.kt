package com.cleancore.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.cleancore.app.R
import com.cleancore.app.scan.Kinds
import com.cleancore.app.scan.Place
import com.cleancore.app.scan.isApp
import com.cleancore.app.ui.theme.Size
import com.cleancore.app.ui.theme.Space

/** Gives a picture of a file whose short side is so long, or null when it has none. */
typealias PictureOf = suspend (path: String, side: Dp) -> ImageBitmap?

/** The whole row ticks. Its picture shows the file. */
@Composable
fun FileRow(
    name: String,
    place: Place,
    path: String,
    isFolder: Boolean,
    size: Long,
    about: String,
    isTicked: Boolean,
    onTick: (Boolean) -> Unit,
    onShow: (() -> Unit)?,
    picture: PictureOf,
    modifier: Modifier = Modifier,
) = Row(
    modifier
        .toggleable(isTicked, role = Role.Checkbox, onValueChange = onTick)
        .heightIn(min = Size.row)
        .padding(horizontal = Space.l, vertical = Space.s),
    Arrangement.spacedBy(Space.m),
    Alignment.CenterVertically,
) {
    val show = stringResource(R.string.show_file, together(name))
    val press =
        onShow?.let { open ->
            Modifier.clickable(role = Role.Button, onClick = open).semantics { contentDescription = show }
        } ?: Modifier
    Picture(path, iconOf(place, isFolder), Modifier.size(Size.thumb).then(press)) { picture(path, Size.thumb) }
    Column(Modifier.weight(1f)) {
        Text(
            together(name),
            overflow = TextOverflow.MiddleEllipsis,
            maxLines = 1,
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            "${sizeText(size)}  $about",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    Checkbox(isTicked, onCheckedChange = null)
}

@DrawableRes
fun iconOf(
    place: Place,
    isFolder: Boolean,
): Int =
    when {
        place.isApp -> R.drawable.ic_android
        isFolder -> R.drawable.ic_folder
        place.ending in Kinds.pictures -> R.drawable.ic_image
        place.ending in Kinds.videos -> R.drawable.ic_movie
        place.ending in Kinds.sounds -> R.drawable.ic_music
        place.ending in Kinds.packed -> R.drawable.ic_archive
        place.ending in Kinds.installers -> R.drawable.ic_android
        else -> R.drawable.ic_description
    }
