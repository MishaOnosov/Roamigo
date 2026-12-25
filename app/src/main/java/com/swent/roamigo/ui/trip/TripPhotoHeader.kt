// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.ui.components.PHOTO_FADE_IN_MILLIS
import com.swent.roamigo.ui.components.sharedTripBounds
import com.swent.roamigo.ui.trip.creation.components.photoShade
import com.swent.roamigo.ui.trips.components.PHOTO_TEXT_SCRIM_ALPHA
import com.swent.roamigo.ui.trips.components.PhotoTextColor

/**
 * The background of the trip's header: the destination's [photo] with rounded bottom corners, on a
 * plain colour until it has loaded or when there is none. [content] is drawn over it in white.
 *
 * @param overBackdrop whether a full-screen photo is already behind, so none is drawn here.
 */
@Composable
internal fun TripPhotoHeader(
    tripId: String?,
    photo: DestinationPhoto?,
    onPhotoLoaded: (Boolean) -> Unit,
    overBackdrop: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
  if (overBackdrop) {
    // The backdrop reports the photo itself; the header only has to leave it visible.
    Box(Modifier.fillMaxWidth().sharedTripBounds(tripId)) {
      CompositionLocalProvider(LocalContentColor provides PhotoTextColor) { content() }
    }
    return
  }
  var loaded by remember(photo?.imageUrl) { mutableStateOf(false) }
  val photoAlpha by
      animateFloatAsState(
          if (loaded) 1f else 0f,
          tween(PHOTO_FADE_IN_MILLIS),
          label = "header photo",
      )
  Box(
      Modifier.fillMaxWidth()
          .sharedTripBounds(tripId)
          .clip(HeaderShape)
          .background(HeaderFallbackColor)
  ) {
    if (photo != null) {
      AsyncImage(
          model = photo.imageUrl,
          contentDescription = null,
          modifier = Modifier.matchParentSize().alpha(photoAlpha),
          contentScale = ContentScale.Crop,
          onSuccess = {
            loaded = true
            onPhotoLoaded(true)
          },
          onError = { onPhotoLoaded(false) },
      )
    }
    Box(
        Modifier.matchParentSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = PHOTO_TEXT_SCRIM_ALPHA))
    )
    CompositionLocalProvider(LocalContentColor provides PhotoTextColor) { content() }
  }
}

/** How far the header has collapsed under the scrolling content. */
internal class HeaderCollapse {
  private var offset by mutableFloatStateOf(0f)

  /** How far the header can collapse, known once it has been measured. */
  private var range = 0f

  /** From 0 when the header is fully open to 1 when it is collapsed. */
  val fraction: Float
    get() = if (range > 0f) (offset / range).coerceIn(0f, 1f) else 0f

  // The header closes before the content scrolls, and opens once the content is back at its top.
  val connection =
      object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource) =
            if (available.y < 0f) scrollBy(available.y) else Offset.Zero

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ) = if (available.y > 0f) scrollBy(available.y) else Offset.Zero
      }

  private fun scrollBy(delta: Float): Offset {
    val target = (offset - delta).coerceIn(0f, range)
    val used = offset - target
    offset = target
    return Offset(0f, used)
  }

  /** Cuts the bottom of the header off as it collapses, down to its row of actions. */
  val modifier = Modifier.layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    range = (placeable.height - CollapsedHeight.roundToPx()).coerceAtLeast(0).toFloat()
    val height = placeable.height - offset.coerceAtMost(range).toInt()
    layout(placeable.width, height) { placeable.place(0, 0) }
  }
}

private val CollapsedHeight = 56.dp
private val HeaderShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)

/** Dark in both colour schemes, so that the white text over it stays readable. */
private val HeaderFallbackColor = Color(0xFF0B5E7A)

/**
 * The destination's photo behind a whole screen, darkened towards the bottom so that white text and
 * glass cards on it stay readable.
 */
@Composable
internal fun TripPhotoBackdrop(photo: DestinationPhoto?, onPhotoLoaded: (Boolean) -> Unit) {
  Box(Modifier.fillMaxSize().background(HeaderFallbackColor)) {
    if (photo != null) {
      AsyncImage(
          model = photo.imageUrl,
          contentDescription = null,
          modifier = Modifier.matchParentSize(),
          contentScale = ContentScale.Crop,
          onSuccess = { onPhotoLoaded(true) },
          onError = { onPhotoLoaded(false) },
      )
    }
    Box(Modifier.matchParentSize().background(photoShade))
  }
}
