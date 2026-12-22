// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui.map

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mapbox.geojson.Point
import com.mapbox.maps.ViewAnnotationAnchor
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.annotation.ViewAnnotation
import com.mapbox.maps.viewannotation.annotationAnchor
import com.mapbox.maps.viewannotation.geometry
import com.mapbox.maps.viewannotation.viewAnnotationOptions
import com.swent.roamigo.R
import com.swent.roamigo.model.location.MemberLocation
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.photos.PhotoViewer

/**
 * Connects the trip and location ViewModels to [TripMapScreen] using caller-provided factories.
 *
 * Both ViewModels are scoped to [tripId], so that each trip gets its own. Opening the route neither
 * requests a permission nor starts sharing the user's location.
 *
 * Turning sharing on without the location permission goes through [LocationViewModel]'s permission
 * flow: this screen renders its sheets and carries out its effects, showing the system permission
 * dialog through the Activity Result API and opening the app's settings. The permission is checked
 * again each time the screen resumes, e.g. after the user visited the settings.
 *
 * @param tripId identifier of the trip to show.
 * @param locationViewModelFactory creates the location ViewModel, or null while it is unavailable.
 * @param modifier modifier applied to the screen.
 * @param permissionChecker tells whether the location permission is granted, and whether the system
 *   would ask for it again after a refusal.
 * @param startActivity starts the activity of an intent, such as the app's settings. A toast tells
 *   the user when the device has no screen for it.
 * @param readOnly whether location sharing controls and permission requests are disabled.
 * @param currentUserId the signed-in user, for the photo viewer's fallback photographer name.
 * @param sharedTripModel uses the trip host’s activity observer when the map is a tab.
 * @param uriNavigator opens directions to an activity in another app. A toast tells the user when
 *   no app can.
 */
@Composable
fun TripMapRoute(
    tripId: String,
    sharedTripModel: TripMapViewModel,
    locationViewModelFactory: ViewModelProvider.Factory?,
    modifier: Modifier = Modifier,
    permissionChecker: LocationPermissionChecker = rememberLocationPermissionChecker(),
    startActivity: (Intent) -> Unit = LocalContext.current::startActivity,
    readOnly: Boolean = false,
    currentUserId: String? = null,
    uriNavigator: UriNavigator = rememberUriNavigator(),
) {
  val tripMapViewModel = sharedTripModel
  val locationViewModel: LocationViewModel? = locationViewModelFactory?.let {
    viewModel(key = "trip_map_location_$tripId", factory = it)
  }
  // This route is only composed for the map, so the trip's photos start loading here.
  LaunchedEffect(tripMapViewModel) { tripMapViewModel.onMapShown() }
  val tripUiState by tripMapViewModel.uiState.collectAsStateWithLifecycle()
  val locationUiState =
      locationViewModel?.uiState?.collectAsStateWithLifecycle()?.value ?: LocationUiState()
  val context = LocalContext.current

  val permissionLauncher =
      rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
          results ->
        // The trip may become read-only while the system permission dialog is open.
        if (readOnly) locationViewModel?.onPermissionSheetDismissed()
        // Asked after the answer: only then does the system tell a refusal it will repeat from one
        // that is final.
        locationViewModel?.onPermissionResult(
            granted = results.values.any { it },
            shouldShowRationale = permissionChecker.shouldShowRationale(),
        )
      }

  LaunchedEffect(locationViewModel, readOnly) {
    if (readOnly) locationViewModel?.onPermissionSheetDismissed()
    locationViewModel?.effects?.collect { effect ->
      if (readOnly) return@collect
      when (effect) {
        LocationEffect.RequestPermission -> permissionLauncher.launch(LOCATION_PERMISSIONS)
        LocationEffect.OpenSettings ->
            startSettingsOrTellUser(
                context,
                startActivity,
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                ),
                R.string.trip_map_app_settings_unavailable,
            )
        LocationEffect.OpenLocationSettings ->
            startSettingsOrTellUser(
                context,
                startActivity,
                Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS),
                R.string.trip_map_location_settings_unavailable,
            )
      }
    }
  }

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    locationViewModel?.onPermissionChecked(permissionChecker.isGranted())
  }

  TripMapScreen(
      uiState = tripUiState,
      isSharing = locationUiState.isSharing,
      isStartingSharing = locationUiState.isStartingSharing,
      memberLocations = locationUiState.memberLocations,
      staleMemberIds = locationUiState.staleMemberIds,
      myLocation = locationUiState.shownMyLocation,
      locationErrorMessage = locationUiState.errorMessageRes,
      locationErrorActionLabel = locationUiState.errorActionLabelRes,
      onLocationErrorAction = { locationViewModel?.onLocationErrorAction() },
      isOffline = locationUiState.isOffline,
      onRetry = tripMapViewModel::retryTrip,
      onRetryActivities = tripMapViewModel::retryActivities,
      onRetryPhotos = tripMapViewModel::retryPhotos,
      onPhotoMarkerClick = tripMapViewModel::selectPhotoGroup,
      onPhotoViewerClose = tripMapViewModel::closePhotoViewer,
      onActivityMarkerClick = tripMapViewModel::selectActivity,
      onActivityPopupDismiss = tripMapViewModel::clearActivitySelection,
      onDirectionsClick = { activity -> openDirectionsOrTellUser(context, uriNavigator, activity) },
      currentUserId = currentUserId,
      onTurnOnSharing = { locationViewModel?.onTurnOnSharingClick(permissionChecker.isGranted()) },
      onPauseSharing = { locationViewModel?.stopSharing() },
      modifier = modifier,
      readOnly = readOnly || locationViewModel == null,
  )
  if (!readOnly) {
    LocationPermissionSheet(
        sheet = locationUiState.permissionSheet,
        onContinue = { locationViewModel?.onRationaleContinue(permissionChecker.isGranted()) },
        onOpenSettings = { locationViewModel?.onOpenSettings() },
        onDismiss = { locationViewModel?.onPermissionSheetDismissed() },
    )
  }
}

