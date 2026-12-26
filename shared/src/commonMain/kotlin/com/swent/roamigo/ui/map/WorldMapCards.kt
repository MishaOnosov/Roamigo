// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.time.DateFormatter
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.destination_photo_info_description
import com.swent.roamigo.shared.resources.ic_map_info
import com.swent.roamigo.shared.resources.ic_social_close
import com.swent.roamigo.shared.resources.trip_schedule_starts_in
import com.swent.roamigo.shared.resources.trips_nav_trips
import com.swent.roamigo.shared.resources.world_map_close_trip
import com.swent.roamigo.shared.resources.world_map_date_range
import com.swent.roamigo.shared.resources.world_map_days
import com.swent.roamigo.shared.resources.world_map_open_trip
import com.swent.roamigo.shared.resources.world_map_pair
import com.swent.roamigo.shared.resources.world_map_show_all
import com.swent.roamigo.shared.resources.world_map_status_in_progress
import com.swent.roamigo.shared.resources.world_map_status_past
import com.swent.roamigo.shared.resources.world_map_status_upcoming
import com.swent.roamigo.ui.components.PhotoCreditsDialog
import com.swent.roamigo.ui.components.markNotImplemented
import com.swent.roamigo.ui.social.currentScreenLocale
import com.swent.roamigo.ui.theme.Spacing
import kotlin.time.Duration.Companion.days
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * One card per trip. Choosing a card shows that trip on the map.
 *
 * @param title the heading of the list; "Trips" by default.
 * @param onShowAll when the list holds only some trips, leads back to all of them.
 */
