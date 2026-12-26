// AI assistance was used for implementation support.
package com.swent.roamigo.ui.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import coil.compose.AsyncImage

/** [PlaceSquare] with its photo loaded from [photoUrl]. */
@Composable
internal fun PlaceSquare(
    size: Dp,
    name: String,
    detail: String?,
    photoUrl: String?,
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
  val photo: (@Composable BoxScope.() -> Unit)? = photoUrl?.let { url ->
    {
      AsyncImage(
          model = url,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.matchParentSize(),
      )
    }
  }
  PlaceSquare(size, name, detail, photo, modifier, overlay)
}
