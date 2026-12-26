// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.members

import androidx.compose.runtime.Composable
import com.swent.roamigo.model.trip.TripDeletionException
import com.swent.roamigo.model.trip.TripDeletionService
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.trip_delete_cancel
import com.swent.roamigo.shared.resources.trip_delete_confirm
import com.swent.roamigo.shared.resources.trip_delete_failed
import com.swent.roamigo.shared.resources.trip_delete_in_progress
import com.swent.roamigo.shared.resources.trip_delete_message
import com.swent.roamigo.shared.resources.trip_delete_not_allowed
import com.swent.roamigo.shared.resources.trip_delete_title
import com.swent.roamigo.ui.components.DestructiveConfirmationDialog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Where the owner's deletion of the trip stands. */
sealed interface TripDeletionUiState {
  /** Nothing is asked or running. */
  data object Idle : TripDeletionUiState

  /** The owner is asked to confirm. */
  data object Confirming : TripDeletionUiState

  /** The deletion was sent and has not answered yet. */
  data object Deleting : TripDeletionUiState

  /** The deletion failed; [notAllowed] tells the user is no longer the owner. */
  data class Failed(val notAllowed: Boolean) : TripDeletionUiState

  /** The trip no longer exists; the screen leaves. */
  data object Deleted : TripDeletionUiState
}

/**
 * Runs the confirmed deletion of [tripId] in the ViewModel [scope] of a screen that offers it.
 * Without a [service] nothing can be deleted.
 */
class TripDeletion(
    private val tripId: String,
    private val service: TripDeletionService?,
    private val scope: CoroutineScope,
) {
  private val _state = MutableStateFlow<TripDeletionUiState>(TripDeletionUiState.Idle)
  val state: StateFlow<TripDeletionUiState> = _state.asStateFlow()

  /** Asks the owner to confirm the deletion of the trip. */
  fun request() {
    if (_state.value == TripDeletionUiState.Idle) _state.value = TripDeletionUiState.Confirming
  }

  /** Closes the confirmation; a deletion already sent goes on. */
  fun dismiss() {
    if (
        _state.value == TripDeletionUiState.Confirming || _state.value is TripDeletionUiState.Failed
    ) {
      _state.value = TripDeletionUiState.Idle
    }
  }

  /** Deletes the trip once confirmed, or tries again after a failure the server did not refuse. */
  fun confirm() {
    val service = service ?: return
    val current = _state.value
    val retryable = current is TripDeletionUiState.Failed && !current.notAllowed
    if (current != TripDeletionUiState.Confirming && !retryable) return
    _state.value = TripDeletionUiState.Deleting
    scope.launch {
      _state.value =
          try {
            service.deleteTrip(tripId)
            TripDeletionUiState.Deleted
          } catch (exception: TripDeletionException) {
            TripDeletionUiState.Failed(exception is TripDeletionException.NotAllowed)
          }
    }
  }
}

/** Asks to confirm the deletion and tells its outcome; shows nothing before and after it. */
@Composable
fun TripDeletionDialog(
    deletion: TripDeletionUiState,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
  if (deletion == TripDeletionUiState.Idle || deletion == TripDeletionUiState.Deleted) return
  val deleting = deletion == TripDeletionUiState.Deleting
  // The server refused this user, so trying again would only be refused again.
  val refused = (deletion as? TripDeletionUiState.Failed)?.notAllowed == true
  val failure =
      (deletion as? TripDeletionUiState.Failed)?.let {
        stringResource(
            if (it.notAllowed) Res.string.trip_delete_not_allowed else Res.string.trip_delete_failed
        )
      }
  DestructiveConfirmationDialog(
      title = stringResource(Res.string.trip_delete_title),
      message =
          listOfNotNull(stringResource(Res.string.trip_delete_message), failure)
              .joinToString("\n\n"),
      confirmLabel =
          stringResource(
              if (deleting) Res.string.trip_delete_in_progress else Res.string.trip_delete_confirm
          ),
      dismissLabel = stringResource(Res.string.trip_delete_cancel),
      onConfirm = onConfirm.takeUnless { refused },
      onDismiss = onDismiss,
      confirmTestTag = C.Tag.trip_delete_confirm,
      confirmEnabled = !deleting,
      // A deletion already sent cannot be called back, so the dialog stays until it answers.
      dismissEnabled = !deleting,
  )
}
