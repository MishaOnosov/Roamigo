// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.trip_map_kind_planned
import com.swent.roamigo.shared.resources.trip_map_kind_suggested
import com.swent.roamigo.ui.photos.PhotoViewer

/**
 * The heights the frame of the trip map and the map inside it tell each other, so that the map
 * keeps its controls and the pins it frames clear of what is drawn over it.
 */
class TripMapLayoutState {
  /** Height of the banners over the top of the map. */
  var bannersHeight by mutableStateOf(0.dp)
    internal set

  var mapHeight by mutableStateOf(0.dp)
    internal set

  var bottomActionsHeight by mutableStateOf(0.dp)
    internal set

  /** Height the map keeps at its bottom for its provider's logo, set by the map. */
  var logoAreaHeight by mutableStateOf(0.dp)

  /** Height of the controls the map draws below the banners, set by the map. */
  var ornamentsHeight by mutableStateOf(0.dp)
}

/**
 * Everything of the trip map screen but the map itself, which [map] draws with the modifier it is
 * given: the banners, the buttons, the legend, the card of the selected activity, the photo viewer
 * and the location errors. The parameters are those of the trip map screen, with the error texts
 * already resolved.
 */
@Composable
fun TripMapFrame(
    uiState: TripMapUiState,
    viewport: TripMapViewport,
    isSharing: Boolean,
    onRetry: () -> Unit,
    onRetryActivities: () -> Unit,
    onTurnOnSharing: () -> Unit,
    onPauseSharing: () -> Unit,
    cameraState: TripMapCameraState,
    modifier: Modifier = Modifier,
    onRetryPhotos: () -> Unit = {},
    onPhotoViewerClose: () -> Unit = {},
    onActivityPopupDismiss: () -> Unit = {},
    onDirectionsClick: (TripMarkerUiState) -> Unit = {},
    currentUserId: String? = null,
    readOnly: Boolean = false,
    locationErrorMessage: String? = null,
    locationErrorActionLabel: String? = null,
    // What tells one error from another. Unlike the message, it survives a change of language.
    locationErrorKey: String? = locationErrorMessage,
    onLocationErrorAction: () -> Unit = {},
    isOffline: Boolean = false,
    isStartingSharing: Boolean = false,
    map: @Composable (layout: TripMapLayoutState, modifier: Modifier) -> Unit,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  // Saved so that an error already shown is not shown again after a configuration change.
  var shownErrorMessage by rememberSaveable { mutableStateOf<String?>(null) }
  // The snackbar may outlive the recomposition that showed it.
  val currentOnLocationErrorAction by rememberUpdatedState(onLocationErrorAction)
  LaunchedEffect(locationErrorKey, locationErrorMessage == null) {
    if (locationErrorMessage == null) {
      shownErrorMessage = null
      snackbarHostState.currentSnackbarData?.dismiss()
    } else if (locationErrorKey != shownErrorMessage) {
      shownErrorMessage = locationErrorKey
      // With an action, the snackbar stays until the user answers it.
      val result =
          snackbarHostState.showSnackbar(
              message = locationErrorMessage,
              actionLabel = locationErrorActionLabel,
              withDismissAction = true,
          )
      if (result == SnackbarResult.ActionPerformed) currentOnLocationErrorAction()
    }
  }

  val loaded = uiState as? TripMapUiState.Loaded
  val density = LocalDensity.current
  val layout = remember { TripMapLayoutState() }
  var legendHeight by remember { mutableStateOf(0.dp) }
  val markerKinds = loaded?.activityMarkers.orEmpty().map { it.kind }.toSet()
  val showLegend =
      TripMarkerKind.ACTIVITY in markerKinds &&
          TripMarkerKind.SUGGESTION in markerKinds &&
          tripMapLegendFits(
              padding = tripMapOrnamentPadding(layout.bannersHeight),
              ornamentsHeight = layout.ornamentsHeight,
              legendHeight = legendHeight,
              mapHeight = layout.mapHeight,
              logoAreaHeight = layout.logoAreaHeight,
              bottomActionsHeight = layout.bottomActionsHeight,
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
          map(
              layout,
              Modifier.fillMaxSize().testTag(C.Tag.trip_map_map).onSizeChanged {
                layout.mapHeight = with(density) { it.height.toDp() }
              },
          )

          // Stacked so that the status overlays never cover the sharing chip. The bottom of the map
          // is left to the map's logo: on a map too short for everything, the last banners are cut
          // instead of covering it.
          Column(
              modifier =
                  Modifier.fillMaxSize().padding(bottom = layout.logoAreaHeight).clipToBounds()
          ) {
            TripMapStatusBanners(
                compact =
                    layout.mapHeight > 0.dp &&
                        layout.mapHeight < COMPACT_BANNERS_MAP_HEIGHT * density.fontScale,
                readOnly = readOnly,
                isSharing = isSharing,
                isStartingSharing = isStartingSharing,
                onTurnOnSharing = onTurnOnSharing,
                onPauseSharing = onPauseSharing,
                isOffline = isOffline,
                loaded = loaded,
                modifier =
                    Modifier.onSizeChanged {
                      layout.bannersHeight = with(density) { it.height.toDp() }
                    },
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
                          layout.bottomActionsHeight = with(density) { it.height.toDp() }
                        },
                )
                if (showLegend) {
                  TripMapLegend(
                      filled = Res.string.trip_map_kind_planned,
                      outlined = Res.string.trip_map_kind_suggested,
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

/**
 * Below this map height, scaled with the font size, the banners take as little room as they can, as
 * in a short map such as in landscape, or with large text.
 */
private val COMPACT_BANNERS_MAP_HEIGHT = 360.dp

/** From this font scale on, the sharing and Route buttons no longer fit next to each other. */
private const val LARGE_FONT_SCALE = 1.3f
