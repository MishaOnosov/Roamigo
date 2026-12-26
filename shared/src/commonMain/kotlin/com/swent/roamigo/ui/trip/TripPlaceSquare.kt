// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.swent.roamigo.ui.components.PlaceSquare
import com.swent.roamigo.ui.image.RemoteImage

/** [PlaceSquare] with its photo loaded from [photoUrl]. */
@Composable
fun TripPlaceSquare(
    size: Dp,
    name: String,
    detail: String?,
    photoUrl: String?,
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
  val photo: (@Composable BoxScope.() -> Unit)? = photoUrl?.let { url ->
    { RemoteImage(url = url, contentDescription = null, modifier = Modifier.matchParentSize()) }
  }
  PlaceSquare(size, name, detail, photo, modifier, overlay)
}
