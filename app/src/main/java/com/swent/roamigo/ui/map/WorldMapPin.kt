// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.ui.theme.FriendAvatarBlue
import com.swent.roamigo.ui.theme.FriendAvatarGreen
import com.swent.roamigo.ui.theme.FriendAvatarRose
import com.swent.roamigo.ui.theme.Ink
import com.swent.roamigo.ui.theme.Lagoon
import com.swent.roamigo.ui.theme.Spacing

/**
 * The pin of a trip on the world map: a rounded photo with its city under it.
 *
 * @param count how many trips this pin stands for; more than one shows the number.
 * @param description what a screen reader says for the pin, which carries the trip's state.
 * @param isUpcoming whether the photo has the dashed outline of a trip still to come.
 * @param isSelected whether this is the trip whose card is open, which enlarges the pin.
 */
@Composable
internal fun WorldMapPin(
    tripId: String,
    city: String,
    description: String,
    photo: DestinationPhoto?,
    isUpcoming: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int = 1,
    clickLabel: String? = null,
) {
  val density = LocalDensity.current
  // Text on the map has a limited size: a larger one would cover other pins, and the list and the
  // descriptions repeat it.
  val textScale = density.fontScale.coerceAtMost(MAX_PIN_FONT_SCALE) / density.fontScale
  Column(
      modifier =
          modifier
              .testTag(TripMarkerTestTags.markerFor(tripId))
              .clickable(role = Role.Button, onClickLabel = clickLabel, onClick = onClick)
              .semantics {
                contentDescription = description
                selected = isSelected
              },
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
  ) {
    val shape = RoundedCornerShape(PIN_CORNER)
    Box(
        Modifier.size(if (isSelected) SELECTED_PIN_SIZE else PIN_SIZE)
            .background(Color.White, shape)
            .then(if (isUpcoming) Modifier.dashedOutline() else Modifier)
            .padding(PIN_FRAME)
    ) {
      TripImage(
          tripId = tripId,
          name = city,
          photo = photo,
          modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(PIN_CORNER - PIN_FRAME)),
      )
      if (count > 1) {
        // Inside the pin: the annotation would cut off anything drawn past its edge.
        Surface(
            modifier = Modifier.align(Alignment.TopEnd),
            shape = RoundedCornerShape(PIN_CORNER),
            color = Lagoon,
        ) {
          Text(
              count.toString(),
              modifier =
                  Modifier.clearAndSetSemantics {}
                      .padding(horizontal = 6.dp, vertical = Spacing.extraSmall),
              color = Color.White,
              fontSize = LABEL_SIZE * textScale,
              fontWeight = FontWeight.ExtraBold,
          )
        }
      }
    }
    // The map is light in both themes, so the label does not follow the theme.
    Surface(shape = RoundedCornerShape(PIN_CORNER), color = Color.White) {
      Text(
          city,
          modifier =
              Modifier.clearAndSetSemantics {}
                  .widthIn(max = LABEL_MAX_WIDTH)
                  .padding(horizontal = Spacing.small, vertical = Spacing.extraSmall),
          color = Ink,
          fontSize = LABEL_SIZE * textScale,
          fontWeight = FontWeight.ExtraBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * The photo of a trip, over a colour and the initial of [name], which stay visible while the photo
 * loads, when there is none and when it cannot be loaded.
 */
@Composable
internal fun TripImage(
    tripId: String,
    name: String,
    photo: DestinationPhoto?,
    modifier: Modifier = Modifier,
) {
  Box(
      modifier.background(FALLBACK_COLORS[Math.floorMod(tripId.hashCode(), FALLBACK_COLORS.size)]),
      contentAlignment = Alignment.Center,
  ) {
    // Decorative: what holds the image already names the trip.
    Text(
        name.trim().take(1).uppercase(),
        modifier = Modifier.clearAndSetSemantics { testTag = TripImageTestTags.fallback(tripId) },
        color = Color.White,
        fontSize = 20.sp,
        fontWeight = FontWeight.ExtraBold,
    )
    if (photo != null) {
      AsyncImage(
          model = photo.imageUrl,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.matchParentSize().testTag(TripImageTestTags.photo(tripId)),
      )
    }
  }
}

/** Test tags of a trip's picture. */
internal object TripImageTestTags {
  fun photo(tripId: String) = "trip_overview_photo_$tripId"

  fun fallback(tripId: String) = "trip_overview_photo_placeholder_$tripId"
}

private fun Modifier.dashedOutline(): Modifier = drawWithContent {
  drawContent()
  val width = PIN_FRAME.toPx()
  val radius = PIN_CORNER.toPx() - width / 2
  drawRoundRect(
      color = Lagoon,
      topLeft = Offset(width / 2, width / 2),
      size = Size(size.width - width, size.height - width),
      cornerRadius = CornerRadius(radius, radius),
      style =
          Stroke(
              width = width,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(width * 2, width * 1.5f)),
          ),
  )
}

private val FALLBACK_COLORS = listOf(Lagoon, FriendAvatarBlue, FriendAvatarRose, FriendAvatarGreen)
private val PIN_SIZE = 52.dp
private val SELECTED_PIN_SIZE = 76.dp
private val PIN_CORNER = 18.dp
private val PIN_FRAME = 3.dp
private val LABEL_MAX_WIDTH = 110.dp
private val LABEL_SIZE = 12.sp
private const val MAX_PIN_FONT_SCALE = 1.3f
