// AI assistance was used for implementation support.
package com.swent.roamigo.ui.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.device.openAppSettings
import com.swent.roamigo.device.openDirections
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.location.CoreLocationRepository
import com.swent.roamigo.model.photo.PhotoRepository
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.activity.ActivityRepository
import com.swent.roamigo.model.users.UserRepository
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.trip_map_error_location_disabled
import com.swent.roamigo.shared.resources.trip_map_error_locations_unavailable
import com.swent.roamigo.shared.resources.trip_map_error_permission_required
import com.swent.roamigo.shared.resources.trip_map_error_sharing_failed
import com.swent.roamigo.shared.resources.trip_map_photo_marker_description
import com.swent.roamigo.shared.resources.trip_map_turn_on_location
import com.swent.roamigo.ui.theme.InkMuted
import com.swent.roamigo.ui.theme.Lagoon
import com.swent.roamigo.ui.theme.Sun
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val ACTIVITY_PIN = "activity:"
private const val PHOTO_PIN = "photo:"

/** As close as the map goes to fit a trip's places, about a neighbourhood. */
private const val TRIP_MAX_ZOOM = 14.0

/**
 * The map of one trip on iOS: the Android screen with Apple's map in it. Location is asked for only
 * when the user turns sharing on.
 */
@Composable
fun TripMapRoute(
    tripId: String,
    currentUserId: String,
    tripRepository: TripRepository,
    activityRepository: ActivityRepository,
    userRepository: UserRepository,
    photoRepository: PhotoRepository,
    locationRepository: CoreLocationRepository,
    connectivityRepository: ConnectivityRepository,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
) {
  val tripModel =
      viewModel(
          TripMapViewModel::class,
          key = "trip_map_$tripId",
          factory =
              TripMapViewModel.factory(
                  tripId,
                  tripRepository,
                  activityRepository,
                  userRepository,
                  photoRepository,
              ),
      )
  val locationModel =
      viewModel(
          LocationViewModel::class,
          key = "trip_map_location_$tripId",
          factory =
              LocationViewModel.factory(
                  tripId,
                  currentUserId,
                  locationRepository,
                  connectivityRepository,
              ),
      )
  LaunchedEffect(tripModel) { tripModel.onMapShown() }
  val uiState by tripModel.uiState.collectAsStateWithLifecycle()
  val location by locationModel.uiState.collectAsStateWithLifecycle()

  LaunchedEffect(locationModel, readOnly) {
    if (readOnly) locationModel.onPermissionSheetDismissed()
    locationModel.effects.collect { effect ->
      if (readOnly) return@collect
      when (effect) {
        LocationEffect.RequestPermission -> {
          val granted = locationRepository.requestPermission()
          // iOS asks only once, so a refusal can only be changed in Settings.
          locationModel.onPermissionResult(granted = granted, shouldShowRationale = false)
        }
        LocationEffect.OpenSettings,
        LocationEffect.OpenLocationSettings -> openAppSettings()
      }
    }
  }
  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    locationModel.onPermissionChecked(locationRepository.hasLocationPermission())
  }

  val cameraState = rememberTripMapCameraState()
  val viewport = (uiState as? TripMapUiState.Loaded)?.viewport ?: TripMapViewport.None
  val errorMessage =
      when (location.shownError) {
        LocationError.PERMISSION_REQUIRED -> Res.string.trip_map_error_permission_required
        LocationError.LOCATION_DISABLED -> Res.string.trip_map_error_location_disabled
        LocationError.SHARING_FAILED -> Res.string.trip_map_error_sharing_failed
        LocationError.LOCATIONS_UNAVAILABLE -> Res.string.trip_map_error_locations_unavailable
        null -> null
      }?.let { stringResource(it) }

  TripMapFrame(
      uiState = uiState,
      viewport = viewport,
      isSharing = location.isSharing,
      onRetry = tripModel::retryTrip,
      onRetryActivities = tripModel::retryActivities,
      onTurnOnSharing = {
        locationModel.onTurnOnSharingClick(locationRepository.hasLocationPermission())
      },
      onPauseSharing = locationModel::stopSharing,
      cameraState = cameraState,
      modifier = modifier,
      onRetryPhotos = tripModel::retryPhotos,
      onPhotoViewerClose = tripModel::closePhotoViewer,
      onActivityPopupDismiss = tripModel::clearActivitySelection,
      onDirectionsClick = { openDirections(it.latitude, it.longitude) },
      currentUserId = currentUserId,
      readOnly = readOnly,
      locationErrorMessage = errorMessage,
      locationErrorActionLabel =
          if (location.canTurnOnLocation) stringResource(Res.string.trip_map_turn_on_location)
          else null,
      onLocationErrorAction = locationModel::onLocationErrorAction,
      isOffline = location.isOffline,
      isStartingSharing = location.isStartingSharing,
  ) { layout, mapModifier ->
    SideEffect {
      // Apple's legal notice sits at the bottom left of its map.
      layout.logoAreaHeight = 24.dp
    }
    val loaded = uiState as? TripMapUiState.Loaded
    val pins = mutableListOf<MapPin>()
    loaded?.activityMarkers?.forEach { marker ->
      val suggestion = marker.kind == TripMarkerKind.SUGGESTION
      pins +=
          MapPin(
              id = ACTIVITY_PIN + marker.id,
              latitude = marker.latitude,
              longitude = marker.longitude,
              title = marker.locationName,
              // A suggestion's pin is the light one, as the outlined pin on Android.
              color = if (suggestion) Color.White else Lagoon,
              glyphColor = if (suggestion) Lagoon else Color.White,
          )
    }
    loaded?.photoMarkers?.forEachIndexed { index, marker ->
      pins +=
          MapPin(
              id = PHOTO_PIN + index,
              latitude = marker.coordinate.latitude,
              longitude = marker.coordinate.longitude,
              title =
                  pluralStringResource(
                      Res.plurals.trip_map_photo_marker_description,
                      marker.photoCount,
                      marker.photoCount,
                  ),
              color = Sun,
              glyph = marker.photoCount.toString(),
          )
    }
    location.memberLocations.forEach { member ->
      val info =
          loaded?.members?.get(member.userId) ?: memberDisplayInfo(member.userId, null)
      pins +=
          MapPin(
              id = "member:" + member.userId,
              latitude = member.latitude,
              longitude = member.longitude,
              title = info.displayName,
              color = if (member.userId in location.staleMemberIds) InkMuted else Sun,
              glyph = info.initial,
          )
    }
    val camera =
        remember(viewport, cameraState.hasUserMovedCamera, layout.bannersHeight) {
          if (cameraState.hasUserMovedCamera) null
          else MapCamera(viewport, TRIP_MAX_ZOOM, topInset = layout.bannersHeight.value.toDouble())
        }
    AppleMap(
        pins = pins,
        camera = camera,
        events =
            MapEvents(
                onPinClick = { id ->
                  if (id.startsWith(ACTIVITY_PIN)) {
                    tripModel.selectActivity(id.removePrefix(ACTIVITY_PIN))
                  } else if (id.startsWith(PHOTO_PIN)) {
                    loaded
                        ?.photoMarkers
                        ?.getOrNull(id.removePrefix(PHOTO_PIN).toInt())
                        ?.let { tripModel.selectPhotoGroup(it.coordinate) }
                  }
                },
                onTap = tripModel::clearActivitySelection,
                onUserGesture = { cameraState.onCameraGesture(viewport) },
            ),
        modifier = mapModifier,
        showsUserLocation = location.shownMyLocation != null,
        topPadding = layout.bannersHeight.value.toDouble(),
    )
  }
  if (!readOnly) {
    LocationPermissionSheet(
        sheet = location.permissionSheet,
        onContinue = {
          locationModel.onRationaleContinue(locationRepository.hasLocationPermission())
        },
        onOpenSettings = locationModel::onOpenSettings,
        onDismiss = locationModel::onPermissionSheetDismissed,
    )
  }
}