/**
 * Opens a settings screen through [startActivity], or shows [unavailableMessage] in a toast when
 * the device has no screen for [intent], e.g. on a restricted profile or a device without the
 * standard settings app. Without this, the failure would crash the map from its effect collector.
 */
private fun startSettingsOrTellUser(
    context: Context,
    startActivity: (Intent) -> Unit,
    intent: Intent,
    @StringRes unavailableMessage: Int,
) {
  try {
    startActivity(intent)
  } catch (_: ActivityNotFoundException) {
    Toast.makeText(context, unavailableMessage, Toast.LENGTH_LONG).show()
  }
}

// Stacking order of the trip map annotations: Mapbox draws a higher priority in front. Equal
// priorities follow the order in which annotations were added, which changes as members start
// sharing, so each level gets its own value. Live locations stay behind the trip content so that
// they never cover a pin or a photo group (#474). Pins and photo groups are what the user taps,
// while member markers are not clickable, so a member or the user's dot at the same spot is drawn
// behind them and can stay covered until they move away. The user's dot stays in front of the
// members so that the user can spot themselves among them.
private const val MEMBER_LOCATION_PRIORITY = -2L
private const val MY_LOCATION_PRIORITY = -1L
private const val TRIP_CONTENT_PRIORITY = 0L

/**
 * Below this map height, scaled with the font size, the banners take as little room as they can, as
 * in a short map such as in landscape, or with large text.
 */
private val COMPACT_BANNERS_MAP_HEIGHT = 360.dp

/** From this font scale on, the sharing and Route buttons no longer fit next to each other. */
private const val LARGE_FONT_SCALE = 1.3f

