// AI assistance was used for implementation support.
package com.swent.roamigo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

/**
 * A place as a photo square [size] wide, with its [name] and [detail] at the bottom. It grows
 * taller rather than cutting its text when the text is large. [overlay] draws over the square, such
 * as a tick.
 */
@Composable
internal fun PlaceSquare(
    size: Dp,
    name: String,
    detail: String?,
    photoUrl: String?,
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
  Box(
      Modifier.width(size)
          .heightIn(min = size)
          .clip(RoundedCornerShape(22.dp))
          // Dark enough for the white text while the photo loads, or when there is none.
          .background(NO_PHOTO)
          .then(modifier)
  ) {
    photoUrl?.let {
      AsyncImage(
          model = it,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.matchParentSize(),
      )
    }
    Column(
        Modifier.align(Alignment.BottomStart)
            .fillMaxWidth()
            .padding(top = 44.dp)
            .background(Brush.verticalGradient(listOf(Color.Transparent, SHADE, SHADE)))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
      Text(
          name,
          style = MaterialTheme.typography.labelLarge,
          color = Color.White,
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
      )
      detail?.let {
        Text(
            it,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
      }
    }
    overlay()
  }
}

private val NO_PHOTO = Color(0xFF3B5566)
private val SHADE = Color(0xE006171F)
