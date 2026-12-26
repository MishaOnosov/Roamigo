package com.swent.roamigo.ui.trip.history.components

import com.swent.roamigo.ui.trip.TripIcons
import com.swent.roamigo.ui.trip.englishDateLocale
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.trip_history_unknown_destination
import com.swent.roamigo.shared.resources.trips_traveler_count
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.time.DateFormatter
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.history.TripHistoryItemUiModel
import kotlinx.datetime.LocalDate

/** Displays a clickable completed trip with its destinations, dates, and travelers. */
@Composable
fun TripHistoryCard(
    trip: TripHistoryItemUiModel,
    onClick: () -> Unit,
) {
  Surface(
      onClick = onClick,
      modifier = Modifier.fillMaxWidth().testTag(C.Tag.trip_history_card_prefix + trip.id),
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
            text = trip.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        // A trip named after its only destination would otherwise show the same word twice.
        val destinations = trip.destinations.joinToString(", ")
        if (destinations.isBlank() || !destinations.equals(trip.name, ignoreCase = true)) {
          Text(
              text =
                  destinations.ifBlank {
                    stringResource(Res.string.trip_history_unknown_destination)
                  },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
            text =
                "${formatTripHistoryDateRange(trip.startDate, trip.endDate)}, " +
                    pluralStringResource(
                        Res.plurals.trips_traveler_count,
                        trip.travelerCount,
                        trip.travelerCount,
                    ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(Modifier.width(Spacing.small))
      Icon(
          imageVector = TripIcons.AutoMirroredFilledKeyboardArrowRight,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

private val dateFormatter = DateFormatter.ofPattern("d MMM yyyy", englishDateLocale)

/** Formats the start and end dates of a completed trip for display. */
fun formatTripHistoryDateRange(
    startDate: LocalDate,
    endDate: LocalDate,
): String = "${dateFormatter.format(startDate)} – ${dateFormatter.format(endDate)}"
