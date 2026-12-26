// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.swent.roamigo.model.time.ZonedClock
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.heatmap_country_count
import com.swent.roamigo.shared.resources.ic_map_public
import com.swent.roamigo.shared.resources.trip_map_empty
import com.swent.roamigo.shared.resources.trip_map_load_error
import com.swent.roamigo.shared.resources.trip_map_loading
import com.swent.roamigo.shared.resources.trip_map_retry
import com.swent.roamigo.shared.resources.world_map_list_trips
import com.swent.roamigo.shared.resources.world_map_offline
import com.swent.roamigo.shared.resources.world_map_pair
import com.swent.roamigo.shared.resources.world_map_show_all
import com.swent.roamigo.shared.resources.world_map_title
import com.swent.roamigo.shared.resources.world_map_trips
import com.swent.roamigo.shared.resources.world_map_trips_near
import com.swent.roamigo.shared.resources.world_map_zoom_in
import com.swent.roamigo.ui.components.AppBottomBar
import com.swent.roamigo.ui.components.rememberNotImplementedAction
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.TripBackHandler
import com.swent.roamigo.ui.trip.rememberLocalDate
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** What the frame of the world map tells the map inside it. */
class WorldMapViewState(
    val uiState: TripOverviewMapUiState,
    val today: LocalDate,
    /** Height of the title over the map, which the camera keeps free. */
    val headerHeight: Dp,
    /** Height of what covers the bottom of the map. */
    val bottomCover: Dp,
    /** Increases each time the camera is to frame the trips again. */
    val refit: Int,
    val onSelectTrip: (String) -> Unit,
    val onOpenGroup: (List<String>) -> Unit,
) {
  val camera: WorldCamera
    get() = worldCameraOf(uiState.markers, uiState.selectedTripId, uiState.groupTripIds)
}

/** How the pin of [cluster] is named, and what tapping a pin of several trips does. */
data class WorldPinText(val description: String, val clickLabel: String?)

@Composable
fun worldPinText(cluster: PinCluster, today: LocalDate): WorldPinText {
  val marker = cluster.markers.first()
  val count = cluster.markers.size
  val status = tripStatusText(marker, today)
  val name =
      if (marker.title == marker.locationName) marker.title
      else stringResource(Res.string.world_map_pair, marker.title, marker.locationName)
  return WorldPinText(
      description =
          when {
            count > 1 ->
                pluralStringResource(
                    Res.plurals.world_map_trips_near,
                    count,
                    count,
                    marker.locationName,
                )
            status == null -> name
            else -> stringResource(Res.string.world_map_pair, name, status)
          },
      clickLabel =
          if (count == 1) null
          else
              stringResource(
                  if (canSeparate(cluster.markers)) Res.string.world_map_zoom_in
                  else Res.string.world_map_list_trips
              ),
  )
}

