// AI assistance was used for implementation support.
package com.swent.roamigo.ui.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.destination.DestinationRepository
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.ui.theme.Lagoon
import kotlin.math.roundToInt

/** The world map of all trips on iOS: the Android screen with Apple's map in it. */
@Composable
fun TripOverviewMapRoute(
    tripRepository: TripRepository,
    destinationRepository: DestinationRepository,
    connectivityRepository: ConnectivityRepository,
    modifier: Modifier = Modifier,
    onOpenTrip: (String) -> Unit,
    onTripsClick: () -> Unit,
    onFriendsClick: () -> Unit,
) {
  val viewModel =
      viewModel(
          TripOverviewMapViewModel::class,
          factory =
              viewModelFactory {
                initializer {
                  TripOverviewMapViewModel(
                      tripRepository,
                      destinationRepository,
                      connectivityRepository,
                  )
                }
              },
      )
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

  TripOverviewMapContent(
      uiState = uiState,
      modifier = modifier,
      onOpenTrip = onOpenTrip,
      onSelectTrip = viewModel::selectTrip,
      onCloseTrip = viewModel::closeTrip,
      onOpenGroup = viewModel::openGroup,
      onShowAll = viewModel::showAll,
      onRetry = viewModel::loadTrips,
      onTripsClick = onTripsClick,
      onMapClick = {},
      onFriendsClick = onFriendsClick,
  ) { state ->
    WorldAppleMap(state)
  }
}

@Composable
private fun WorldAppleMap(state: WorldMapViewState) {
  val uiState = state.uiState
  // In quarter steps, so pins are not laid out again on every frame of a zoom.
  var zoom by remember { mutableStateOf(WORLD_MAX_ZOOM) }
  val clusters =
      remember(uiState.markers, zoom, uiState.selectedTripId) {
        clusterPins(uiState.markers, zoom, uiState.selectedTripId)
      }
  val pins = clusters.map { cluster ->
    val first = cluster.markers.first()
    key(first.tripId) {
      val count = cluster.markers.size
      MapPin(
          id = first.tripId,
          latitude = first.latitude,
          longitude = first.longitude,
          title = worldPinText(cluster, state.today).description,
          color = Lagoon,
          // The description is a sentence for VoiceOver, too long to print on the map.
          showsTitle = false,
          glyph = if (count > 1) count.toString() else first.title.take(1).uppercase(),
      )
    }
  }
  val camera =
      when (val target = state.camera) {
        is WorldCamera.Trip ->
            MapCamera(
                TripMapViewport.Centered(
                    target.coordinate.latitude,
                    target.coordinate.longitude,
                ),
                SELECTED_TRIP_ZOOM,
                request = state.refit,
            )
        is WorldCamera.Fit ->
            MapCamera(
                target.viewport,
                target.maxZoom,
                topInset = state.headerHeight.value.toDouble(),
                bottomInset = state.bottomCover.value.toDouble(),
                request = state.refit,
            )
      }
  AppleMap(
      pins = pins,
      camera = camera,
      events =
          MapEvents(
              onPinClick = { id ->
                val cluster = clusters.firstOrNull { it.markers.first().tripId == id }
                if (cluster != null) {
                  if (cluster.markers.size == 1) state.onSelectTrip(id)
                  else state.onOpenGroup(cluster.markers.map { it.tripId })
                }
              },
              onZoom = { zoom = (it * 4).roundToInt() / 4.0 },
          ),
      // Without a size the native view is laid out empty.
      modifier = Modifier.fillMaxSize(),
      topPadding = state.headerHeight.value.toDouble(),
  )
}

private const val SELECTED_TRIP_ZOOM = 4.5
