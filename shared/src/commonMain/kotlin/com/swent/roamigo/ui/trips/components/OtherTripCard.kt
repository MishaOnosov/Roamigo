package com.swent.roamigo.ui.trips.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.home_heatmap_country_count
import com.swent.roamigo.shared.resources.home_heatmap_empty
import com.swent.roamigo.shared.resources.home_heatmap_title
import com.swent.roamigo.shared.resources.home_heatmap_trip_count
import com.swent.roamigo.shared.resources.trips_explored_view
import com.swent.roamigo.shared.resources.trips_in_progress
import com.swent.roamigo.shared.resources.trips_shared
import com.swent.roamigo.shared.resources.trips_traveler_count
import com.swent.roamigo.ui.trips.ExploredWorldUiModel
import com.swent.roamigo.ui.trips.OtherTripUiModel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Displays a secondary trip that can be opened. */
@Composable
fun OtherTripCard(trip: OtherTripUiModel, onClick: () -> Unit) {
  val travelersText =
      pluralStringResource(Res.plurals.trips_traveler_count, trip.memberCount, trip.memberCount)
  ListCard(
      title = trip.name,
      subtitle = "${trip.dateRange}, $travelersText",
      onClick = onClick,
      status = if (trip.isInProgress) stringResource(Res.string.trips_in_progress) else null,
      tag = if (trip.memberCount > 1) stringResource(Res.string.trips_shared) else null,
  )
}

/** Opens the explored-world map, and says what the completed trips add up to. */
@Composable
fun ExploredWorldCard(explored: ExploredWorldUiModel, onClick: () -> Unit) {
  val trips = explored.completedTripCount
  val tripsText = pluralStringResource(Res.plurals.home_heatmap_trip_count, trips, trips)
  val subtitle =
      when {
        trips == 0 -> stringResource(Res.string.home_heatmap_empty)
        explored.countryCount == null -> tripsText
        else -> {
          val countries = explored.countryCount
          pluralStringResource(Res.plurals.home_heatmap_country_count, countries, countries) +
              ", $tripsText"
        }
      }
  ListCard(
      title = stringResource(Res.string.home_heatmap_title),
      subtitle = subtitle,
      onClick = onClick,
      modifier = Modifier.testTag(C.Tag.trips_explored_world),
      tag = stringResource(Res.string.trips_explored_view),
  )
}

/** An outlined row of the Trips home list, with an optional [status] line and trailing [tag]. */
@Composable
private fun ListCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    status: String? = null,
    tag: String? = null,
) {
  Surface(
      onClick = onClick,
      modifier = modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )

        if (status != null) {
          Spacer(modifier = Modifier.height(4.dp))
          StatusPill(status)
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (tag != null) {
        Spacer(modifier = Modifier.width(12.dp))
        StatusPill(tag)
      }
    }
  }
}
