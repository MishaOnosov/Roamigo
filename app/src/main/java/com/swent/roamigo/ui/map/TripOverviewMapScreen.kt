// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.map

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mapbox.geojson.Point
import com.mapbox.maps.Style
import com.mapbox.maps.ViewAnnotationAnchor
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.MapboxMapComposable
import com.mapbox.maps.extension.compose.annotation.ViewAnnotation
import com.mapbox.maps.extension.compose.style.MapStyle
import com.mapbox.maps.extension.compose.style.projection.generated.Projection
import com.mapbox.maps.extension.compose.style.rememberStyleState
import com.mapbox.maps.viewannotation.annotationAnchor
import com.mapbox.maps.viewannotation.geometry
import com.mapbox.maps.viewannotation.viewAnnotationOptions
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.destination.DestinationRepository
import com.swent.roamigo.model.time.ZonedClock
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.ui.components.rememberNotImplementedAction
import kotlin.math.roundToInt
import kotlinx.datetime.LocalDate

/** Connects [tripRepository] to [TripOverviewMapScreen] through its ViewModel. */
@Composable
fun TripOverviewMapRoute(
    tripRepository: TripRepository,
    modifier: Modifier = Modifier,
    onOpenTrip: (String) -> Unit = rememberNotImplementedAction(),
    onTripsClick: () -> Unit = {},
    onMapClick: () -> Unit = {},
    onFriendsClick: () -> Unit = rememberNotImplementedAction(),
    destinationRepository: DestinationRepository? = null,
    connectivityRepository: ConnectivityRepository? = null,
) {
  val viewModel = viewModel {
    TripOverviewMapViewModel(tripRepository, destinationRepository, connectivityRepository)
  }
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  // The screen is kept while another tab is open, so what changed meanwhile is read on return.
  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

  TripOverviewMapScreen(
      uiState = uiState,
      modifier = modifier,
      onOpenTrip = onOpenTrip,
      onSelectTrip = viewModel::selectTrip,
      onCloseTrip = viewModel::closeTrip,
      onOpenGroup = viewModel::openGroup,
      onShowAll = viewModel::showAll,
      onRetry = viewModel::loadTrips,
      onTripsClick = onTripsClick,
      onMapClick = onMapClick,
      onFriendsClick = onFriendsClick,
  )
}

/**
 * The world map of all trips. In portrait the trips are in a panel that can be dragged up over the
 * map; in landscape they are beside it. The card of the selected trip takes the list's place.
 */
@Composable
fun TripOverviewMapScreen(
    uiState: TripOverviewMapUiState,
    modifier: Modifier = Modifier,
    onOpenTrip: (String) -> Unit = rememberNotImplementedAction(),
    onSelectTrip: (String) -> Unit = {},
    onCloseTrip: () -> Unit = {},
    onOpenGroup: (List<String>) -> Unit = {},
    onShowAll: () -> Unit = {},
    onRetry: () -> Unit = {},
    onTripsClick: () -> Unit = {},
    onMapClick: () -> Unit = {},
    onFriendsClick: () -> Unit = rememberNotImplementedAction(),
    clock: ZonedClock = ZonedClock.systemDefaultZone(),
) {
  TripOverviewMapContent(
      uiState = uiState,
      modifier = modifier,
      onOpenTrip = onOpenTrip,
      onSelectTrip = onSelectTrip,
      onCloseTrip = onCloseTrip,
      onOpenGroup = onOpenGroup,
      onShowAll = onShowAll,
      onRetry = onRetry,
      onTripsClick = onTripsClick,
      onMapClick = onMapClick,
      onFriendsClick = onFriendsClick,
      clock = clock,
  ) { state ->
    WorldMapboxMap(state)
  }
}

/** The Mapbox map of the world, with one pin per trip. */
@Composable
private fun WorldMapboxMap(state: WorldMapViewState) {
  val uiState = state.uiState
  val bottomCover = state.bottomCover
  val density = LocalDensity.current
  val ornamentPadding = tripMapOrnamentPadding(state.headerHeight)
  val viewport =
      rememberWorldMapViewport(
          camera = state.camera,
          insets =
              with(density) {
                WorldInsets(
                    top = (state.headerHeight + TripMapBannersPadding).toPx().toDouble(),
                    bottom = bottomCover.toPx().toDouble(),
                    side = PIN_ROOM.toPx().toDouble(),
                )
              },
          refit = state.refit,
      )
  // In quarter steps, so pins are not laid out again on every frame of a zoom.
  val zoom by
      remember(viewport) {
        derivedStateOf { ((viewport.cameraState?.zoom ?: WORLD_MAX_ZOOM) * 4).roundToInt() / 4.0 }
      }
  MapboxMap(
      modifier = Modifier.fillMaxSize(),
      mapViewportState = viewport,
      compass = { Compass(contentPadding = ornamentPadding, alignment = Alignment.TopEnd) },
      // A scale means little on a map of the world, and it ran across the title.
      scaleBar = {},
      // The logo and the attribution stay above whatever covers the bottom of the map.
      logo = {
        Logo(
            contentPadding =
                PaddingValues(
                    start = MapboxLogoPadding,
                    bottom = bottomCover + MapboxLogoPadding,
                )
        )
      },
      attribution = {
        Attribution(
            contentPadding =
                PaddingValues(
                    start = ATTRIBUTION_START,
                    bottom = bottomCover + MapboxLogoPadding,
                )
        )
      },
      style = {
        // A calm built-in style, flat so that the whole world reads at once.
        MapStyle(
            style = Style.LIGHT,
            styleState = rememberStyleState { projection = Projection.MERCATOR },
        )
      },
  ) {
    clusterPins(uiState.markers, zoom, uiState.selectedTripId).forEach { cluster ->
      WorldMapAnnotation(
          cluster = cluster,
          photos = uiState.photos,
          today = state.today,
          selectedTripId = uiState.selectedTripId,
          onSelectTrip = state.onSelectTrip,
          onOpenGroup = state.onOpenGroup,
      )
    }
  }
}

/** The pin of one trip, or of several that would cover each other, at a real place. */
@Composable
@MapboxMapComposable
private fun WorldMapAnnotation(
    cluster: PinCluster,
    photos: Map<String, DestinationPhoto>,
    today: LocalDate,
    selectedTripId: String?,
    onSelectTrip: (String) -> Unit,
    onOpenGroup: (List<String>) -> Unit,
) {
  val marker = cluster.markers.first()
  val count = cluster.markers.size
  val isSelected = marker.tripId == selectedTripId
  key(marker.tripId) {
    ViewAnnotation(
        options =
            viewAnnotationOptions {
              geometry(Point.fromLngLat(marker.longitude, marker.latitude))
              annotationAnchor { anchor(ViewAnnotationAnchor.BOTTOM) }
              // Pins that would cover each other are one pin; Mapbox must not hide the rest.
              allowOverlap(true)
              selected(isSelected)
            }
    ) {
      val stages = cluster.markers.map { tripStageOf(it.startDate, it.endDate, today) }
      val text = worldPinText(cluster, today)
      WorldMapPin(
          tripId = marker.tripId,
          city = marker.locationName,
          description = text.description,
          photo = photos[marker.tripId],
          isUpcoming = stages.all { it == TripStage.UPCOMING },
          isSelected = isSelected,
          count = count,
          clickLabel = text.clickLabel,
          onClick = {
            if (count == 1) onSelectTrip(marker.tripId)
            else onOpenGroup(cluster.markers.map { it.tripId })
          },
      )
    }
  }
}

private val PIN_ROOM = 48.dp
private val ATTRIBUTION_START = 92.dp
