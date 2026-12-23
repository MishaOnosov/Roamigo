// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.map

import android.animation.ValueAnimator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.EdgeInsets
import com.mapbox.maps.MapboxExperimental
import com.mapbox.maps.extension.compose.MapState
import com.mapbox.maps.extension.compose.animation.viewport.MapViewportState
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.gestures.GestureInput
import com.mapbox.maps.extension.compose.rememberMapState
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/** Space, in pixels, that what covers the top and the bottom of the world map takes. */
internal data class WorldInsets(val top: Double, val bottom: Double, val side: Double)

/**
 * Remembers the camera of the world map and moves it when [camera] or [insets] change, or when
 * [refit] is increased. The first placement is immediate; later moves are animated unless the
 * system has animations turned off.
 */
@Composable
internal fun rememberWorldMapViewport(
    camera: WorldCamera,
    insets: WorldInsets,
    refit: Int,
): MapViewportState {
  val mapViewportState = rememberMapViewportState()
  var placed by remember { mutableStateOf(false) }

  LaunchedEffect(camera, insets, refit, mapViewportState) {
    val target = mapViewportState.worldCameraOptions(camera, insets) ?: return@LaunchedEffect
    currentCoroutineContext().ensureActive()
    if (placed && ValueAnimator.areAnimatorsEnabled()) mapViewportState.flyTo(target)
    else mapViewportState.setCameraOptions(target)
    placed = true
  }

  return mapViewportState
}

private suspend fun MapViewportState.worldCameraOptions(
    camera: WorldCamera,
    insets: WorldInsets,
): CameraOptions? {
  val padding = EdgeInsets(insets.top, 0.0, insets.bottom, 0.0)
  fun centred(latitude: Double, longitude: Double, zoom: Double) =
      CameraOptions.Builder()
          .center(Point.fromLngLat(longitude, latitude))
          .zoom(zoom)
          .padding(padding)
          .build()
  return when (camera) {
    is WorldCamera.Trip ->
        centred(camera.coordinate.latitude, camera.coordinate.longitude, SELECTED_TRIP_ZOOM)
    is WorldCamera.Overview ->
        when (val viewport = camera.viewport) {
          TripMapViewport.None -> null
          is TripMapViewport.Centered ->
              centred(viewport.latitude, viewport.longitude, WORLD_MAX_ZOOM)
          is TripMapViewport.FitAll -> {
            val none = EdgeInsets(0.0, 0.0, 0.0, 0.0)
            val fitted =
                cameraForCoordinates(
                    coordinates =
                        viewport.coordinates.map { Point.fromLngLat(it.longitude, it.latitude) },
                    camera = CameraOptions.Builder().padding(none).build(),
                    coordinatesPadding =
                        EdgeInsets(
                            insets.top + insets.side,
                            insets.side,
                            insets.bottom + insets.side,
                            insets.side,
                        ),
                )
            val zoom = fitted.zoom
            // Without a centre the map had no room for the points; keep the camera where it is.
            if (fitted.center == null || zoom == null) null
            else fitted.toBuilder().padding(none).zoom(minOf(zoom, WORLD_MAX_ZOOM)).build()
          }
        }
  }
}

/** The closest the overview goes, so that even one trip is shown on a map of the world. */
internal const val WORLD_MAX_ZOOM = 3.0

private const val SELECTED_TRIP_ZOOM = 4.5

/**
 * Applies changing bounds only while [autoFrame] allows automatic camera movement.
 *
 * @param topInset height in pixels of what covers the top of the map, kept free of fitted points.
 */
@Composable
internal fun rememberTripMapViewportState(
    viewport: TripMapViewport,
    autoFrame: Boolean = true,
    topInset: Double = 0.0,
): MapViewportState {
  val mapViewportState = rememberMapViewportState()

  LaunchedEffect(viewport, autoFrame, topInset, mapViewportState) {
    if (autoFrame) mapViewportState.apply(viewport, topInset)
  }

  return mapViewportState
}

/** Observes camera gestures even before any trip coordinates have arrived. */
@OptIn(MapboxExperimental::class)
@Composable
internal fun rememberTripMapGesturesState(onCameraGesture: () -> Unit): MapState {
  val mapState = rememberMapState()
  val onGesture by rememberUpdatedState(onCameraGesture)
  mapState.gesturesState.GestureInput {
    coroutineScope {
      launch { detectMoveGestures(onMoveBegin = { onGesture() }) }
      launch { detectScaleGestures(onScaleBegin = { onGesture() }) }
      launch { detectRotateGestures(onRotateBegin = { onGesture() }) }
      launch { detectShoveGestures(onShoveBegin = { onGesture() }) }
    }
  }
  // Double-tap zoom and mouse-wheel animations do not begin a scale gesture.
  LaunchedEffect(mapState) {
    mapState.cameraChangedEvents.collect {
      val gestures = mapState.gesturesState
      if (gestures.isUserAnimationInProgress()) {
        onGesture()
      }
    }
  }
  return mapState
}

private suspend fun MapViewportState.apply(viewport: TripMapViewport, topInset: Double) {
  when (viewport) {
    TripMapViewport.None -> Unit
    // Fitting one point would zoom in as far as the map allows, to street level.
    is TripMapViewport.Centered -> setCameraOptions(viewport.toCameraOptions())
    is TripMapViewport.FitAll -> fitCoordinates(viewport.coordinates, topInset)
  }
}

/** Zoom showing a whole city around a single point, instead of the closest the map allows. */
internal const val SINGLE_POINT_ZOOM = 11.0

/** The Mapbox camera that shows this viewport. */
internal fun TripMapViewport.Centered.toCameraOptions(): CameraOptions =
    CameraOptions.Builder()
        .center(Point.fromLngLat(longitude, latitude))
        .zoom(SINGLE_POINT_ZOOM)
        .build()

// Camera fitting depends on the rendered map's dimensions and stays beside the SDK viewport.
private suspend fun MapViewportState.fitCoordinates(
    coordinates: List<MapCoordinate>,
    topInset: Double,
) {
  val cameraOptions =
      cameraForCoordinates(
          coordinates = coordinates.map { Point.fromLngLat(it.longitude, it.latitude) },
          coordinatesPadding = EdgeInsets(100.0 + topInset, 50.0, 100.0, 50.0),
      )
  val adjustedCameraOptions =
      cameraOptions.zoom.let { zoom -> cameraOptions.toBuilder().zoom(zoom?.minus(0.3)).build() }
  // Coordinate fitting can suspend until the map has dimensions; a gesture may cancel it.
  currentCoroutineContext().ensureActive()
  if (adjustedCameraOptions.center != null) {
    setCameraOptions(adjustedCameraOptions)
  }
}