/**
 * The world map of all trips. In portrait the trips are in a panel that can be dragged up over the
 * map; in landscape they are beside it. The card of the selected trip takes the list's place.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripOverviewMapContent(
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
    map: @Composable (WorldMapViewState) -> Unit,
) {
  // One date for the pins and the cards, refreshed at midnight, so they never disagree.
  val today by rememberLocalDate(clock)
  val selected = uiState.markers.firstOrNull { it.tripId == uiState.selectedTripId }
  // Trips that no zoom level parts are chosen from the list instead of the map.
  val together =
      uiState.markers
          .filter { it.tripId in uiState.groupTripIds }
          .takeIf { it.size > 1 && !canSeparate(it) }
  TripBackHandler(
      enabled = selected != null || uiState.groupTripIds.isNotEmpty(),
      onBack = onCloseTrip,
  )
  Scaffold(
      modifier = modifier,
      bottomBar = {
        AppBottomBar(
            onTripsClick = onTripsClick,
            onMapClick = onMapClick,
            onFriendsClick = onFriendsClick,
            tripsSelected = false,
            mapSelected = true,
        )
      },
  ) { padding ->
    BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
      val card: @Composable (Modifier) -> Unit = { cardModifier ->
        selected?.let {
          SelectedTripCard(
              marker = it,
              photo = uiState.photos[it.tripId],
              today = today,
              onOpenTrip = onOpenTrip,
              onClose = onCloseTrip,
              modifier = cardModifier,
          )
        }
      }
      val list: @Composable (Modifier) -> Unit = { listModifier ->
        if (together == null) {
          TripCards(uiState.markers, uiState.photos, today, onSelectTrip, listModifier)
        } else {
          TripCards(
              markers = together,
              photos = uiState.photos,
              today = today,
              onTripClick = onSelectTrip,
              modifier = listModifier,
              title =
                  pluralStringResource(
                      Res.plurals.world_map_trips_near,
                      together.size,
                      together.size,
                      together.first().locationName,
                  ),
              onShowAll = onShowAll,
          )
        }
      }
      val panelWidth = min(LANDSCAPE_PANEL_WIDTH, maxWidth / 2)
      if (maxWidth > maxHeight) {
        Row(Modifier.fillMaxSize()) {
          WorldMapArea(
              uiState = uiState,
              today = today,
              bottomCover = 0.dp,
              onSelectTrip = onSelectTrip,
              onOpenGroup = onOpenGroup,
              onShowAll = onShowAll,
              onRetry = onRetry,
              map = map,
              modifier = Modifier.weight(1f).fillMaxHeight(),
          )
          if (uiState.markers.isNotEmpty()) {
            Box(Modifier.width(panelWidth).fillMaxHeight().padding(top = Spacing.small)) {
              if (selected != null) card(Modifier.padding(horizontal = Spacing.small))
              else list(Modifier)
            }
          }
        }
      } else {
        val height = maxHeight
        val peek =
            if (selected != null || uiState.markers.isEmpty()) 0.dp
            else min(height * PANEL_PEEK_FRACTION, PANEL_PEEK_MAX)
        val sheetState =
            rememberStandardBottomSheetState(initialValue = SheetValue.PartiallyExpanded)
        // A panel left dragged up would otherwise stay over the chosen trip.
        LaunchedEffect(selected?.tripId) { if (selected != null) sheetState.partialExpand() }
        var cardHeight by remember { mutableStateOf(0.dp) }
        val density = LocalDensity.current
        BottomSheetScaffold(
            scaffoldState = rememberBottomSheetScaffoldState(sheetState),
            sheetPeekHeight = peek,
            sheetContainerColor = MaterialTheme.colorScheme.surface,
            sheetDragHandle = if (peek > 0.dp) ({ BottomSheetDefaults.DragHandle() }) else null,
            sheetContent = {
              if (peek > 0.dp) list(Modifier.heightIn(max = height * PANEL_MAX_FRACTION))
            },
        ) {
          Box(Modifier.fillMaxSize()) {
            WorldMapArea(
                uiState = uiState,
                today = today,
                bottomCover = if (selected != null) cardHeight else peek,
                onSelectTrip = onSelectTrip,
                onOpenGroup = onOpenGroup,
                onShowAll = onShowAll,
                onRetry = onRetry,
                map = map,
                modifier = Modifier.fillMaxSize(),
            )
            card(
                Modifier.align(Alignment.BottomCenter)
                    .heightIn(max = height * CARD_MAX_FRACTION)
                    .onSizeChanged { cardHeight = with(density) { it.height.toDp() } }
                    .padding(horizontal = Spacing.large, vertical = Spacing.small)
            )
          }
        }
      }
    }
  }
}

/** The map with one pin per trip, the title over it and the loading, error and empty states. */
@Composable
private fun WorldMapArea(
    uiState: TripOverviewMapUiState,
    today: LocalDate,
    bottomCover: Dp,
    onSelectTrip: (String) -> Unit,
    onOpenGroup: (List<String>) -> Unit,
    onShowAll: () -> Unit,
    onRetry: () -> Unit,
    map: @Composable (WorldMapViewState) -> Unit,
    modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  var headerHeight by remember { mutableStateOf(0.dp) }
  var refit by rememberSaveable { mutableIntStateOf(0) }
  Box(modifier) {
    map(
        WorldMapViewState(
            uiState = uiState,
            today = today,
            headerHeight = headerHeight,
            bottomCover = bottomCover,
            refit = refit,
            onSelectTrip = onSelectTrip,
            onOpenGroup = {
              // Moves the camera again when the same pin is tapped after panning away.
              refit++
              onOpenGroup(it)
            },
        )
    )

    Row(
        modifier =
            Modifier.align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(TripMapBannersPadding)
                .onSizeChanged { headerHeight = with(density) { it.height.toDp() } },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
      WorldTitle(uiState, Modifier.weight(1f, fill = false))
      if (uiState.markers.isNotEmpty()) {
        Surface(
            shape = CircleShape,
            shadowElevation = Spacing.extraSmall,
            modifier = Modifier.padding(start = Spacing.small),
        ) {
          IconButton(
              onClick = {
                onShowAll()
                refit++
              },
              modifier = Modifier.testTag(WorldMapTestTags.SHOW_ALL),
          ) {
            Icon(
                vectorResource(Res.drawable.ic_map_public),
                stringResource(Res.string.world_map_show_all),
            )
          }
        }
      }
    }

    if (uiState.isLoading || uiState.errorMessage != null || uiState.markers.isEmpty()) {
      MapStatus(uiState, onRetry, Modifier.align(Alignment.Center))
    }
  }
}

