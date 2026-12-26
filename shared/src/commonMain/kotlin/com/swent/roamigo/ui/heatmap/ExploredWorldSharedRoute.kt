// AI assistance was used for implementation support.
package com.swent.roamigo.ui.heatmap

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Shows the explored world for [countryCounts]. The caller supplies [completedTripCount], null
 * while it is unknown, because it comes from the Trip History.
 */
@Composable
fun ExploredWorldRoute(
    countryCounts: VisitedCountryCounts,
    completedTripCount: Int?,
    onBackClick: () -> Unit,
    owner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current),
) {
  val heatmapViewModel: TravelHeatmapViewModel =
      viewModel(
          viewModelStoreOwner = owner,
          factory = TravelHeatmapViewModel.factory(countryCounts),
      )

  val heatmapState by heatmapViewModel.uiState.collectAsStateWithLifecycle()

  ExploredWorldScreen(
      uiState = heatmapState,
      completedTripCount = completedTripCount,
      onBackClick = onBackClick,
  )
}
