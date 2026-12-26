// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.ui.image.RemoteImage
import com.swent.roamigo.ui.theme.FriendAvatarBlue
import com.swent.roamigo.ui.theme.FriendAvatarGreen
import com.swent.roamigo.ui.theme.FriendAvatarRose
import com.swent.roamigo.ui.theme.Lagoon

/** Test tags of a trip's picture. */
object TripImageTestTags {
  fun photo(tripId: String) = "trip_overview_photo_$tripId"

  fun fallback(tripId: String) = "trip_overview_photo_placeholder_$tripId"
}

/**
 * The photo of a trip, over a colour and the initial of [name], which stay visible while the photo
 * loads, when there is none and when it cannot be loaded.
 */
@Composable
fun TripImage(
    tripId: String,
    name: String,
    photo: DestinationPhoto?,
    modifier: Modifier = Modifier,
) {
  Box(
      modifier.background(FALLBACK_COLORS[tripId.hashCode().mod(FALLBACK_COLORS.size)]),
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
      RemoteImage(
          url = photo.imageUrl,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.matchParentSize().testTag(TripImageTestTags.photo(tripId)),
      )
    }
  }
}

private val FALLBACK_COLORS = listOf(Lagoon, FriendAvatarBlue, FriendAvatarRose, FriendAvatarGreen)
