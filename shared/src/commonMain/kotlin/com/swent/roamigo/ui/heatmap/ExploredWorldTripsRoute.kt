package com.swent.roamigo.ui.heatmap

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.ui.trip.history.TripHistoryUiState
import com.swent.roamigo.ui.trip.history.TripHistoryViewModel

/** Reuses the ViewModels owned by the Trip History back stack entry. */
@Composable
fun ExploredWorldRoute(
    tripRepository: TripRepository,
    countryCounts: VisitedCountryCounts,
    sharedOwner: ViewModelStoreOwner,
    onBackClick: () -> Unit,
) {
  val historyViewModel: TripHistoryViewModel =
      viewModel(
          viewModelStoreOwner = sharedOwner,
          factory = TripHistoryViewModel.factory(tripRepository),
      )

  val historyState by historyViewModel.uiState.collectAsStateWithLifecycle()

  val completedTripCount = (historyState as? TripHistoryUiState.Success)?.trips?.size

  ExploredWorldRoute(
      countryCounts = countryCounts,
      completedTripCount = completedTripCount,
      onBackClick = onBackClick,
      owner = sharedOwner,
  )
}