/**
 * Renders the trip map with its activity markers and the other members' locations for [uiState],
 * with a chip telling whether the user shares their location and a button, both of which turn
 * sharing on or pause it. The map fills the screen above that button, and stays interactive and
 * visible underneath the loading and error overlays.
 *
 * Selecting an activity or suggestion opens its card between the map and the button, or beside the
 * map in landscape, see [TripMapSheetLayout]. A legend names the two kinds of pins while both are
 * on the map.
 *
 * The banners at the top of the map are measured, and the Mapbox compass and scale bar are placed
 * below them, so that the banners never hide the scale or keep the user from tapping the compass
 * whatever their number, text length or font scale. An ornament that does not fit between the
 * banners and the Mapbox logo or the bottom actions, as in landscape on a small phone, is left out.
 *
 * Member locations are shown whatever the user's own permission or sharing state, since seeing the
 * group does not depend on sharing with it.
 *
 * @param uiState state of the trip shown.
 * @param isSharing whether the user shares their location with the trip.
 * @param isStartingSharing whether sharing is being turned on: the chip says so, the sharing button
 *   shows a progress indicator, and neither can be clicked. Ignored once [isSharing] is true.
 * @param memberLocations locations of the other members currently sharing theirs.
 * @param staleMemberIds identifiers of the members whose location is outdated.
 * @param myLocation the user's own position, shown as a blue dot, or null to hide it. The caller
 *   passes it only while the user shares their location.
 * @param locationErrorMessage message telling why the last location request failed, shown once in a
 *   snackbar, or null if none. The snackbar is dismissed when it becomes null.
 * @param locationErrorActionLabel label of the snackbar action fixing [locationErrorMessage], or
 *   null if it has none.
 * @param onLocationErrorAction called when the user taps the snackbar action.
 * @param isOffline whether member locations cannot be refreshed because the device is offline.
 * @param nowMillis current time, in milliseconds since the epoch, used to tell how old each member
 *   location is. When null, each member marker refreshes its own every second.
 * @param onRetry called when the user asks to load the trip again after an error.
 * @param onRetryActivities called when the user retries loading activities and suggestions.
 * @param onTurnOnSharing called when the user asks to start sharing their location.
 * @param onPauseSharing called when the user asks to stop sharing their location.
 * @param cameraState UI-owned camera interaction state for gestures and pending viewport updates.
 * @param modifier modifier applied to the screen.
 * @param onRetryPhotos called when the user retries loading the trip's photos.
 * @param onPhotoMarkerClick called with the coordinate of the photo group the user tapped. The
 *   viewer shows [TripMapUiState.Loaded.selectedPhotoGroup].
 * @param onPhotoViewerClose called when the user closes the viewer.
 * @param onActivityMarkerClick called with the marker ID of the activity or suggestion the user
 *   tapped. The card shows [TripMapUiState.Loaded.selectedActivity].
 * @param onActivityPopupDismiss called when the user closes the card of the selected activity, or
 *   taps the map outside of any marker.
 * @param onDirectionsClick called with the activity whose Route button was tapped.
 * @param currentUserId the signed-in user, for the viewer's fallback photographer name.
 */
