// AI assistance was used for implementation support.
// Copies of small helpers that still live in ui/trip in the Android app. Once that package is
// shared, these can be replaced by the originals.
package com.swent.roamigo.ui.trips

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.time.DateFormatter
import com.swent.roamigo.model.time.DateLocale
import kotlinx.datetime.LocalDate

/** Darkens a photo towards the bottom so that white text on it stays readable. */
internal val tripsPhotoShade =
    Brush.verticalGradient(listOf(Color(0x9906171F), Color(0x9906171F), Color(0xE606171F)))

/** The large pill button that moves the trip forward. */
@Composable
internal fun TripsPhotoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.primary,
    content: Color = MaterialTheme.colorScheme.onPrimary,
) {
  Button(
      onClick = onClick,
      shape = CircleShape,
      colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
      modifier = modifier.fillMaxWidth().heightIn(min = 60.dp),
  ) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
  }
}

/** The compact range of a trip's days, such as "12 – 19 Oct". */
internal fun formatHomeTripDateRange(start: LocalDate, end: LocalDate, locale: DateLocale): String {
  val pattern = if (start.year == end.year) "d MMM" else "d MMM yyyy"
  val formatter = DateFormatter.ofPattern(pattern, locale)
  val startText =
      if (start.year == end.year && start.month == end.month) start.day.toString()
      else formatter.format(start)
  return "$startText – ${formatter.format(end)}"
}
