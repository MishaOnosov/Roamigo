package com.swent.roamigo.ui.trips.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Displays a compact status label for trip cards. */
@Composable
internal fun StatusPill(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
  Surface(
      shape = MaterialTheme.shapes.small,
      color = containerColor,
  ) {
    Text(
        text = text,
        modifier =
            Modifier.padding(
                horizontal = 8.dp,
                vertical = 3.dp,
            ),
        style = MaterialTheme.typography.labelSmall,
        color = contentColor,
    )
  }
}

/** Displays a section heading on the Trips Home screen. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
  Text(
      text = text,
      modifier = modifier.semantics { heading() },
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onBackground,
  )
}

/**
 * Displays a trip image or a theme-based placeholder when no image is available.
 *
 * @param image draws the optional image with the given modifier.
 * @param modifier the modifier applied to the image or placeholder.
 */
@Composable
internal fun TripImage(
    image: (@Composable (Modifier) -> Unit)?,
    modifier: Modifier = Modifier,
) {
  if (image != null) {
    image(modifier)
  } else {
    Box(
        modifier =
            modifier.background(
                Brush.linearGradient(
                    colors =
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primaryContainer,
                        )
                )
            )
    )
  }
}