@Composable
fun TripMapScreen(
    uiState: TripMapUiState,
    isSharing: Boolean,
    onRetry: () -> Unit,
    onRetryActivities: () -> Unit,
    onTurnOnSharing: () -> Unit,
    onPauseSharing: () -> Unit,
    modifier: Modifier = Modifier,
    onRetryPhotos: () -> Unit = {},
    onPhotoMarkerClick: (MapCoordinate) -> Unit = {},
    onPhotoViewerClose: () -> Unit = {},
    onActivityMarkerClick: (String) -> Unit = {},
    onActivityPopupDismiss: () -> Unit = {},
    onDirectionsClick: (TripMarkerUiState) -> Unit = {},
    currentUserId: String? = null,
    readOnly: Boolean = false,
    memberLocations: List<MemberLocation> = emptyList(),
    staleMemberIds: Set<String> = emptySet(),
    myLocation: MemberLocation? = null,
    @StringRes locationErrorMessage: Int? = null,
    @StringRes locationErrorActionLabel: Int? = null,
    onLocationErrorAction: () -> Unit = {},
    isOffline: Boolean = false,
    nowMillis: Long? = null,
    isStartingSharing: Boolean = false,
    cameraState: TripMapCameraState = rememberTripMapCameraState(),
) {
  // Until the trip is loaded the camera keeps its position, so the map stays usable underneath.
  val viewport = (uiState as? TripMapUiState.Loaded)?.viewport ?: TripMapViewport.None
  val mapState = rememberTripMapGesturesState { cameraState.onCameraGesture(viewport) }
  val activityMarkerClickLabel = stringResource(R.string.trip_map_activity_marker_open)
  val members = (uiState as? TripMapUiState.Loaded)?.members.orEmpty()
  val snackbarHostState = remember { SnackbarHostState() }
  val resources = LocalResources.current
  // Saved so that an error already shown is not shown again after a configuration change.
  var shownErrorMessage by rememberSaveable { mutableStateOf<Int?>(null) }
  // The snackbar may outlive the recomposition that showed it.
  val currentOnLocationErrorAction by rememberUpdatedState(onLocationErrorAction)
  LaunchedEffect(locationErrorMessage) {
    if (locationErrorMessage == null) {
      shownErrorMessage = null
      snackbarHostState.currentSnackbarData?.dismiss()
    } else if (locationErrorMessage != shownErrorMessage) {
      shownErrorMessage = locationErrorMessage
      // With an action, the snackbar stays until the user answers it.
      val result =
          snackbarHostState.showSnackbar(
              message = resources.getString(locationErrorMessage),
              actionLabel = locationErrorActionLabel?.let(resources::getString),
              withDismissAction = true,
          )
      if (result == SnackbarResult.ActionPerformed) currentOnLocationErrorAction()
    }
  }

  val loaded = uiState as? TripMapUiState.Loaded
  val density = LocalDensity.current
  var bannersHeight by remember { mutableStateOf(0.dp) }
  val ornamentPadding = tripMapOrnamentPadding(bannersHeight)
  var mapHeight by remember { mutableStateOf(0.dp) }
  val mapViewportState =
      rememberTripMapViewportState(
          viewport,
          autoFrame = !cameraState.hasUserMovedCamera,
          topInset =
              with(density) { tripMapCameraTopInset(bannersHeight, mapHeight).toPx() }.toDouble(),
      )
  var logoHeight by remember { mutableStateOf(0.dp) }
  // Mapbox's padding on both sides of its logo.
  val logoAreaHeight = MapboxLogoPadding + logoHeight + MapboxLogoPadding
  var bottomActionsHeight by remember { mutableStateOf(0.dp) }
  // An ornament left out of the map keeps the last height measured, so that it comes back once
  // the map has room for that height.
  var compassHeight by remember { mutableStateOf(0.dp) }
  var scaleBarHeight by remember { mutableStateOf(0.dp) }
  val ornamentFits = { ornamentHeight: Dp ->
    tripMapOrnamentFits(
        padding = ornamentPadding,
        ornamentHeight = ornamentHeight,
        mapHeight = mapHeight,
        logoAreaHeight = logoAreaHeight,
        bottomActionsHeight = bottomActionsHeight,
    )
  }
  var legendHeight by remember { mutableStateOf(0.dp) }
  val markerKinds = loaded?.activityMarkers.orEmpty().map { it.kind }.toSet()
  val showLegend =
      TripMarkerKind.ACTIVITY in markerKinds &&
          TripMarkerKind.SUGGESTION in markerKinds &&
          tripMapLegendFits(
              padding = ornamentPadding,
              ornamentsHeight = maxOf(compassHeight, scaleBarHeight),
              legendHeight = legendHeight,
              mapHeight = mapHeight,
              logoAreaHeight = logoAreaHeight,
              bottomActionsHeight = bottomActionsHeight,
          )
  val selectedPhotoGroup = loaded?.selectedPhotoGroup
  val selectedActivity = loaded?.selectedActivity
  val onRouteClick = selectedActivity?.let { activity -> { onDirectionsClick(activity) } }
  // With large text the two buttons do not fit in one row, so Route scrolls with the card and the
  // sharing button keeps the whole width.
  val routeBesideSharing = readOnly || density.fontScale < LARGE_FONT_SCALE

  // The viewer is drawn over the map instead of replacing it, so the camera is kept when it closes.
  Box(modifier = modifier.fillMaxSize()) {
    TripMapSheetLayout(
        map = {
          MapboxMap(
              modifier =
                  Modifier.fillMaxSize().testTag(C.Tag.trip_map_map).onSizeChanged {
                    mapHeight = with(density) { it.height.toDp() }
                  },
              mapViewportState = mapViewportState,
              mapState = mapState,
              // The banners are drawn over the top of the map, so the compass and scale bar follow
              // their measured height instead of Mapbox's fixed margins, which the banners would
              // cover. They keep their usual sides so that they never collide with each other, and
              // are left out when the map is too short to fit them above the logo and the bottom
              // actions.
              compass = {
                if (ornamentFits(compassHeight)) {
                  Compass(
                      modifier =
                          Modifier.testTag(C.Tag.trip_map_compass).onSizeChanged {
                            compassHeight = with(density) { it.height.toDp() }
                          },
                      contentPadding = ornamentPadding,
                      alignment = Alignment.TopEnd,
                  )
                }
              },
              scaleBar = {
                if (ornamentFits(scaleBarHeight)) {
                  ScaleBar(
                      modifier =
                          Modifier.testTag(C.Tag.trip_map_scale_bar).onSizeChanged {
                            scaleBarHeight = with(density) { it.height.toDp() }
                          },
                      contentPadding = ornamentPadding,
                      alignment = Alignment.TopStart,
                  )
                }
              },
              // Mapbox's terms require the logo, so it stays in its usual corner whatever the size
              // of the map.
              logo = {
                Logo(
                    modifier =
                        Modifier.testTag(C.Tag.trip_map_logo).onSizeChanged {
                          logoHeight = with(density) { it.height.toDp() }
                        },
                    contentPadding = PaddingValues(MapboxLogoPadding),
                )
              },
              attribution = {},
              // Taps on markers are handled by them and never reach the map.
              onMapClickListener = {
                onActivityPopupDismiss()
                false
              },
          ) {
            if (uiState is TripMapUiState.Loaded) {
              uiState.activityMarkers.forEach { marker ->
                key(marker.id) {
                  ViewAnnotation(
                      options =
                          viewAnnotationOptions {
                            geometry(Point.fromLngLat(marker.longitude, marker.latitude))
                            annotationAnchor { anchor(ViewAnnotationAnchor.BOTTOM) }
                            // Pins of nearby activities and suggestions often collide. Mapbox
                            // would hide all but one of them by default.
                            allowOverlap(true)
                            priority(TRIP_CONTENT_PRIORITY)
                          },
                      modifier =
                          Modifier.testTag(TripMarkerTestTags.markerFor(marker.id))
                              .semantics { selected = marker.id == selectedActivity?.id }
                              .clickable(
                                  onClickLabel = activityMarkerClickLabel,
                                  role = Role.Button,
                              ) {
                                onActivityMarkerClick(marker.id)
                              },
                  ) {
                    TripMarkerIcon(
                        label = marker.locationName,
                        kind = marker.kind,
                        isSelected = marker.id == selectedActivity?.id,
                    )
                  }
                }
              }
              uiState.photoMarkers.forEach { marker ->
                key(marker.coordinate) {
                  PhotoMarkerAnnotation(marker = marker, onClick = onPhotoMarkerClick)
                }
              }
            }
            memberLocations.forEach { location ->
              key(location.userId) {
                ViewAnnotation(
                    options =
                        viewAnnotationOptions {
                          geometry(Point.fromLngLat(location.longitude, location.latitude))
                          annotationAnchor { anchor(ViewAnnotationAnchor.BOTTOM) }
                          // Members travel together, so their markers often collide. Mapbox
                          // would hide all but one of them by default.
                          allowOverlap(true)
                          priority(MEMBER_LOCATION_PRIORITY)
                        }
                ) {
                  MemberLocationMarker(
                      location = location,
                      // Until the trip and profiles load, the member is shown with the fallback
                      // name.
                      member =
                          members.getOrElse(location.userId) {
                            memberDisplayInfo(location.userId, null)
                          },
                      // The clock is read inside the marker's content, so each tick redraws the
                      // markers and not the whole screen.
                      nowMillis = nowMillis ?: rememberCurrentTimeMillis(isTicking = true),
                      isStale = location.userId in staleMemberIds,
                  )
                }
              }
            }
            // Its priority draws the dot above the member markers but behind the trip content.
            if (myLocation != null) {
              ViewAnnotation(
                  options =
                      viewAnnotationOptions {
                        geometry(Point.fromLngLat(myLocation.longitude, myLocation.latitude))
                        annotationAnchor { anchor(ViewAnnotationAnchor.CENTER) }
                        // Kept visible next to the members around the user.
                        allowOverlap(true)
                        priority(MY_LOCATION_PRIORITY)
                      }
              ) {
                MyLocationDot()
              }
            }
          }

          // Stacked so that the status overlays never cover the sharing chip. The bottom of the map
          // is left to the Mapbox logo: on a map too short for everything, the last banners are cut
          // instead of covering it.
          Column(
              modifier = Modifier.fillMaxSize().padding(bottom = logoAreaHeight).clipToBounds()
          ) {
            TripMapStatusBanners(
                compact =
                    mapHeight > 0.dp && mapHeight < COMPACT_BANNERS_MAP_HEIGHT * density.fontScale,
                readOnly = readOnly,
                isSharing = isSharing,
                isStartingSharing = isStartingSharing,
                onTurnOnSharing = onTurnOnSharing,
                onPauseSharing = onPauseSharing,
                isOffline = isOffline,
                loaded = loaded,
                modifier =
                    Modifier.onSizeChanged { bannersHeight = with(density) { it.height.toDp() } },
            )
            Box(
                modifier =
                    Modifier.weight(1f)
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                        ),
                contentAlignment = Alignment.Center,
            ) {
              TripStatusOverlay(uiState = uiState, onRetry = onRetry)
              Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                TripMapBottomActions(
                    snackbarHostState = snackbarHostState,
                    showAllLocations =
                        if (cameraState.shouldShowAllLocations(viewport)) {
                          cameraState::showAllLocations
                        } else {
                          null
                        },
                    onRetryActivities =
                        onRetryActivities.takeIf {
                          when (loaded?.activitiesLoadState) {
                            ActivitiesLoadState.ERROR,
                            ActivitiesLoadState.UNAVAILABLE,
                            ActivitiesLoadState.INVALIDATED -> true
                            else -> false
                          }
                        },
                    onRetryPhotos =
                        onRetryPhotos.takeIf { loaded?.photosLoadState == PhotosLoadState.ERROR },
                    modifier =
                        Modifier.align(Alignment.CenterHorizontally).onSizeChanged {
                          bottomActionsHeight = with(density) { it.height.toDp() }
                        },
                )
                if (showLegend) {
                  TripMapLegend(
                      filled = R.string.trip_map_kind_planned,
                      outlined = R.string.trip_map_kind_suggested,
                      modifier =
                          Modifier.align(Alignment.Start)
                              .padding(horizontal = TripMapBannersPadding)
                              .onSizeChanged { legendHeight = with(density) { it.height.toDp() } },
                  )
                }
              }
            }
          }
        },
        stop =
            selectedActivity?.let { activity ->
              {
                TripStopCard(
                    marker = activity,
                    onClose = onActivityPopupDismiss,
                    onRouteClick = onRouteClick.takeUnless { routeBesideSharing },
                )
              }
            },
        actions = {
          TripMapActionBar(
              readOnly = readOnly,
              isSharing = isSharing,
              isStartingSharing = isStartingSharing,
              onTurnOnSharing = onTurnOnSharing,
              onPauseSharing = onPauseSharing,
              onRouteClick = onRouteClick.takeIf { routeBesideSharing },
          )
        },
        modifier = Modifier.fillMaxSize(),
    )
    if (selectedPhotoGroup != null) {
      // Keyed so that another group opens on its newest photo.
      key(selectedPhotoGroup.coordinate) {
        PhotoViewer(
            photos = selectedPhotoGroup.photos,
            photographerNames = loaded.photographerNames,
            onClose = onPhotoViewerClose,
            currentUserId = currentUserId,
            photographerNamesState = loaded.photographerNamesState,
        )
      }
    }
  }
}

