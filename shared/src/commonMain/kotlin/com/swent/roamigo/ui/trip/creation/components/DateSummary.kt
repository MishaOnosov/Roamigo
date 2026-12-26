// Author : Constantin Dunoyer de Segonzac
// Co-author : ChatGPT-Codex
package com.swent.roamigo.ui.trip.creation.components

import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.c2_duration_summary
import com.swent.roamigo.shared.resources.c2_select_end_date
import com.swent.roamigo.shared.resources.c2_select_start_date
import com.swent.roamigo.shared.resources.c2_trip_days
import com.swent.roamigo.shared.resources.c2_trip_nights
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import com.swent.roamigo.ui.trip.creation.CreateTripUiState

/** Test tags of [DateSummary]. */
object DateSummaryTestTags {
  const val DURATION_SUMMARY = "c2_duration_summary"
}

/** The length of the chosen range, or what is still to be picked. [DateBoxes] shows the days. */
@Composable
fun DateSummary(state: CreateTripUiState, modifier: Modifier = Modifier) {
  val text =
      when {
        state.startDate == null -> stringResource(Res.string.c2_select_start_date)
        state.isSelectingEndDate -> stringResource(Res.string.c2_select_end_date)
        else ->
            stringResource(
                Res.string.c2_duration_summary,
                pluralStringResource(
                    Res.plurals.c2_trip_days,
                    state.tripDays.toInt(),
                    state.tripDays.toInt(),
                ),
                pluralStringResource(
                    Res.plurals.c2_trip_nights,
                    state.tripNights.toInt(),
                    state.tripNights.toInt(),
                ),
            )
      }
  Box(modifier.fillMaxWidth()) {
    Text(
        text = text,
        modifier = Modifier.semantics { testTag = DateSummaryTestTags.DURATION_SUMMARY },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
