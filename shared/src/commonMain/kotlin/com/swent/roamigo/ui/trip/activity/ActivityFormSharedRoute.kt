// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.activity

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.withResumed
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.place.PlaceSearchAreaState
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.activity.ActivityRepository
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.activity_form_delete_confirm
import com.swent.roamigo.shared.resources.activity_form_delete_keep
import com.swent.roamigo.shared.resources.activity_form_delete_message
import com.swent.roamigo.shared.resources.activity_form_delete_title
import com.swent.roamigo.shared.resources.activity_form_discard_message
import com.swent.roamigo.shared.resources.activity_place_area_loading
import com.swent.roamigo.ui.components.DestructiveConfirmationDialog
import com.swent.roamigo.ui.components.rememberNotImplementedAction
import com.swent.roamigo.ui.trip.TripBackHandler
import com.swent.roamigo.ui.trip.TripText
import org.jetbrains.compose.resources.stringResource

/**
 * Connects the activity form in [mode] to its repositories. The place is chosen with [placePicker],
 * which leaves the rest of the form untouched.
 *
 * In Edit mode, "Delete activity" asks for confirmation, then leaves the form through [onDelete],
 * which removes the activity with a short Undo. Without [onDelete], it gives the unfinished-action
 * feedback.
 *
 * @param tripRepository where the form reads the trip's destinations, which the place search looks
 *   around. The picker reads its area once, so it is not opened until they are known.
 * @param trip the trip shown in the header, whose dates decide the outside-trip warning.
 * @param onClose called when the user leaves, after confirming if they changed something.
 * @param onActivitySaved called once with the ID of the created or changed activity, when the
 *   screen is resumed.
 * @param onDelete called once the user confirmed deleting the edited activity, or `null` when the
 *   form cannot delete.
 * @param viewModelFactory replaces the default factory, for tests.
 */
@Composable
fun ActivityFormHost(
    activityRepository: ActivityRepository,
    tripRepository: TripRepository,
    mode: ActivityFormMode,
    trip: ActivityFormTrip,
    onClose: () -> Unit,
    onActivitySaved: (String) -> Unit,
    placePicker: FormPlacePicker,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
    viewModelFactory: ViewModelProvider.Factory? = null,
    connectivityRepository: ConnectivityRepository? = null,
) {
  val factory =
      remember(activityRepository, tripRepository, mode, trip) {
        ActivityFormViewModel.factory(activityRepository, tripRepository, mode, trip)
      }
  val form: ActivityFormViewModel = viewModel(factory = viewModelFactory ?: factory)
  val state by form.uiState.collectAsStateWithLifecycle()
  val online = connectivityRepository?.isOnline?.collectAsStateWithLifecycle(initialValue = true)
  val overlayState = rememberFormOverlayState()
  var overlay by overlayState
  val activeOverlay = overlay
  val latestOnDelete by rememberUpdatedState(onDelete)
  val notImplemented = rememberNotImplementedAction()
  val currentOnActivitySaved by rememberUpdatedState(onActivitySaved)
  val lifecycle = LocalLifecycleOwner.current.lifecycle
  // The caller ignores navigation while the screen is not resumed, so a save that ends while the
  // app is in the background is kept until the user returns rather than consumed and lost.
  LaunchedEffect(state.pendingResult, lifecycle) {
    if (state.pendingResult == null) return@LaunchedEffect
    lifecycle.withResumed {
      when (val result = form.consumeResult()) {
        is ActivityFormResult.Saved -> currentOnActivitySaved(result.activityId)
        null -> Unit
      }
    }
  }
  val confirmingDelete = activeOverlay?.kind == FormOverlay.Kind.CallerConfirmation
  if (confirmingDelete && onDelete == null) {
    SideEffect { if (overlay === activeOverlay) overlay = null }
  }
  FormRouteContent(
      canOpenPicker = { form.uiState.value.canSave },
      canClose = { !form.uiState.value.isSaving },
      // Ask only about changes that can still be saved. Saved or removed activities can exit.
      needsDiscard = { form.uiState.value.let { it.isDirty && it.canSave } },
      onClose = onClose,
      discardMessage = TripText(Res.string.activity_form_discard_message),
      overlayState = overlayState,
      picker = { closePicker ->
        val searchArea = state.placeSearchArea
        if (searchArea is PlaceSearchAreaState.Loading) {
          val description = stringResource(Res.string.activity_place_area_loading)
          Box(
              modifier.fillMaxSize().semantics { contentDescription = description },
              Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
          TripBackHandler(onBack = closePicker)
        } else if (mode is ActivityFormMode.Create && online?.value == false) {
          SavedPlacesDialog(
              places = state.savedPlaces,
              onSelect = {
                form.updatePlace(it)
                closePicker()
              },
              onDismiss = closePicker,
          )
        } else {
          val area = (searchArea as? PlaceSearchAreaState.Ready)?.area
          placePicker(
              PlacePickerRequest(
                  initialLocation = state.fields.place,
                  searchArea = area,
                  // What the user typed as the activity's name is the best guess for the place.
                  initialQuery = state.fields.name,
              ),
              {
                form.updatePlace(it)
                closePicker()
              },
              closePicker,
          )
        }
      },
  ) { openPicker, close ->
    ActivityFormScreen(
        state = state,
        onNameChange = form::updateName,
        onDateChange = form::updateDate,
        onTimeChange = form::updateTime,
        onDurationChange = form::updateDuration,
        onPlaceClick = openPicker,
        onDescriptionChange = form::updateDescription,
        onSave = form::save,
        onClose = close,
        onDelete =
            if (onDelete == null) notImplemented
            else {
              {
                if (overlay == null && form.uiState.value.canSave && latestOnDelete != null) {
                  overlay = FormOverlay(FormOverlay.Kind.CallerConfirmation)
                }
              }
            },
        modifier = modifier,
    )
    if (confirmingDelete && onDelete != null) {
      DestructiveConfirmationDialog(
          title = stringResource(Res.string.activity_form_delete_title),
          message = stringResource(Res.string.activity_form_delete_message),
          confirmLabel = stringResource(Res.string.activity_form_delete_confirm),
          dismissLabel = stringResource(Res.string.activity_form_delete_keep),
          onConfirm = {
            if (overlay === activeOverlay) {
              overlay = null
              if (form.uiState.value.canSave) latestOnDelete?.invoke()
            }
          },
          onDismiss = { if (overlay === activeOverlay) overlay = null },
          confirmTestTag = ActivityFormTestTags.DELETE_CONFIRM,
      )
    }
  }
}
