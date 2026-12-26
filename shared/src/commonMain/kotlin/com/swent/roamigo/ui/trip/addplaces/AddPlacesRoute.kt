// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.addplaces

import org.jetbrains.compose.resources.stringResource
import com.swent.roamigo.ui.trip.TripBackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.add_places_discard_message
import com.swent.roamigo.shared.resources.add_places_discard_title
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.place.PlacePhotoRepository
import com.swent.roamigo.model.place.PlaceRepository
import com.swent.roamigo.model.place.PopularPlaceRepository
import com.swent.roamigo.model.time.plusDays
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.activity.ActivityRepository
import com.swent.roamigo.ui.components.DiscardChangesDialog
import com.swent.roamigo.ui.trip.activity.ActivityFormTrip
import com.swent.roamigo.ui.trip.activity.ActivityTimeDialog
import kotlinx.datetime.LocalDate

/**
 * Connects the grid for adding several places to its repositories.
 *
 * @param trip the trip, whose days the places can go to.
 * @param day the day the user came from.
 * @param onClose called when the user leaves, after confirming if places are still ticked.
 * @param onAdded called once every ticked place is added.
 * @param onAddOne opens the single-activity form on the shown day.
 */
@Composable
fun AddPlacesRoute(
    tripId: String,
    trip: ActivityFormTrip,
    day: LocalDate,
    activityRepository: ActivityRepository,
    tripRepository: TripRepository,
    placeRepository: PlaceRepository,
    onClose: () -> Unit,
    onAdded: () -> Unit,
    onAddOne: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    popularPlaces: PopularPlaceRepository? = null,
    placePhotos: PlacePhotoRepository? = null,
    connectivityRepository: ConnectivityRepository? = null,
) {
  val factory =
      remember(tripId, trip) {
        val days =
            generateSequence(trip.startDate) { it.plusDays(1) }
                .takeWhile { it <= trip.endDate }
                .toList()
                .ifEmpty { listOf(trip.startDate) }
        AddPlacesViewModel.factory(
            tripId,
            days,
            day,
            activityRepository,
            tripRepository,
            placeRepository,
            popularPlaces,
            placePhotos,
            connectivityRepository,
        )
      }
  val model: AddPlacesViewModel = viewModel(factory = factory)
  val state by model.uiState.collectAsStateWithLifecycle()
  var editing by rememberSaveable { mutableStateOf<String?>(null) }
  var confirmingDiscard by rememberSaveable { mutableStateOf(false) }
  val currentOnAdded by rememberUpdatedState(onAdded)
  LaunchedEffect(state.done) { if (state.done) currentOnAdded() }
  val close = {
    if (!state.saving) {
      if (state.pending.isNotEmpty()) confirmingDiscard = true else onClose()
    }
  }
  TripBackHandler(onBack = close)
  AddPlacesScreen(
      state,
      onDaySelected = model::selectDay,
      onQueryChange = model::updateQuery,
      onRetrySearch = model::retrySearch,
      onToggle = model::toggle,
      onEditTime = { editing = it.tileId },
      onAdd = model::addAll,
      onAddOne = { if (!state.saving) onAddOne(state.day) },
      onBack = close,
      modifier = modifier,
  )
  state.picks
      .find { it.tileId == editing }
      ?.let { pick ->
        ActivityTimeDialog(
            time = pick.time,
            onPick = { model.updateTime(pick.tileId, it) },
            onDismiss = { editing = null },
        )
      }
  if (confirmingDiscard) {
    DiscardChangesDialog(
        title = stringResource(Res.string.add_places_discard_title),
        message = stringResource(Res.string.add_places_discard_message),
        onDiscard = {
          confirmingDiscard = false
          onClose()
        },
        onKeepEditing = { confirmingDiscard = false },
        discardTestTag = DISCARD_TAG,
    )
  }
}

/** The test tag of the button that leaves and forgets the ticks. */
const val DISCARD_TAG = "add_places_discard"
