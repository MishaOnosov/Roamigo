// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.sortday

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.place.PlacePhotoRepository
import com.swent.roamigo.model.trip.activity.ActivityRepository
import com.swent.roamigo.ui.trip.TripBackHandler
import kotlinx.datetime.LocalDate

/**
 * Connects the preview of a sorted [day] to its repositories.
 *
 * @param onClose called when the user keeps the day as it is, or once the new order is applied.
 */
@Composable
fun SortDayRoute(
    tripId: String,
    day: LocalDate,
    activityRepository: ActivityRepository,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    placePhotos: PlacePhotoRepository? = null,
) {
  val factory =
      remember(tripId, day) {
        SortDayViewModel.factory(tripId, day, activityRepository, placePhotos)
      }
  val model: SortDayViewModel = viewModel(factory = factory)
  val state by model.uiState.collectAsStateWithLifecycle()
  val currentOnClose by rememberUpdatedState(onClose)
  val done = (state as? SortDayUiState.Ready)?.done == true
  LaunchedEffect(done) { if (done) currentOnClose() }
  // Leaving in the middle of applying would leave the day half moved without saying so.
  TripBackHandler(enabled = (state as? SortDayUiState.Ready)?.applying == true) {}
  SortDayScreen(day, state, model::apply, onClose, model::load, modifier)
}
