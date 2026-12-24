// Author : Constantin Dunoyer de Segonzac
// Co-author : ChatGPT-Codex
// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trip.creation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.swent.roamigo.R
import com.swent.roamigo.model.destination.Destination
import com.swent.roamigo.model.trip.TripCreationException
import com.swent.roamigo.ui.trip.creation.components.CreateTripScaffold
import com.swent.roamigo.ui.trip.creation.components.CreateTripTitle
import com.swent.roamigo.ui.trip.creation.components.DestinationScreenTestTags
import com.swent.roamigo.ui.trip.creation.components.DestinationSearchBar
import com.swent.roamigo.ui.trip.creation.components.PlanTripField
import com.swent.roamigo.ui.trip.creation.components.SelectedDestinations
import com.swent.roamigo.ui.trip.creation.components.SelectedTripmates
import com.swent.roamigo.ui.trip.creation.components.destinationCards

/** Test tags of [PlanTripScreen]. */
internal object PlanTripTestTags {
  const val CONTENT = "plan_trip_content"
  const val DATES_FIELD = "plan_trip_dates"
  const val TRIPMATES_FIELD = "plan_trip_tripmates"
  const val PRIVACY_NOTE = "plan_trip_privacy_note"
}

private const val GRID_COLUMNS = 2
/** Position of the search field in the list, brought to the top while searching. */
private const val SEARCH_ITEM_INDEX = 1

/**
 * The new-trip form: where, when and with whom. While the user searches for a city, the results
 * replace everything below the search field, and the primary action returns to the form.
 */
@Composable
fun PlanTripScreen(
    uiState: CreateTripUiState,
    onClose: () -> Unit,
    onQueryChange: (String) -> Unit,
    onToggleDestination: (Destination) -> Unit,
    onRemoveDestination: (Destination) -> Unit,
    onRetrySearch: () -> Unit,
    onRequestPhoto: (Destination) -> Unit,
    onOpenDates: () -> Unit,
    onOpenTripmates: () -> Unit,
    onRemoveTripmate: (Tripmate) -> Unit,
    onStartPlanning: () -> Unit,
    onSignIn: () -> Unit,
) {
  val searching = uiState.isSearchingDestinations
  val focusManager = LocalFocusManager.current
  val searchFocus = remember { FocusRequester() }
  val gridState = rememberLazyGridState()
  LaunchedEffect(searching) { if (searching) gridState.scrollToItem(SEARCH_ITEM_INDEX) }

  val error = uiState.creationError
  // The date field can be scrolled out of sight, so the button says what is missing and opens it.
  val needsDates = uiState.selectedDestinations.isNotEmpty() && !uiState.hasValidDates

  CreateTripScaffold(
      label = stringResource(R.string.create_trip_label),
      onClose = onClose,
      primaryActionLabel =
          stringResource(
              when {
                searching -> R.string.destination_search_done
                needsDates -> R.string.create_trip_choose_dates
                else -> startPlanningLabel(error)
              }
          ),
      onPrimaryAction = {
        when {
          searching -> {
            focusManager.clearFocus()
            onQueryChange("")
          }
          needsDates -> onOpenDates()
          error is TripCreationException.NotAuthenticated -> onSignIn()
          else -> onStartPlanning()
        }
      },
      primaryActionEnabled = searching || needsDates || uiState.canCreateTrip,
      navigationEnabled = !uiState.isSubmitting,
      isBusy = uiState.isSubmitting,
      message = error?.let { stringResource(creationErrorText(it)) },
  ) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(GRID_COLUMNS),
        state = gridState,
        modifier = Modifier.fillMaxSize().testTag(PlanTripTestTags.CONTENT),
        contentPadding = PaddingValues(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      fullWidthItem("title") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          CreateTripTitle(
              stringResource(R.string.create_trip_title),
              stringResource(R.string.create_trip_subtitle),
          )
          if (uiState.draftRestoreFailed) {
            Text(
                text = stringResource(R.string.create_trip_draft_restore_error),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag(DestinationScreenTestTags.DRAFT_RESTORE_ERROR),
            )
          }
        }
      }
      fullWidthItem("search") {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          DestinationSearchBar(
              query = uiState.destinationQuery,
              onQueryChange = onQueryChange,
              enabled = !uiState.isSubmitting,
              focusRequester = searchFocus,
          )
          SelectedDestinations(
              destinations = uiState.selectedDestinations,
              onRemove = onRemoveDestination,
              onAddStop = { searchFocus.requestFocus() },
          )
        }
      }
      if (searching) {
        searchResults(uiState, onToggleDestination, onRetrySearch, onRequestPhoto)
      } else {
        fullWidthItem("details") {
          TripDetailsFields(uiState, onOpenDates, onOpenTripmates, onRemoveTripmate)
        }
        destinationCards(
            title = R.string.destination_popular_title,
            destinations = uiState.popularDestinations,
            uiState = uiState,
            onToggleDestination = onToggleDestination,
            onRequestPhoto = onRequestPhoto,
        )
      }
    }
  }
}

