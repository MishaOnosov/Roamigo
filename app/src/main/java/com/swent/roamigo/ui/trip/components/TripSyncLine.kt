// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.components

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.swent.roamigo.R
import com.swent.roamigo.model.sync.TripSyncState
import com.swent.roamigo.model.time.toLocalDate
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.theme.Success
import java.util.Date
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

// Material has no success role and the theme's Success token is too dark for text on dark surfaces.
private val SuccessOnDark = Color(0xFF7CC4A0)

/**
 * How far the trip's offline work has been sent, and when its plan was last confirmed, as one line
 * such as "Synced 2:50 PM, available offline". It only wraps when the line does not fit.
 *
 * The state and the time stay separate nodes: screen readers announce a new state, but not each new
 * time.
 *
 * @param singleLine cuts the end of the time instead of wrapping, where height is scarce.
 */
@Composable
internal fun TripSyncLine(
    syncState: TripSyncState?,
    lastConfirmedAt: Instant?,
    today: LocalDate,
    zone: TimeZone,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
) {
  val time = lastConfirmedAt?.let { confirmedTime(it, today, zone) }
  if (syncState == null && time == null) return
  val color = syncColor(syncState)
  val spacing = Arrangement.spacedBy(4.dp)
  if (singleLine) {
    Row(modifier, horizontalArrangement = spacing) {
      if (syncState != null) SyncStatus(syncState, color)
      if (time != null) SyncTime(syncState, time, color, maxLines = 1)
    }
  } else {
    FlowRow(modifier, horizontalArrangement = spacing) {
      if (syncState != null) SyncStatus(syncState, color)
      if (time != null) SyncTime(syncState, time, color)
    }
  }
}

/** When the plan was last confirmed, worded to follow the sync state on the same line. */
@Composable
private fun SyncTime(
    syncState: TripSyncState?,
    time: String,
    color: Color,
    maxLines: Int = Int.MAX_VALUE,
) {
  val synced = syncState == TripSyncState.Synced
  val description =
      stringResource(
          if (synced) R.string.trip_sync_last_offline_accessibility
          else R.string.trip_sync_last_accessibility,
          time,
      )
  Text(
      text =
          stringResource(
              when {
                synced -> R.string.trip_sync_last_available_offline
                syncState != null -> R.string.trip_sync_last_after_status
                else -> R.string.trip_sync_last
              },
              time,
          ),
      modifier =
          Modifier.semantics { contentDescription = description }.testTag(C.Tag.trip_sync_last),
      style = MaterialTheme.typography.labelMedium,
      color = color,
      maxLines = maxLines,
      overflow = TextOverflow.Ellipsis,
  )
}

/** The trip's sync state, announced by screen readers whenever it changes. */
@Composable
private fun SyncStatus(state: TripSyncState, color: Color) {
  val (label, description) = syncTexts(state)
  Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(Modifier.size(8.dp).background(color, CircleShape))
    Text(
        text = label,
        modifier =
            Modifier.semantics {
                  liveRegion = LiveRegionMode.Polite
                  contentDescription = description
                }
                .testTag(C.Tag.trip_sync_status),
        style = MaterialTheme.typography.labelMedium,
        color = color,
    )
  }
}

/** What [state] shows, and what screen readers say for it. */
@Composable
private fun syncTexts(state: TripSyncState): Pair<String, String> =
    when (state) {
      is TripSyncState.Offline ->
          if (state.waitingCount == 0) {
            stringResource(R.string.trip_sync_offline).let { it to it }
          } else {
            countedTexts(
                R.plurals.trip_sync_offline_waiting,
                R.plurals.trip_sync_offline_waiting_accessibility,
                state.waitingCount,
            )
          }
      is TripSyncState.NotSent ->
          countedTexts(
              R.plurals.trip_sync_not_sent,
              R.plurals.trip_sync_not_sent_accessibility,
              state.waitingCount,
          )
      TripSyncState.Syncing -> stringResource(R.string.trip_sync_syncing).let { it to it }
      TripSyncState.Synced -> stringResource(R.string.trip_sync_synced).let { it to it }
    }

@Composable
private fun countedTexts(label: Int, description: Int, count: Int): Pair<String, String> =
    pluralStringResource(label, count, count) to pluralStringResource(description, count, count)

@Composable
private fun syncColor(state: TripSyncState?): Color {
  val colors = MaterialTheme.colorScheme
  return when (state) {
    TripSyncState.Synced -> if (colors.background.luminance() > 0.5f) Success else SuccessOnDark
    is TripSyncState.Offline -> colors.onSecondaryContainer
    is TripSyncState.NotSent -> colors.error
    TripSyncState.Syncing,
    null -> colors.onSurfaceVariant
  }
}

/** The time of [confirmed], with its date when it was not [today]. */
@Composable
private fun confirmedTime(confirmed: Instant, today: LocalDate, zone: TimeZone): String {
  val context = LocalContext.current
  val date = Date(confirmed.toEpochMilliseconds())
  val time = DateFormat.getTimeFormat(context).format(date)
  if (confirmed.toLocalDate(zone) == today) return time
  return stringResource(
      R.string.trip_sync_date_and_time,
      DateFormat.getMediumDateFormat(context).format(date),
      time,
  )
}
