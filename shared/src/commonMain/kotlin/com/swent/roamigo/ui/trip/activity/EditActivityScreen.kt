// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.activity_edit_back
import com.swent.roamigo.shared.resources.activity_edit_load_failed
import com.swent.roamigo.shared.resources.activity_edit_loading
import com.swent.roamigo.shared.resources.activity_edit_not_found
import com.swent.roamigo.shared.resources.activity_edit_retry
import com.swent.roamigo.model.trip.Activity
import com.swent.roamigo.model.trip.activity.ActivityRepository
import com.swent.roamigo.ui.theme.Spacing

/**
 * Loads the accepted activity [activityId] of [tripId], then hands it to [form].
 *
 * The form needs the stored activity to start: [ActivityFormMode.Edit] fills its fields, keeps an
 * unchanged start instant and the activity's length from it. So this reads the activity first and
 * only then shows the form.
 *
 * @param onClose called when the user leaves because the activity cannot be opened.
 */
@Composable
fun EditActivityHost(
    activityRepository: ActivityRepository,
    tripId: String,
    activityId: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    form: @Composable (Activity) -> Unit,
) {
  val loader: EditActivityViewModel =
      viewModel(factory = EditActivityViewModel.factory(activityRepository, tripId, activityId))
  val state by loader.uiState.collectAsStateWithLifecycle()
  when (val current = state) {
    is EditActivityUiState.Loaded -> form(current.activity)
    is EditActivityUnavailable ->
        EditActivityScreen(current, onRetry = loader::load, onClose = onClose, modifier)
  }
}

/** Shows that the activity to edit is loading, or why it cannot be opened. */
@Composable
fun EditActivityScreen(
    state: EditActivityUnavailable,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
  Column(
      modifier
          .fillMaxSize()
          .padding(Spacing.screenPadding)
          .testTag(ActivityFormTestTags.EDIT_LOAD_SCREEN),
      verticalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterVertically),
      horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    when (state) {
      EditActivityUnavailable.Loading -> {
        CircularProgressIndicator()
        Text(stringResource(Res.string.activity_edit_loading))
      }
      EditActivityUnavailable.Failed -> {
        Text(stringResource(Res.string.activity_edit_load_failed), textAlign = TextAlign.Center)
        Button(
            onClick = onRetry,
            modifier = Modifier.testTag(ActivityFormTestTags.EDIT_LOAD_RETRY),
        ) {
          Text(stringResource(Res.string.activity_edit_retry))
        }
      }
      EditActivityUnavailable.NotFound ->
          Text(stringResource(Res.string.activity_edit_not_found), textAlign = TextAlign.Center)
    }
    // Leaving is always possible, but offered as a button only once loading has stopped.
    if (state != EditActivityUnavailable.Loading) {
      TextButton(
          onClick = onClose,
          modifier = Modifier.testTag(ActivityFormTestTags.EDIT_LOAD_CLOSE),
      ) {
        Text(stringResource(Res.string.activity_edit_back))
      }
    }
  }
}
