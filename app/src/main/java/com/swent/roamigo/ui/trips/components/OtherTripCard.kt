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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swent.roamigo.R
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.trips.ExploredWorldUiModel
import com.swent.roamigo.ui.trips.OtherTripUiModel

/** Displays a secondary trip that can be opened. */
@Composable
internal fun OtherTripCard(trip: OtherTripUiModel, onClick: () -> Unit) {
  val travelersText =
      pluralStringResource(R.plurals.trips_traveler_count, trip.memberCount, trip.memberCount)
  ListCard(
      title = trip.name,
      subtitle = "${trip.dateRange} · $travelersText",
      onClick = onClick,
      status = if (trip.isInProgress) stringResource(R.string.trips_in_progress) else null,
      tag = if (trip.memberCount > 1) stringResource(R.string.trips_shared) else null,
  )
}

/** Opens the explored-world map, and says what the completed trips add up to. */
@Composable
internal fun ExploredWorldCard(explored: ExploredWorldUiModel, onClick: () -> Unit) {
  val trips = explored.completedTripCount
  val tripsText = pluralStringResource(R.plurals.heatmap_trip_count, trips, trips)
  val subtitle =
      when {
        trips == 0 -> stringResource(R.string.heatmap_empty)
        explored.countryCount == null -> tripsText
        else -> {
          val countries = explored.countryCount
          pluralStringResource(R.plurals.heatmap_country_count, countries, countries) +
              " · $tripsText"
        }
      }
  ListCard(
      title = stringResource(R.string.heatmap_title),
      subtitle = subtitle,
      onClick = onClick,
      modifier = Modifier.testTag(C.Tag.trips_explored_world),
      tag = stringResource(R.string.trips_explored_view),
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