/** A clickable photo group hanging below its coordinate. */
@Composable
private fun PhotoMarkerAnnotation(marker: PhotoMarkerUiState, onClick: (MapCoordinate) -> Unit) {
  val description =
      pluralStringResource(
          R.plurals.trip_map_photo_marker_description,
          marker.photoCount,
          marker.photoCount,
      )
  val clickLabel = stringResource(R.string.trip_map_photo_marker_open)
  val gapPx = with(LocalDensity.current) { PhotoMarkerGap.toPx().toDouble() }
  ViewAnnotation(
      options =
          viewAnnotationOptions {
            geometry(Point.fromLngLat(marker.coordinate.longitude, marker.coordinate.latitude))
            // Pins and member avatars hang above their point, so a photo group hanging below its
            // own does not cover them when taken at the same place. The gap keeps their bounds
            // from touching. Mapbox's positive offsets point up.
            annotationAnchor {
              anchor(ViewAnnotationAnchor.TOP)
              offsetY(-gapPx)
            }
            // Groups taken close to each other, or where a member stands, still collide. Mapbox
            // would hide them by default.
            allowOverlap(true)
            priority(TRIP_CONTENT_PRIORITY)
          },
      modifier =
          Modifier.testTag(photoMarkerTag(marker.coordinate))
              .semantics { contentDescription = description }
              .clickable(onClickLabel = clickLabel, role = Role.Button) {
                onClick(marker.coordinate)
              },
  ) {
    PhotoMarkerIcon(photoCount = marker.photoCount)
  }
}

private val PhotoMarkerGap = 4.dp
