// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.options

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.destination.Destination
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.c2_select_end_date
import com.swent.roamigo.shared.resources.destination_geonames_credit
import com.swent.roamigo.shared.resources.destination_search_empty
import com.swent.roamigo.shared.resources.destination_search_retry
import com.swent.roamigo.shared.resources.trip_edit_cities
import com.swent.roamigo.shared.resources.trip_edit_cities_subtitle
import com.swent.roamigo.shared.resources.trip_edit_dates
import com.swent.roamigo.shared.resources.trip_edit_dates_started
import com.swent.roamigo.shared.resources.trip_edit_dates_subtitle
import com.swent.roamigo.shared.resources.trip_edit_done
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.TripTexts
import com.swent.roamigo.ui.trip.creation.CreateTripUiState
import com.swent.roamigo.ui.trip.creation.DestinationSearchStatus
import com.swent.roamigo.ui.trip.creation.components.CalendarCard
import com.swent.roamigo.ui.trip.creation.components.DateBoxes
import com.swent.roamigo.ui.trip.creation.components.DestinationScreenTestTags
import com.swent.roamigo.ui.trip.creation.components.DestinationSearchBar
import com.swent.roamigo.ui.trip.creation.components.SelectedDestinations
import com.swent.roamigo.ui.trip.creation.components.destinationCards
import com.swent.roamigo.ui.trip.creation.fullWidthItem
import com.swent.roamigo.ui.trip.stringResource
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

// The only file that depends on the components of trip creation, which are used as they are.

/**
 * Chooses the [cities] of the trip with the search of trip creation, whose query and results are in
 * [search].
 */
@Composable
fun EditCitiesScreen(
    cities: List<Destination>,
    search: CreateTripUiState,
    onQueryChange: (String) -> Unit,
    onToggleCity: (Destination) -> Unit,
    onRetry: () -> Unit,
    onRequestPhoto: (Destination) -> Unit,
    onDone: () -> Unit,
) {
  EditTripPage(
      title = stringResource(Res.string.trip_edit_cities),
      subtitle = stringResource(Res.string.trip_edit_cities_subtitle),
      onLeave = onDone,
      tag = C.Tag.trip_edit_cities_screen,
      actions = { DoneButton(onDone, enabled = cities.isNotEmpty()) },
  ) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.large)) {
      val searchFocus = remember { FocusRequester() }
      DestinationSearchBar(search.destinationQuery, onQueryChange, focusRequester = searchFocus)
      SelectedDestinations(
          cities,
          onRemove = onToggleCity,
          onAddStop = { searchFocus.requestFocus() },
      )
      when (search.destinationSearchStatus) {
        DestinationSearchStatus.INITIAL,
        DestinationSearchStatus.RESULTS -> {
          val hasResults = search.destinationSearchStatus == DestinationSearchStatus.RESULTS
          LazyVerticalGrid(
              columns = GridCells.Fixed(2),
              modifier = Modifier.weight(1f).fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            destinationCards(
                title =
                    if (hasResults) TripTexts.destinationSearchResults
                    else TripTexts.destinationPopularTitle,
                destinations =
                    if (hasResults) search.visibleDestinations else search.popularDestinations,
                uiState = search.copy(selectedDestinations = cities),
                onToggleDestination = onToggleCity,
                onRequestPhoto = onRequestPhoto,
            )
            if (hasResults) {
              fullWidthItem("geonames") {
                Text(
                    stringResource(Res.string.destination_geonames_credit),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
        DestinationSearchStatus.LOADING ->
            Box(
                Modifier.weight(1f).fillMaxWidth().testTag(DestinationScreenTestTags.LOADING),
                contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator()
            }
        DestinationSearchStatus.EMPTY ->
            Text(
                stringResource(Res.string.destination_search_empty),
                modifier = Modifier.testTag(DestinationScreenTestTags.EMPTY),
            )
        DestinationSearchStatus.ERROR -> {
          Text(
              stringResource(search.destinationSearchErrorRes ?: TripTexts.destinationSearchError),
              modifier = Modifier.testTag(DestinationScreenTestTags.ERROR),
          )
          Button(
              onClick = onRetry,
              modifier = Modifier.testTag(DestinationScreenTestTags.RETRY),
          ) {
            Text(stringResource(Res.string.destination_search_retry))
          }
        }
      }
    }
  }
}

/** Chooses the first and the last day of the trip in the calendar of trip creation. */
@Composable
fun EditDatesScreen(
    form: EditTripForm,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onDone: () -> Unit,
) {
  EditTripPage(
      title = stringResource(Res.string.trip_edit_dates),
      subtitle =
          stringResource(
              when {
                form.startLocked -> Res.string.trip_edit_dates_started
                form.pickingEnd -> Res.string.c2_select_end_date
                else -> Res.string.trip_edit_dates_subtitle
              }
          ),
      onLeave = onDone,
      tag = C.Tag.trip_edit_dates_screen,
      actions = { DoneButton(onDone, enabled = !form.pickingEnd) },
  ) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
    ) {
      DateBoxes(
          start = form.edited.startDate,
          end = form.edited.endDate.takeUnless { form.pickingEnd },
      )
      CalendarCard(
          state =
              CreateTripUiState(
                  visibleMonth = form.visibleMonth,
                  startDate = form.edited.startDate,
                  endDate = form.edited.endDate,
              ),
          onPreviousMonth = onPreviousMonth,
          onNextMonth = onNextMonth,
          onSelectDate = onSelectDate,
      )
      if (!form.pickingEnd) {
        Text(form.edited.dateSummary(), style = MaterialTheme.typography.titleSmall)
      }
    }
  }
}

@Composable
private fun DoneButton(onDone: () -> Unit, enabled: Boolean) =
    PrimaryButton(
        stringResource(Res.string.trip_edit_done),
        onDone,
        enabled,
        C.Tag.trip_edit_done,
    )