@Composable
private fun TripDetailsFields(
    uiState: CreateTripUiState,
    onOpenDates: () -> Unit,
    onOpenTripmates: () -> Unit,
    onRemoveTripmate: (Tripmate) -> Unit,
) {
  val dates = datesText(uiState)
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    PlanTripField(
        icon = Icons.Outlined.CalendarMonth,
        text = dates,
        description = stringResource(R.string.create_trip_dates_description, dates),
        clickLabel = stringResource(R.string.create_trip_change_dates),
        enabled = !uiState.isSubmitting,
        onClick = onOpenDates,
        modifier = Modifier.testTag(PlanTripTestTags.DATES_FIELD).padding(bottom = 8.dp),
        highlighted = uiState.startDate == null,
    )
    PlanTripField(
        icon = Icons.Outlined.Group,
        text = stringResource(R.string.create_trip_tripmates_field),
        clickLabel = stringResource(R.string.create_trip_tripmates_choose),
        enabled = !uiState.isSubmitting,
        onClick = onOpenTripmates,
        modifier = Modifier.testTag(PlanTripTestTags.TRIPMATES_FIELD),
    )
    SelectedTripmates(uiState.selectedTripmates, onRemoveTripmate)
    Text(
        stringResource(R.string.create_trip_privacy_note),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 4.dp).testTag(PlanTripTestTags.PRIVACY_NOTE),
    )
  }
}

@Composable
private fun datesText(uiState: CreateTripUiState): String {
  val startDate = uiState.startDate
  val endDate = uiState.endDate
  if (startDate == null || endDate == null) return stringResource(R.string.c2_title)
  if (uiState.isSelectingEndDate) {
    val start = tripDay(startDate, needsYear(startDate, startDate))
    return stringResource(R.string.create_trip_dates_incomplete, start)
  }
  val days = uiState.tripDays.toInt()
  return stringResource(
      R.string.create_trip_dates_field,
      tripDateRange(startDate, endDate),
      pluralStringResource(R.plurals.c2_trip_days, days, days),
  )
}

private fun LazyGridScope.searchResults(
    uiState: CreateTripUiState,
    onToggleDestination: (Destination) -> Unit,
    onRetry: () -> Unit,
    onRequestPhoto: (Destination) -> Unit,
) {
  when (uiState.destinationSearchStatus) {
    DestinationSearchStatus.INITIAL -> Unit
    DestinationSearchStatus.LOADING ->
        fullWidthItem("loading") {
          Box(
              Modifier.fillMaxWidth()
                  .padding(vertical = 32.dp)
                  .testTag(DestinationScreenTestTags.LOADING),
              contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        }
    DestinationSearchStatus.EMPTY ->
        fullWidthItem("empty") {
          Text(
              stringResource(R.string.destination_search_empty),
              modifier = Modifier.testTag(DestinationScreenTestTags.EMPTY),
              color = MaterialTheme.colorScheme.onBackground,
              style = MaterialTheme.typography.bodyLarge,
          )
        }
    DestinationSearchStatus.ERROR ->
        fullWidthItem("error") {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(
                    uiState.destinationSearchErrorRes ?: R.string.destination_search_error
                ),
                modifier = Modifier.testTag(DestinationScreenTestTags.ERROR),
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(
                onClick = onRetry,
                modifier = Modifier.testTag(DestinationScreenTestTags.RETRY),
            ) {
              Text(stringResource(R.string.destination_search_retry))
            }
          }
        }
    DestinationSearchStatus.RESULTS -> {
      destinationCards(
          title = R.string.destination_search_results,
          destinations = uiState.visibleDestinations,
          uiState = uiState,
          onToggleDestination = onToggleDestination,
          onRequestPhoto = onRequestPhoto,
      )
      fullWidthItem("credit") {
        Text(
            stringResource(R.string.destination_geonames_credit),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

/** Adds an item that spans every column of the grid. */
internal fun LazyGridScope.fullWidthItem(
    key: String,
    content: @Composable LazyGridItemScope.() -> Unit,
) = item(key = key, span = { GridItemSpan(maxLineSpan) }, content = content)

private fun startPlanningLabel(error: TripCreationException?): Int =
    when (error) {
      is TripCreationException.NotAuthenticated -> R.string.create_trip_sign_in
      is TripCreationException.Network,
      is TripCreationException.Unknown -> R.string.create_trip_retry
      else -> R.string.create_trip_start_planning
    }

private fun creationErrorText(error: TripCreationException): Int =
    when (error) {
      is TripCreationException.NotAuthenticated -> R.string.create_trip_auth_error
      is TripCreationException.PermissionDenied -> R.string.create_trip_permission_error
      is TripCreationException.Validation -> R.string.create_trip_validation_error
      is TripCreationException.Network -> R.string.create_trip_network_error
      is TripCreationException.Unknown -> R.string.create_trip_unknown_error
    }
