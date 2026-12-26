// AI assistance was used for implementation support.
package com.swent.roamigo.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.swent.roamigo.ui.map.TripOverviewMapRoute

/** The world map tab. */
internal fun NavGraphBuilder.worldMapScreen(
    route: String,
    dependencies: IosDependencies,
    onOpenTrip: (String) -> Unit,
    onTripsClick: () -> Unit,
    onFriendsClick: () -> Unit,
) {
  composable(route) {
    Box(Modifier.background(MaterialTheme.colorScheme.background)) {
      TripOverviewMapRoute(
          tripRepository = dependencies.tripRepository,
          destinationRepository = dependencies.destinationRepository,
          connectivityRepository = dependencies.connectivityRepository,
          onOpenTrip = onOpenTrip,
          onTripsClick = onTripsClick,
          onFriendsClick = onFriendsClick,
      )
    }
  }
}
