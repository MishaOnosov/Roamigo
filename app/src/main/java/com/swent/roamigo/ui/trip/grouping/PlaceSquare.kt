// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.grouping

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.swent.roamigo.R
import com.swent.roamigo.ui.theme.InkMuted
import com.swent.roamigo.ui.theme.Lagoon
import com.swent.roamigo.ui.theme.Spacing

/**
 * A square with the photo, name and detail of [item].
 *
 * With [ticked] set, the square is a checkbox with a pill that shows its state, and [onClick]
 * toggles it; with `null` it is a button. With [onPhotoCredit], a square that has a photo also
 * offers its author and license.
 */
@Composable
internal fun PlaceSquare(
    item: PlaceSquareItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ticked: Boolean? = null,
    onPhotoCredit: (() -> Unit)? = null,
) {
  val action =
      if (ticked == null) Modifier.clickable(role = Role.Button, onClick = onClick)
      else Modifier.toggleable(value = ticked, role = Role.Checkbox) { onClick() }
  // The photo button is a sibling of the square, so that it stays a separate action.
  Box(modifier) {
    Box(
        Modifier.fillMaxWidth()
            .aspectRatio(1f)
            .clip(SQUARE_SHAPE)
            // Dark, so that the white text stays readable while there is no photo.
            .background(InkMuted)
            .then(action)
    ) {
      item.photo?.let {
        AsyncImage(
            model = it.imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
      }
      Column(
          Modifier.align(Alignment.BottomStart)
              .fillMaxWidth()
              // Drawn behind the text rather than at a fixed height, so large text stays covered.
              .background(
                  Brush.verticalGradient(0f to Color.Transparent, 0.4f to SCRIM, 1f to SCRIM)
              )
              .padding(start = Spacing.medium, end = Spacing.medium, top = Spacing.extraLarge)
              .padding(bottom = Spacing.medium)
      ) {
        Text(
            item.name,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        item.detail?.let {
          Text(
              it,
              color = Color.White,
              style = MaterialTheme.typography.labelSmall,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
          )
        }
      }
      if (ticked != null) TickPill(ticked, Modifier.align(Alignment.TopEnd))
    }
    if (onPhotoCredit != null && item.photo != null) {
      IconButton(onClick = onPhotoCredit, modifier = Modifier.align(Alignment.TopStart)) {
        Icon(
            Icons.Outlined.Info,
            contentDescription = stringResource(R.string.itinerary_photo_credit, item.name),
            modifier = Modifier.background(SCRIM, CircleShape),
            tint = Color.White,
        )
      }
    }
  }
}

/**
 * Shows the tick state; the square around it is what reads it out and takes the tap. The pill is
 * white in both themes, so its content keeps the light theme's brand color.
 */
@Composable
private fun TickPill(ticked: Boolean, modifier: Modifier) {
  Box(
      modifier
          .padding(10.dp)
          .background(Color.White, CircleShape)
          .heightIn(min = 30.dp)
          .padding(horizontal = Spacing.large, vertical = Spacing.extraSmall)
          .clearAndSetSemantics {},
      contentAlignment = Alignment.Center,
  ) {
    if (ticked) {
      Icon(Icons.Filled.Check, contentDescription = null, tint = Lagoon)
    } else {
      Text(
          stringResource(R.string.place_square_add),
          color = Lagoon,
          style = MaterialTheme.typography.labelLarge,
      )
    }
  }
}

private val SQUARE_SHAPE = RoundedCornerShape(22.dp)
private val SCRIM = Color(0xD906171F)
