// Author : Constantin Dunoyer de Segonzac
// Co-author : ChatGPT-Codex
package com.swent.roamigo.ui.trip.creation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.swent.roamigo.R
import com.swent.roamigo.ui.trip.creation.components.CalendarCard
import com.swent.roamigo.ui.trip.creation.components.CreateTripScaffold
import com.swent.roamigo.ui.trip.creation.components.CreateTripTitle
import com.swent.roamigo.ui.trip.creation.components.DateBoxes
import com.swent.roamigo.ui.trip.creation.components.DateSummary
import java.time.LocalDate

/** Renders date selection from [uiState] and forwards user actions. */
@Composable
fun DatesScreen(
    uiState: CreateTripUiState,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onSetDates: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
) {
  CreateTripScaffold(
      label = stringResource(R.string.c2_label),
      onBack = onBack,
      onClose = onClose,
      primaryActionLabel = stringResource(R.string.c2_set_dates),
      onPrimaryAction = onSetDates,
      primaryActionEnabled = uiState.hasValidDates,
  ) {
    Column(
        modifier =
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .testTag(DatesScreenTestTags.SCREEN),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      CreateTripTitle(stringResource(R.string.c2_title))
      // Above the calendar, so both ends stay in view while the months change.
      DateBoxes(
          start = uiState.startDate,
          end = uiState.endDate.takeUnless { uiState.isSelectingEndDate },
      )
      CalendarCard(
          state = uiState,
          onPreviousMonth = onPreviousMonth,
          onNextMonth = onNextMonth,
          onSelectDate = onSelectDate,
      )
      DateSummary(state = uiState)
    }
  }
}

/** Test tags of [DatesScreen]. */
internal object DatesScreenTestTags {
  const val SCREEN = "c2_screen"
}