@Composable
fun TripCards(
    markers: List<TripMarkerUiState>,
    photos: Map<String, DestinationPhoto>,
    today: LocalDate,
    onTripClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(Res.string.trips_nav_trips),
    onShowAll: (() -> Unit)? = null,
) {
  var creditsFor by rememberSaveable { mutableStateOf<String?>(null) }
  LazyColumn(
      modifier = modifier.fillMaxWidth().testTag(WorldMapTestTags.TRIP_LIST),
      contentPadding = PaddingValues(start = Spacing.large, end = Spacing.large, bottom = 16.dp),
      verticalArrangement = Arrangement.spacedBy(Spacing.small),
  ) {
    item {
      Text(
          title,
          modifier = Modifier.fillMaxWidth().semantics { heading() },
          style = MaterialTheme.typography.headlineSmall,
      )
      if (onShowAll != null) {
        TextButton(onClick = onShowAll, modifier = Modifier.testTag(WorldMapTestTags.ALL_TRIPS)) {
          Text(stringResource(Res.string.world_map_show_all))
        }
      }
    }
    items(markers, key = { it.tripId }) { marker ->
      val photo = photos[marker.tripId]
      Surface(
          onClick = { onTripClick(marker.tripId) },
          modifier =
              Modifier.fillMaxWidth().testTag(C.Tag.trip_overview_row_prefix + marker.tripId),
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
            modifier = Modifier.padding(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
          TripImage(
              tripId = marker.tripId,
              name = marker.locationName,
              photo = photo,
              modifier = Modifier.size(THUMBNAIL_SIZE).clip(MaterialTheme.shapes.small),
          )
          // Lines wrap rather than being cut, so large text stays readable.
          Column(modifier = Modifier.weight(1f)) {
            Text(marker.title, style = MaterialTheme.typography.titleMedium)
            if (marker.locationName != marker.title) {
              Text(marker.locationName, style = MaterialTheme.typography.bodySmall)
            }
            tripDates(marker, today)?.let {
              Text(
                  it,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            tripStatusText(marker, today)?.let {
              Text(
                  it,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
              )
            }
          }
          if (photo != null) {
            CreditButton(marker, onClick = { creditsFor = marker.tripId })
          }
        }
      }
    }
  }
  creditsFor?.let { id -> photos[id]?.let { PhotoCredit(it) { creditsFor = null } } }
}

/** The large card of the chosen trip: its cover, dates and the way into the trip. */
@Composable
fun SelectedTripCard(
    marker: TripMarkerUiState,
    photo: DestinationPhoto?,
    today: LocalDate,
    onOpenTrip: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
  var showCredits by rememberSaveable(marker.tripId) { mutableStateOf(false) }
  Surface(
      modifier = modifier.fillMaxWidth().testTag(WorldMapTestTags.SELECTED_CARD),
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = Spacing.small,
  ) {
    Column {
      // Everything but the button scrolls, so "Open trip" stays in reach on a short screen.
      Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
        Box {
          TripImage(
              tripId = marker.tripId,
              name = marker.locationName,
              photo = photo,
              modifier = Modifier.fillMaxWidth().height(COVER_HEIGHT),
          )
          Surface(
              modifier = Modifier.align(Alignment.TopEnd).padding(Spacing.small),
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surface,
          ) {
            IconButton(onClick = onClose, modifier = Modifier.testTag(WorldMapTestTags.CLOSE)) {
              Icon(
                  vectorResource(Res.drawable.ic_social_close),
                  stringResource(Res.string.world_map_close_trip),
              )
            }
          }
        }
        Row(
            modifier =
                Modifier.padding(horizontal = Spacing.screenPadding, vertical = Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(Modifier.weight(1f)) {
            Text(
                marker.title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
            )
            val lines =
                listOfNotNull(
                    marker.locationName.takeIf { it != marker.title },
                    tripDatesAndLength(marker, today),
                    tripStatusText(marker, today),
                )
            lines.forEach {
              Text(
                  it,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          if (photo != null) CreditButton(marker, onClick = { showCredits = true })
        }
      }
      Button(
          onClick = { onOpenTrip(marker.tripId) },
          modifier =
              Modifier.fillMaxWidth()
                  .padding(horizontal = Spacing.screenPadding)
                  .padding(bottom = Spacing.medium)
                  .heightIn(min = 44.dp)
                  .testTag(WorldMapTestTags.OPEN_TRIP)
                  .markNotImplemented(onOpenTrip),
      ) {
        Text(stringResource(Res.string.world_map_open_trip))
      }
    }
  }
  if (showCredits && photo != null) PhotoCredit(photo) { showCredits = false }
}

@Composable
private fun CreditButton(marker: TripMarkerUiState, onClick: () -> Unit) {
  IconButton(
      onClick = onClick,
      modifier = Modifier.testTag(TripRowTestTags.credit(marker.tripId)),
  ) {
    Icon(
        vectorResource(Res.drawable.ic_map_info),
        stringResource(Res.string.destination_photo_info_description, marker.locationName),
        Modifier.size(CREDIT_ICON_SIZE),
    )
  }
}

@Composable
private fun PhotoCredit(photo: DestinationPhoto, onDismiss: () -> Unit) {
  PhotoCreditsDialog(
      title = photo.title,
      creator = photo.creator,
      credit = photo.credit,
      license = photo.license,
      sourceUrl = photo.sourceUrl,
      licenseUrl = photo.licenseUrl,
      onDismiss = onDismiss,
  )
}

/** "28 Dec – 3 Jan", with the year for dates of another year, or null without both dates. */
@Composable
fun tripDates(marker: TripMarkerUiState, today: LocalDate): String? {
  val start = marker.startDate ?: return null
  val end = marker.endDate ?: return null
  val locale = currentScreenLocale()
  val pattern = if (start.year == today.year && end.year == today.year) "d MMM" else "d MMM yyyy"
  val formatter = DateFormatter.ofPattern(pattern, locale)
  return if (start == end) formatter.format(start)
  else
      stringResource(
          Res.string.world_map_date_range,
          formatter.format(start),
          formatter.format(end),
      )
}

@Composable
private fun tripDatesAndLength(marker: TripMarkerUiState, today: LocalDate): String? {
  val dates = tripDates(marker, today) ?: return null
  val days = checkNotNull(marker.startDate).daysUntil(checkNotNull(marker.endDate)) + 1
  if (days < 1) return dates
  return stringResource(
      Res.string.world_map_pair,
      dates,
      pluralStringResource(Res.plurals.world_map_days, days, days),
  )
}

/** Where the trip stands, in words: the same on cards and in the pins' descriptions. */
@Composable
fun tripStatusText(marker: TripMarkerUiState, today: LocalDate): String? {
  val stage = tripStageOf(marker.startDate, marker.endDate, today) ?: return null
  return when (stage) {
    TripStage.PAST -> stringResource(Res.string.world_map_status_past)
    TripStage.IN_PROGRESS -> stringResource(Res.string.world_map_status_in_progress)
    TripStage.UPCOMING -> {
      val upcoming = stringResource(Res.string.world_map_status_upcoming)
      val soon =
          tripScheduleOf(marker.startDate!!, marker.endDate!!, today) as? TripSchedule.StartsIn
      if (soon == null) upcoming
      else
          stringResource(
              Res.string.world_map_pair,
              upcoming,
              pluralStringResource(Res.plurals.trip_schedule_starts_in, soon.days, soon.days),
          )
    }
  }
}

/** Test tags of the credit button of a trip. */
object TripRowTestTags {
  fun credit(tripId: String) = "trip_overview_photo_credit_$tripId"
}

private val THUMBNAIL_SIZE = 72.dp
private val COVER_HEIGHT = 132.dp
private val CREDIT_ICON_SIZE = 18.dp
