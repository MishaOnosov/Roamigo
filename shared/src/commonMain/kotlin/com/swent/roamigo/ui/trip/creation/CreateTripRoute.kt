// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.destination.DestinationRepository
import com.swent.roamigo.model.friends.FriendRepository
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.users.UserRepository
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.create_trip_discard_message
import com.swent.roamigo.shared.resources.create_trip_discard_title
import com.swent.roamigo.ui.components.DiscardChangesDialog
import com.swent.roamigo.ui.trip.TripBackHandler
import org.jetbrains.compose.resources.stringResource

/** The form, and the two choices that open as their own step and return to it. */
private enum class PlanTripStep {
  FORM,
  DATES,
  TRIPMATES,
}

/**
 * Owns the draft shared by the form, the calendar and the choice of tripmates.
 *
 * [savedStateHandle] is the existing navigation-entry handle used to retain the draft. Navigation
 * and result delivery are delegated to the caller.
 *
 * @param onTripCreated Receives the new trip's ID, the photo of its first city when known, and the
 *   friends who still have to be invited to it.
 */
@Composable
fun CreateTripRoute(
    tripRepository: TripRepository,
    destinationRepository: DestinationRepository,
    friendRepository: FriendRepository,
    userRepository: UserRepository,
    currentUserId: String,
    savedStateHandle: SavedStateHandle,
    onClose: () -> Unit,
    onSignIn: () -> Unit,
    onTripCreated: (String, DestinationPhoto?, List<Tripmate>) -> Unit,
) {
  val creationViewModel = viewModel {
    CreateTripViewModel(
        repository = tripRepository,
        destinationRepository = destinationRepository,
        savedStateHandle = savedStateHandle,
    )
  }
  val state by creationViewModel.uiState.collectAsStateWithLifecycle()
  var step by rememberSaveable { mutableStateOf(PlanTripStep.FORM) }
  var confirmingDiscard by rememberSaveable { mutableStateOf(false) }
  // Leaving with something chosen would lose the draft, so ask first.
  val close: () -> Unit = {
    if (!state.isSubmitting) {
      if (state.hasChoices) confirmingDiscard = true else onClose()
    }
  }
  val returnToForm: () -> Unit = { step = PlanTripStep.FORM }
  TripBackHandler {
    when {
      step != PlanTripStep.FORM -> returnToForm()
      state.isSearchingDestinations -> creationViewModel.updateDestinationQuery("")
      else -> close()
    }
  }
  if (confirmingDiscard) {
    DiscardChangesDialog(
        title = stringResource(Res.string.create_trip_discard_title),
        message = stringResource(Res.string.create_trip_discard_message),
        onDiscard = {
          confirmingDiscard = false
          onClose()
        },
        onKeepEditing = { confirmingDiscard = false },
        discardTestTag = C.Tag.create_trip_discard_confirm,
    )
  }
  // The message about a discarded draft is on the form.
  LaunchedEffect(state.draftRestoreFailed) { if (state.draftRestoreFailed) returnToForm() }
  LaunchedEffect(state.createdTripId) {
    state.createdTripId?.let { tripId ->
      val first = state.selectedDestinations.firstOrNull()
      val photo = first?.let { state.photosByDestinationId[it.stableId] }
      onTripCreated(tripId, photo, state.selectedTripmates)
    }
  }
  when (step) {
    PlanTripStep.FORM ->
        PlanTripScreen(
            uiState = state,
            onClose = close,
            onQueryChange = creationViewModel::updateDestinationQuery,
            onToggleDestination = creationViewModel::toggleDestination,
            onRemoveDestination = creationViewModel::removeDestination,
            onRetrySearch = creationViewModel::retryDestinationSearch,
            onRequestPhoto = creationViewModel::requestDestinationPhoto,
            onOpenDates = { step = PlanTripStep.DATES },
            onOpenTripmates = { step = PlanTripStep.TRIPMATES },
            onRemoveTripmate = creationViewModel::toggleTripmate,
            onStartPlanning = creationViewModel::createTrip,
            onSignIn = onSignIn,
        )
    PlanTripStep.DATES ->
        DatesScreen(
            uiState = state,
            onBack = returnToForm,
            onClose = close,
            onSetDates = returnToForm,
            onPreviousMonth = creationViewModel::showPreviousMonth,
            onNextMonth = creationViewModel::showNextMonth,
            onSelectDate = creationViewModel::selectDate,
            onSelectRange = creationViewModel::selectRange,
            onClear = creationViewModel::clearDates,
            onRequestPhoto = {
              state.selectedDestinations
                  .firstOrNull()
                  ?.let(creationViewModel::requestDestinationPhoto)
            },
        )
    PlanTripStep.TRIPMATES -> {
      val tripmatesViewModel =
          viewModel(key = "tripmates_$currentUserId") {
            TripmatesViewModel(friendRepository, userRepository, currentUserId)
          }
      val tripmates by tripmatesViewModel.uiState.collectAsStateWithLifecycle()
      LaunchedEffect(tripmatesViewModel) { tripmatesViewModel.load() }
      TripmatesScreen(
          uiState = tripmates,
          selected = state.selectedTripmates,
          onToggle = creationViewModel::toggleTripmate,
          onRetry = tripmatesViewModel::load,
          onDone = returnToForm,
          onClose = close,
      )
    }
  }
}
