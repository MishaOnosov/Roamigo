// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.options

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.R
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.connectivity.DefaultConnectivityRepository
import com.swent.roamigo.model.destination.DestinationRepository
import com.swent.roamigo.model.time.ZonedClock
import com.swent.roamigo.model.trip.TripDeletionService
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.components.DiscardChangesDialog
import com.swent.roamigo.ui.trip.creation.CreateTripViewModel
import com.swent.roamigo.ui.trip.members.TripDeletionDialog
import com.swent.roamigo.ui.trip.members.TripDeletionUiState

/** The part of the form shown. The cities and the dates each get the whole screen. */
internal enum class EditTripStep {
  FORM,
  CITIES,
  DATES,
}

/**
 * Lets the organiser change the name, cities and dates of trip [tripId], or delete it.
 *
 * @param connectivityRepository tells whether the device is online; `null` asks the system.
 * @param onSaved called once the changes are stored.
 * @param onTripDeleted called once the trip is deleted.
 */
@Composable
internal fun EditTripRoute(
    tripId: String,
    currentUserId: String,
    tripRepository: TripRepository,
    destinationRepository: DestinationRepository,
    connectivityRepository: ConnectivityRepository?,
    deletionService: TripDeletionService,
    onClose: () -> Unit,
    onSaved: () -> Unit,
    onTripDeleted: () -> Unit,
    clock: ZonedClock = ZonedClock.systemDefaultZone(),
) {
  val context = LocalContext.current
  val connectivity =
      remember(context, connectivityRepository) {
        connectivityRepository ?: DefaultConnectivityRepository(context)
      }
  val model: EditTripViewModel =
      viewModel(
          key = "edit_trip_${tripId}_$currentUserId",
          factory =
              EditTripViewModel.factory(
                  tripId,
                  currentUserId,
                  tripRepository,
                  connectivity,
                  deletionService,
                  clock,
              ),
      )
  // Trip creation already searches cities and looks up their photos, so only that part of its model
  // is used here. It is never given a city or a date, so it cannot create a trip.
  val citySearch = viewModel {
    CreateTripViewModel(
        repository = tripRepository,
        destinationRepository = destinationRepository,
        savedStateHandle = createSavedStateHandle(),
    )
  }
  val state by model.uiState.collectAsStateWithLifecycle()
  val search by citySearch.uiState.collectAsStateWithLifecycle()
  val deletion by model.deletion.state.collectAsStateWithLifecycle()
  val currentOnSaved by rememberUpdatedState(onSaved)
  val currentOnDeleted by rememberUpdatedState(onTripDeleted)
  LaunchedEffect(state) { if (state == EditTripUiState.Saved) currentOnSaved() }
  LaunchedEffect(deletion) { if (deletion == TripDeletionUiState.Deleted) currentOnDeleted() }

  var step by rememberSaveable { mutableStateOf(EditTripStep.FORM) }
  var confirmingDiscard by rememberSaveable { mutableStateOf(false) }
  val form = (state as? EditTripUiState.Editing)?.form
  val back: () -> Unit = {
    when {
      form == null -> onClose()
      form.isSaving -> Unit
      step != EditTripStep.FORM -> {
        model.cancelUnfinishedDates()
        step = EditTripStep.FORM
      }
      form.isChanged -> confirmingDiscard = true
      else -> onClose()
    }
  }
  BackHandler(onBack = back)

  if (form == null) {
    EditTripStatusScreen(state, onRetry = model::load, onClose = onClose)
  } else {
    when (step) {
      EditTripStep.FORM ->
          EditTripScreen(
              form = form,
              onNameChange = model::updateName,
              onCitiesClick = { step = EditTripStep.CITIES },
              onDatesClick = { step = EditTripStep.DATES },
              onSave = model::save,
              onLoadLatest = model::load,
              onDelete = model.deletion::request,
              onClose = back,
          )
      EditTripStep.CITIES ->
          EditCitiesScreen(
              cities = form.edited.cities.map { it.toDestination() },
              search = search,
              onQueryChange = citySearch::updateDestinationQuery,
              onToggleCity = model::toggleCity,
              onRetry = citySearch::retryDestinationSearch,
              onRequestPhoto = citySearch::requestDestinationPhoto,
              onDone = back,
          )
      EditTripStep.DATES ->
          EditDatesScreen(
              form = form,
              onPreviousMonth = model::showPreviousMonth,
              onNextMonth = model::showNextMonth,
              onSelectDate = model::selectDate,
              onDone = back,
          )
    }
  }
  if (confirmingDiscard) {
    DiscardChangesDialog(
        title = R.string.trip_edit_discard_title,
        message = R.string.trip_edit_discard_message,
        onDiscard = {
          confirmingDiscard = false
          onClose()
        },
        onKeepEditing = { confirmingDiscard = false },
        discardTestTag = C.Tag.trip_edit_discard_confirm,
    )
  }
  TripDeletionDialog(deletion, model.deletion::confirm, model.deletion::dismiss)
}
