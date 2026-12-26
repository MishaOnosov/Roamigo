// Implemented with assistance from OpenAI Codex.
package com.swent.roamigo.ui.trip.activity

import androidx.compose.runtime.saveable.Saver
import org.jetbrains.compose.resources.stringResource
import com.swent.roamigo.ui.trip.stringResource
import com.swent.roamigo.ui.trip.TripText
import com.swent.roamigo.ui.trip.TripBackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.activity_form_discard_title
import com.swent.roamigo.ui.components.DiscardChangesDialog

// Each opening has its own identity so callbacks cannot affect a later opening of the same overlay.
/**
 * What covers the activity form: a picker or a dialog. It is saved with the state so the form
 * returns to it after process death.
 */
class FormOverlay(val kind: Kind) {
  /** What can be shown above the form. */
  enum class Kind {
    PlacePicker,
    DiscardConfirmation,
    CallerConfirmation,
  }
}

// Only the kind is saved: a restored overlay is a new opening.
private val FormOverlaySaver =
    Saver<FormOverlay?, String>(
        save = { it?.kind?.name.orEmpty() },
        restore = { name ->
          FormOverlay.Kind.entries.firstOrNull { it.name == name }?.let(::FormOverlay)
        },
    )

/** The overlay of one form, saved so that the form returns to it after process death. */
@Composable
fun rememberFormOverlayState(): MutableState<FormOverlay?> =
    rememberSaveable(stateSaver = FormOverlaySaver) { mutableStateOf(null) }

/**
 * Keeps the active picker or discard prompt across state restoration. The caller owns the draft and
 * supplies the picker content, including Back handling while the picker is shown. A caller with its
 * own confirmation can supply [overlayState] and render that prompt inside [form].
 *
 * The picker and close policies are read at action time because a callback queued by the form can
 * run after its ViewModel has started saving.
 */
@Composable
fun FormRouteContent(
    canOpenPicker: () -> Boolean,
    canClose: () -> Boolean,
    needsDiscard: () -> Boolean,
    onClose: () -> Unit,
    discardMessage: TripText,
    picker: @Composable (closePicker: () -> Unit) -> Unit,
    overlayState: MutableState<FormOverlay?> = rememberFormOverlayState(),
    form: @Composable (openPicker: () -> Unit, close: () -> Unit) -> Unit,
) {
  var overlay by overlayState
  val activeOverlay = overlay
  val latestCanOpenPicker by rememberUpdatedState(canOpenPicker)
  val latestCanClose by rememberUpdatedState(canClose)
  val latestNeedsDiscard by rememberUpdatedState(needsDiscard)
  val latestOnClose by rememberUpdatedState(onClose)

  if (activeOverlay?.kind == FormOverlay.Kind.PlacePicker) {
    picker { if (overlay === activeOverlay) overlay = null }
    return
  }

  val close: () -> Unit = {
    if (overlay == null && latestCanClose()) {
      if (latestNeedsDiscard()) {
        overlay = FormOverlay(FormOverlay.Kind.DiscardConfirmation)
      } else {
        latestOnClose()
      }
    }
  }
  TripBackHandler(onBack = close)
  form(
      {
        if (overlay == null && latestCanOpenPicker()) {
          overlay = FormOverlay(FormOverlay.Kind.PlacePicker)
        }
      },
      close,
  )
  if (activeOverlay?.kind == FormOverlay.Kind.DiscardConfirmation) {
    DiscardChangesDialog(
        title = stringResource(Res.string.activity_form_discard_title),
        message = stringResource(discardMessage),
        onDiscard = {
          if (overlay === activeOverlay) {
            overlay = null
            if (latestCanClose()) latestOnClose()
          }
        },
        onKeepEditing = { if (overlay === activeOverlay) overlay = null },
        discardTestTag = ActivityFormTestTags.DISCARD_CONFIRM,
    )
  }
}
