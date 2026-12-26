// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.options

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.trip_leave_confirm
import com.swent.roamigo.shared.resources.trip_leave_failed
import com.swent.roamigo.shared.resources.trip_leave_in_progress
import com.swent.roamigo.shared.resources.trip_leave_message
import com.swent.roamigo.shared.resources.trip_leave_not_allowed
import com.swent.roamigo.shared.resources.trip_leave_offline
import com.swent.roamigo.shared.resources.trip_leave_stay
import com.swent.roamigo.shared.resources.trip_leave_title
import com.swent.roamigo.ui.components.TripActionButton
import com.swent.roamigo.ui.components.TripActionButtonMinHeight
import com.swent.roamigo.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Shows the question of [viewModel] while it is asked, and calls [onLeft] once the user left.
 *
 * @param beforeLeaving stops what the trip screen itself does with the location, such as a sharing
 *   that is still starting.
 */
@Composable
fun LeaveTripHost(
    viewModel: LeaveTripViewModel,
    beforeLeaving: () -> Unit,
    onLeft: () -> Unit,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val currentOnLeft by rememberUpdatedState(onLeft)
  LaunchedEffect(state) { if (state == LeaveTripUiState.Left) currentOnLeft() }
  (state as? LeaveTripUiState.Asking)?.let { asking ->
    LeaveTripSheet(
        asking,
        onConfirm = { viewModel.confirm(beforeLeaving) },
        onDismiss = viewModel::dismiss,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LeaveTripSheet(
    state: LeaveTripUiState.Asking,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
  // A request already sent cannot be called back, so the sheet stays until it answers.
  val leaving by rememberUpdatedState(state.isLeaving)
  ModalBottomSheet(
      onDismissRequest = onDismiss,
      sheetState =
          rememberModalBottomSheetState(
              skipPartiallyExpanded = true,
              confirmValueChange = { it != SheetValue.Hidden || !leaving },
          ),
      containerColor = MaterialTheme.colorScheme.surface,
  ) {
    LeaveTripContent(state, onConfirm, onDismiss)
  }
}

/** The question without the sheet around it. */
@Composable
fun LeaveTripContent(
    state: LeaveTripUiState.Asking,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
  Column(
      Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = Spacing.screenPadding)
          .padding(bottom = Spacing.extraLarge)
          .testTag(C.Tag.trip_leave_sheet),
      verticalArrangement = Arrangement.spacedBy(Spacing.medium),
  ) {
    Text(
        stringResource(Res.string.trip_leave_title, state.tripName),
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        stringResource(Res.string.trip_leave_message),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    state.failure?.let { failure ->
      Text(
          stringResource(
              when (failure) {
                LeaveTripFailure.OFFLINE -> Res.string.trip_leave_offline
                LeaveTripFailure.NOT_ALLOWED -> Res.string.trip_leave_not_allowed
                LeaveTripFailure.UNCONFIRMED -> Res.string.trip_leave_failed
              }
          ),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error,
          modifier =
              Modifier.testTag(C.Tag.trip_leave_error).semantics {
                liveRegion = LiveRegionMode.Polite
              },
      )
    }
    // The server refused, so trying again would only be refused again.
    if (state.failure != LeaveTripFailure.NOT_ALLOWED) {
      Button(
          onClick = onConfirm,
          enabled = !state.isLeaving,
          modifier =
              Modifier.fillMaxWidth()
                  .heightIn(min = TripActionButtonMinHeight)
                  .testTag(C.Tag.trip_leave_confirm),
          shape = MaterialTheme.shapes.small,
          colors =
              ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.error,
                  contentColor = MaterialTheme.colorScheme.onError,
              ),
      ) {
        Text(
            stringResource(
                if (state.isLeaving) Res.string.trip_leave_in_progress
                else Res.string.trip_leave_confirm
            )
        )
      }
    }
    TripActionButton(
        onClick = onDismiss,
        outlined = true,
        loading = state.isLeaving,
        modifier = Modifier.testTag(C.Tag.trip_leave_stay),
    ) {
      Text(stringResource(Res.string.trip_leave_stay))
    }
  }
}