/** "Your world", with how many trips and countries it holds. */
@Composable
private fun WorldTitle(uiState: TripOverviewMapUiState, modifier: Modifier = Modifier) {
  Surface(
      modifier = modifier.widthIn(min = TITLE_MIN_WIDTH).testTag(WorldMapTestTags.TITLE),
      shape = MaterialTheme.shapes.medium,
      shadowElevation = Spacing.extraSmall,
  ) {
    Column(Modifier.padding(horizontal = Spacing.screenPadding, vertical = Spacing.small)) {
      Text(
          stringResource(Res.string.world_map_title),
          modifier = Modifier.semantics { heading() },
          style = MaterialTheme.typography.titleMedium,
      )
      val count = uiState.markers.size
      // No counts while they are unknown, rather than "0 trips" during loading or after an error.
      if (count > 0) {
        val trips = pluralStringResource(Res.plurals.world_map_trips, count, count)
        val countries =
            uiState.countryCount?.let {
              pluralStringResource(Res.plurals.heatmap_country_count, it, it)
            }
        Text(
            if (countries == null) trips
            else stringResource(Res.string.world_map_pair, trips, countries),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (uiState.isOffline) {
        Text(
            stringResource(Res.string.world_map_offline),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun MapStatus(
    uiState: TripOverviewMapUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
  Surface(
      modifier = modifier.padding(Spacing.screenPadding),
      shape = MaterialTheme.shapes.medium,
      shadowElevation = Spacing.extraSmall,
  ) {
    // Scrolls, so that Retry stays in reach on a short map with large text.
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(Spacing.large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
      when {
        uiState.isLoading -> {
          CircularProgressIndicator()
          Text(stringResource(Res.string.trip_map_loading), textAlign = TextAlign.Center)
        }
        uiState.errorMessage != null -> {
          Text(
              text = stringResource(Res.string.trip_map_load_error),
              color = MaterialTheme.colorScheme.error,
              textAlign = TextAlign.Center,
          )
          Button(onClick = onRetry) { Text(stringResource(Res.string.trip_map_retry)) }
        }
        else -> Text(stringResource(Res.string.trip_map_empty), textAlign = TextAlign.Center)
      }
    }
  }
}

/** Test tags of the world map. */
object WorldMapTestTags {
  const val TITLE = "world_map_title"
  const val SHOW_ALL = "world_map_show_all"
  const val TRIP_LIST = "world_map_trip_list"
  const val ALL_TRIPS = "world_map_all_trips"
  const val SELECTED_CARD = "world_map_selected_card"
  const val CLOSE = "world_map_close_trip"
  const val OPEN_TRIP = "world_map_open_trip"
}

private val LANDSCAPE_PANEL_WIDTH = 320.dp
private val PANEL_PEEK_MAX = 320.dp
private const val PANEL_PEEK_FRACTION = 0.4f
private const val PANEL_MAX_FRACTION = 0.85f
private const val CARD_MAX_FRACTION = 0.75f
private val PIN_ROOM = 48.dp
private val TITLE_MIN_WIDTH = 200.dp
