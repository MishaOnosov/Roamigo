// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swent.roamigo.R
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.components.TripActionButtonMinHeight
import com.swent.roamigo.ui.components.rememberDayFormatter
import com.swent.roamigo.ui.components.rememberTimeFormatter
import com.swent.roamigo.ui.theme.Spacing
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toJavaLocalDateTime

/**
 * What the group knows about the selected [marker]: whether it is planned or only suggested, its
 * name, place, time and description. A suggestion's time reads as proposed because the group has
 * not agreed on it yet.
 *
 * The details scroll when the card is given less height than it needs, and the close button stays
 * in place. Screen readers announce the card by its name when it opens or changes to another stop.
 *
 * @param onRouteClick opens the route to the stop from the card, or null when the Route button is
 *   next to the sharing button instead, see [TripMapActionBar].
 */
@Composable
internal fun TripStopCard(
    marker: TripMarkerUiState,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onRouteClick: (() -> Unit)? = null,
) {
  val announcement = stringResource(R.string.trip_map_stop_card, marker.title)
  Surface(
      modifier =
          modifier.testTag(C.Tag.trip_map_activity_popup).semantics { paneTitle = announcement },
      color = MaterialTheme.colorScheme.surface,
  ) {
    Row(modifier = Modifier.padding(start = Spacing.screenPadding, end = Spacing.small)) {
      Column(
          // Another stop starts from the top of its details.
          modifier =
              Modifier.weight(1f)
                  .verticalScroll(key(marker.id) { rememberScrollState() })
                  .padding(top = Spacing.medium),
          verticalArrangement = Arrangement.spacedBy(Spacing.small),
      ) {
        StopDetails(marker)
        onRouteClick?.let { RouteButton(it, Modifier.fillMaxWidth()) }
      }
      IconButton(onClick = onClose, modifier = Modifier.testTag(C.Tag.trip_map_stop_close)) {
        Icon(
            Icons.Outlined.Close,
            contentDescription = stringResource(R.string.trip_map_stop_close),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

/** Opens the route to the selected stop in another app. */
@Composable
internal fun RouteButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
  OutlinedButton(
      onClick = onClick,
      modifier =
          modifier
              .heightIn(min = TripActionButtonMinHeight)
              .testTag(C.Tag.trip_map_activity_directions),
      shape = MaterialTheme.shapes.small,
      border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
      colors =
          ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
  ) {
    Text(stringResource(R.string.trip_map_activity_directions))
  }
}

/** One element for screen readers, so the stop is read in one go. */
@Composable
private fun StopDetails(marker: TripMarkerUiState) {
  val isSuggestion = marker.kind == TripMarkerKind.SUGGESTION
  val time =
      marker.start?.let { start ->
        val span = timeSpan(start, marker.end)
        if (isSuggestion) stringResource(R.string.trip_map_suggestion_proposed_time, span) else span
      }
  Column(
      modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
      verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
  ) {
    Text(
        text =
            stringResource(
                if (isSuggestion) R.string.trip_map_kind_suggested
                else R.string.trip_map_kind_planned
            ),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        text = marker.title,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = TITLE_SIZE),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    // Activities are often named after their place, which would then be read twice.
    if (!marker.locationName.equals(marker.title, ignoreCase = true)) {
      StopDetail(marker.locationName, maxLines = 1)
    }
    time?.let { StopDetail(it, maxLines = 2) }
    marker.snippet?.takeIf { it.isNotBlank() }?.let { StopDetail(it, maxLines = 2) }
  }
}

/**
 * When the activity takes place, such as "Sat, 12 Dec, 17:30". An end on the same day adds only its
 * time ("17:30–19:00"); an end on a later day repeats the day so the span cannot be misread.
 */
@Composable
private fun timeSpan(start: LocalDateTime, end: LocalDateTime?): String {
  val dayFormatter = rememberDayFormatter()
  val timeFormatter = rememberTimeFormatter()
  val startDay = dayFormatter.format(start.toJavaLocalDateTime())
  val startClock = timeFormatter.format(start.toJavaLocalDateTime())
  return when {
    end == null -> stringResource(R.string.trip_map_activity_time, startDay, startClock)
    end.date == start.date ->
        stringResource(
            R.string.trip_map_activity_time,
            startDay,
            stringResource(
                R.string.trip_map_time_range,
                startClock,
                timeFormatter.format(end.toJavaLocalDateTime()),
            ),
        )
    else ->
        stringResource(
            R.string.trip_map_date_time_range,
            stringResource(R.string.trip_map_activity_time, startDay, startClock),
            stringResource(
                R.string.trip_map_activity_time,
                dayFormatter.format(end.toJavaLocalDateTime()),
                timeFormatter.format(end.toJavaLocalDateTime()),
            ),
        )
  }
}

@Composable
private fun StopDetail(text: String, maxLines: Int) {
  Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = maxLines,
      overflow = TextOverflow.Ellipsis,
  )
}

// Figma sets the name of the stop larger than the titles of the cards in a list (2:260).
private val TITLE_SIZE = 20.sp
