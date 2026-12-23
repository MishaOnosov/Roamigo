// Author : Constantin Dunoyer de Segonzac
// Co-author : ChatGPT-Codex
package com.swent.roamigo.ui.trip.creation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import com.swent.roamigo.R
import com.swent.roamigo.ui.trip.creation.CreateTripUiState

/** Test tags of [DateSummary]. */
internal object DateSummaryTestTags {
  const val DURATION_SUMMARY = "c2_duration_summary"
}

/** The length of the chosen range, or what is still to be picked. [DateBoxes] shows the days. */
@Composable
internal fun DateSummary(state: CreateTripUiState, modifier: Modifier = Modifier) {
  val text =
      when {
        state.startDate == null -> stringResource(R.string.c2_select_start_date)
        state.isSelectingEndDate -> stringResource(R.string.c2_select_end_date)
        else ->
            stringResource(
                R.string.c2_duration_summary,
                pluralStringResource(
                    R.plurals.c2_trip_days,
                    state.tripDays.toInt(),
                    state.tripDays.toInt(),
                ),
                pluralStringResource(
                    R.plurals.c2_trip_nights,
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
