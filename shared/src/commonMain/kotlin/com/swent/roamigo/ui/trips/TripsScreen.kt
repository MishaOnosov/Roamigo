// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trips

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.destination.DestinationRepository
import com.swent.roamigo.model.time.ZonedClock
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.users.UserRepository
import com.swent.roamigo.model.weather.WeatherRepository
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.home_auth_lisbon
import com.swent.roamigo.shared.resources.home_ic_add
import com.swent.roamigo.shared.resources.trips_empty
import com.swent.roamigo.shared.resources.trips_empty_title
import com.swent.roamigo.shared.resources.trips_load_error
import com.swent.roamigo.shared.resources.trips_loading
import com.swent.roamigo.shared.resources.trips_new_trip
import com.swent.roamigo.shared.resources.trips_next_up
import com.swent.roamigo.shared.resources.trips_no_other_trips
import com.swent.roamigo.shared.resources.trips_other_trips
import com.swent.roamigo.shared.resources.trips_refresh_error
import com.swent.roamigo.shared.resources.trips_retry
import com.swent.roamigo.ui.components.AppBottomBar
import com.swent.roamigo.ui.components.entrance
import com.swent.roamigo.ui.components.markNotImplemented
import com.swent.roamigo.ui.components.rememberNotImplementedAction
import com.swent.roamigo.ui.trips.components.ExploredWorldCard
import com.swent.roamigo.ui.trips.components.HistoryButton
import com.swent.roamigo.ui.trips.components.JoinTripButton
import com.swent.roamigo.ui.trips.components.MainTripCard
import com.swent.roamigo.ui.trips.components.NextActivityCard
import com.swent.roamigo.ui.trips.components.OtherTripCard
import com.swent.roamigo.ui.trips.components.PhotoTextColor
import com.swent.roamigo.ui.trips.components.SectionTitle
import com.swent.roamigo.ui.trips.components.TripsHeader
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Connects repository-backed trip data to the stateless [TripsScreen].
 *
 * This entry point owns the [TripsViewModel] integration while keeping navigation and user actions
 * delegated to the caller.
 *
 * @param tripRepository the repository providing trips, activities, and trip members.
 * @param userRepository the repository providing the current user and member profiles.
 * @param mainTripImage the optional image displayed for the highlighted trip.
 * @param nextActivityImage the optional image displayed for the next activity.
 * @param onInviteTrip invoked with the highlighted trip's ID when the user selects the invite
 *   action. Shows the "not implemented" feedback when it is not set.
 * @param onJoinClick invoked when the user wants to join a trip with a code. The action is only
 *   shown when it is set.
 * @param onNewTripClick invoked when the user selects the new-trip action.
 * @param onTripsClick invoked when the Trips navigation destination is selected.
 * @param onMapClick invoked when the Map navigation destination is selected.
 * @param onFriendsClick invoked when the Friends navigation destination is selected.
 * @param onProfileClick invoked when the user selects their profile avatar.
 * @param onHistoryClick invoked when the user opens Trip History.
 * @param clock the clock used for time-dependent presentation logic.
 * @param refreshRequested whether a completed creation requires fresh trip data.
 * @param onRefreshConsumed clears the one-time creation result after starting the refresh.
 * @param onOpenTrip opens the selected trip's details.
 * @param onExploredWorldClick opens the map of the visited countries. Its card is only shown when
 *   this is set.
 */
@Composable
fun TripsRoute(
    tripRepository: TripRepository,
    userRepository: UserRepository,
    destinationRepository: DestinationRepository? = null,
    authRepository: AuthRepository? = null,
    weatherRepository: WeatherRepository? = null,
    mainTripImage: (@Composable (Modifier) -> Unit)? = null,
    nextActivityImage: (@Composable (Modifier) -> Unit)? = null,
    onInviteTrip: ((tripId: String) -> Unit)? = null,
    onJoinClick: (() -> Unit)? = null,
    onNewTripClick: () -> Unit = rememberNotImplementedAction(),
    onTripsClick: () -> Unit = {},
    onMapClick: () -> Unit = rememberNotImplementedAction(),
    onFriendsClick: () -> Unit = rememberNotImplementedAction(),
    onProfileClick: () -> Unit = rememberNotImplementedAction(),
    clock: ZonedClock = ZonedClock.systemDefaultZone(),
    refreshRequested: Boolean = false,
    onRefreshConsumed: () -> Unit = {},
    onHistoryClick: () -> Unit = rememberNotImplementedAction(),
    onOpenTrip: (String) -> Unit = {},
    onExploredWorldClick: (() -> Unit)? = null,
) {
  val viewModel: TripsViewModel =
      viewModel(
          factory =
              TripsViewModel.factory(
                  tripRepository = tripRepository,
                  userRepository = userRepository,
                  clock = clock,
                  destinationRepository = destinationRepository,
                  authRepository = authRepository,
                  weatherRepository = weatherRepository,
              )
      )

  // The date, the greeting and the badge belong to a day, so coming back on another day reloads.
  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshIfNewDay() }
  LaunchedEffect(refreshRequested) {
    if (refreshRequested) {
      viewModel.refresh()
      onRefreshConsumed()
    }
  }
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val inviteNotImplemented = rememberNotImplementedAction()
  // Without a handler the action stays the not-implemented one, so its semantics flag is kept.
  val inviteMainTrip: () -> Unit =
      if (onInviteTrip == null) inviteNotImplemented
      else {
        { uiState.mainTrip?.id?.let(onInviteTrip) }
      }

  TripsScreen(
      uiState = uiState,
      mainTripImage = mainTripImage,
      nextActivityImage = nextActivityImage,
      onInviteClick = inviteMainTrip,
      onJoinClick = onJoinClick,
      onNewTripClick = onNewTripClick,
      onTripsClick = onTripsClick,
      onMapClick = onMapClick,
      onFriendsClick = onFriendsClick,
      onProfileClick = onProfileClick,
      onHistoryClick = onHistoryClick,
      onOpenTrip = onOpenTrip,
      onRetryClick = viewModel::refresh,
      onPhotoLoadError = viewModel::onPhotoLoadError,
      onExploredWorldClick = onExploredWorldClick,
  )
}

/**
 * Renders the Trips Home screen from presentation-ready state.
 *
 * The composable performs no repository access or trip-selection logic. Navigation and user actions
 * are exposed through callbacks so they can be handled outside the screen.
 *
 * @param uiState the state rendered by the screen.
 * @param mainTripImage the optional image displayed for the highlighted trip.
 * @param nextActivityImage the optional image displayed for the next activity.
 * @param onInviteClick invoked when the user selects the invite action.
 * @param onJoinClick invoked when the user wants to join a trip with a code, shown when set.
 * @param onNewTripClick invoked when the user selects the new-trip action.
 * @param onTripsClick invoked when the Trips navigation destination is selected.
 * @param onMapClick invoked when the Map navigation destination is selected.
 * @param onFriendsClick invoked when the Friends navigation destination is selected.
 * @param onProfileClick invoked when the user selects their profile avatar.
 * @param onHistoryClick invoked when the user opens Trip History.
 * @param onOpenTrip opens the selected trip's details.
 * @param onExploredWorldClick opens the map of the visited countries. Its card is only shown when
 *   this is set.
 * @param onRetryClick retries loading trips after an error.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripsScreen(
    uiState: TripsUiState,
    mainTripImage: (@Composable (Modifier) -> Unit)? = null,
    nextActivityImage: (@Composable (Modifier) -> Unit)? = null,
    onInviteClick: () -> Unit = rememberNotImplementedAction(),
    onJoinClick: (() -> Unit)? = null,
    onNewTripClick: () -> Unit = rememberNotImplementedAction(),
    onTripsClick: () -> Unit = {},
    onMapClick: () -> Unit = rememberNotImplementedAction(),
    onFriendsClick: () -> Unit = rememberNotImplementedAction(),
    onProfileClick: () -> Unit = rememberNotImplementedAction(),
    onHistoryClick: () -> Unit = rememberNotImplementedAction(),
    onOpenTrip: (String) -> Unit = {},
    onRetryClick: () -> Unit = {},
    onPhotoLoadError: (DestinationPhoto) -> Unit = {},
    onExploredWorldClick: (() -> Unit)? = null,
) {
  val hasTrips = uiState.mainTrip != null || uiState.otherTrips.isNotEmpty()
  // The main trip fills the top of the screen. Without one, a city photo stands in its place.
  val mainTrip = uiState.mainTrip?.takeUnless { uiState.isLoading || uiState.errorMessage != null }
  val photoState = uiState.isLoading || uiState.errorMessage != null || !hasTrips
  val listState = rememberLazyListState()
  val atTop by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
  val photoBehindStatusBar = atTop && (mainTrip != null || photoState)
  if (photoBehindStatusBar) LocalPhotoStatusBar.current.invoke()

  @Composable
  fun Header() {
    TripsHeader(
        greeting = uiState.greeting,
        // The badge on the main trip card already says how far today is from the trip.
        todayLabel =
            uiState.todayLabel
                .takeIf { !uiState.isLoading && uiState.mainTrip?.badge == null }
                .orEmpty(),
        userName = uiState.currentUserName,
        userInitial = uiState.currentUserInitial,
        photoUrl = uiState.currentUserPhotoUrl,
        onProfileClick = onProfileClick,
        onPhoto = mainTrip != null || photoState,
    )
  }

  Scaffold(
      modifier = Modifier.fillMaxSize().semantics { testTag = C.Tag.trips_screen },
      containerColor = MaterialTheme.colorScheme.background,
      // The empty state has its own, larger button.
      floatingActionButton = {
        if (photoState.not() || uiState.isLoading || uiState.errorMessage != null)
            NewTripAction(onNewTripClick)
      },
      bottomBar = {
        AppBottomBar(
            onTripsClick = onTripsClick,
            onMapClick = onMapClick,
            onFriendsClick = onFriendsClick,
        )
      },
  ) { innerPadding ->
    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = { if (!uiState.isLoading && !uiState.isRefreshing) onRetryClick() },
        modifier =
            Modifier.fillMaxSize()
                // The sides too, for a cutout or a navigation bar in landscape.
                .padding(
                    start = innerPadding.calculateStartPadding(LocalLayoutDirection.current),
                    end = innerPadding.calculateEndPadding(LocalLayoutDirection.current),
                    bottom = innerPadding.calculateBottomPadding(),
                ),
    ) {
      LazyColumn(
          state = listState,
          modifier =
              Modifier.fillMaxSize()
                  // Only a photo goes under the status bar.
                  .padding(
                      top =
                          if (mainTrip != null || photoState) 0.dp
                          else innerPadding.calculateTopPadding()
                  )
                  .semantics { testTag = C.Tag.trips_list },
          contentPadding = PaddingValues(bottom = 88.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        if (photoState) {
          item {
            PhotoState(Modifier.fillParentMaxWidth().heightIn(min = fillParentHeight())) {
              Header()
              Spacer(Modifier.weight(1f))
              when {
                uiState.isLoading -> {
                  CircularProgressIndicator(color = PhotoTextColor)
                  Text(stringResource(Res.string.trips_loading), color = PhotoTextColor)
                }
                uiState.errorMessage != null -> {
                  Text(
                      stringResource(uiState.errorMessage.resource),
                      style = MaterialTheme.typography.headlineMedium,
                      color = PhotoTextColor,
                  )
                  PhotoButton(
                      stringResource(Res.string.trips_retry),
                      onRetryClick,
                      Modifier.testTag(C.Tag.trips_retry),
                  )
                  // Joining and the history do not depend on the list that failed to load.
                  TripsActions(onJoinClick = onJoinClick, onHistoryClick = onHistoryClick, true)
                }
                else -> TripsEmptyState(onNewTripClick, onJoinClick, onHistoryClick)
              }
            }
          }
        }

        mainTrip?.let { trip ->
          item {
            Box(Modifier.entrance(0)) {
              MainTripCard(
                  trip = trip,
                  image = mainTripImage,
                  photo = uiState.mainTripPhoto,
                  photoAttempt = uiState.mainTripPhotoAttempt,
                  onPhotoLoadError = onPhotoLoadError,
                  onInviteClick = onInviteClick,
                  onOpenTrip = { onOpenTrip(trip.id) },
                  weather = uiState.mainTripWeather,
                  header = { Header() },
              )
            }
          }
        }

        if (!photoState && mainTrip == null) {
          item { Box(Modifier.padding(horizontal = 20.dp)) { Header() } }
        }

        if (!uiState.isLoading && uiState.errorMessage == null) {
          uiState.refreshError?.let { failure ->
            item {
              TripsRefreshError(
                  message = stringResource(failure.resource),
                  onRetryClick = onRetryClick,
              )
            }
          }

          uiState.nextActivity?.let { activity ->
            item {
              Column(Modifier.padding(horizontal = 20.dp).entrance(1)) {
                SectionTitle(stringResource(Res.string.trips_next_up))

                Spacer(modifier = Modifier.height(12.dp))

                NextActivityCard(
                    activity = activity,
                    image = nextActivityImage,
                )
              }
            }
          }

          if (hasTrips) {
            item {
              Box(Modifier.padding(horizontal = 20.dp)) {
                OtherTripsHeading(onJoinClick = onJoinClick, onHistoryClick = onHistoryClick)
              }
            }
          }
          if (uiState.mainTrip != null && uiState.otherTrips.isEmpty()) {
            item {
              Text(
                  text = stringResource(Res.string.trips_no_other_trips),
                  modifier = Modifier.padding(horizontal = 20.dp),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          itemsIndexed(
              items = uiState.otherTrips,
              key = { _, trip -> trip.id },
          ) { index, trip ->
            Box(Modifier.padding(horizontal = 20.dp).entrance(index + 2)) {
              OtherTripCard(
                  trip,
                  onClick = { onOpenTrip(trip.id) },
              )
            }
          }
          // Someone without any trip has nothing explored yet either: one empty state is enough.
          uiState.exploredWorld
              ?.takeIf { hasTrips || it.completedTripCount > 0 }
              ?.let { explored ->
                if (onExploredWorldClick != null) {
                  item {
                    Box(
                        Modifier.padding(horizontal = 20.dp).entrance(uiState.otherTrips.size + 2)
                    ) {
                      ExploredWorldCard(explored, onClick = onExploredWorldClick)
                    }
                  }
                }
              }
        }
      }
      // Once the photo has scrolled away, the list must not show through the status bar.
      if (!atTop && (mainTrip != null || photoState)) {
        Box(
            Modifier.fillMaxWidth()
                .height(innerPadding.calculateTopPadding())
                .background(MaterialTheme.colorScheme.background)
        )
      }
    }
  }
}

/** A city photo behind what there is to say when no trip can be shown. */
@Composable
private fun PhotoState(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
  Box(modifier) {
    Image(
        painterResource(Res.drawable.home_auth_lisbon),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
    )
    Box(Modifier.matchParentSize().background(tripsPhotoShade))
    Column(
        Modifier.fillMaxWidth()
            .heightIn(min = homeScreenHeightDp().dp * 0.7f)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
  }
}

/** The height a state without a trip takes: most of the screen. */
@Composable private fun fillParentHeight() = homeScreenHeightDp().dp * 0.7f

/** The floating button that starts a new trip, always within reach while the list scrolls. */
@Composable
private fun NewTripAction(onClick: () -> Unit) {
  FloatingActionButton(
      onClick = onClick,
      shape = CircleShape,
      containerColor = MaterialTheme.colorScheme.secondary,
      contentColor = MaterialTheme.colorScheme.onSecondary,
      modifier = Modifier.markNotImplemented(onClick).testTag(C.Tag.trips_new_trip_button),
  ) {
    Icon(
        vectorResource(Res.drawable.home_ic_add),
        contentDescription = stringResource(Res.string.trips_new_trip),
    )
  }
}

@Composable
private fun PhotoButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
  TripsPhotoButton(
      text = text,
      onClick = onClick,
      container = MaterialTheme.colorScheme.secondary,
      content = MaterialTheme.colorScheme.onSecondary,
      modifier = modifier,
  )
}

/** The heading of the secondary trips. The actions move below it when the row is too narrow. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OtherTripsHeading(onJoinClick: (() -> Unit)?, onHistoryClick: () -> Unit) {
  FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      itemVerticalAlignment = Alignment.CenterVertically,
  ) {
    SectionTitle(stringResource(Res.string.trips_other_trips))
    TripsActions(onJoinClick = onJoinClick, onHistoryClick = onHistoryClick)
  }
}

/** Joining someone else's trip, when it is available, and the history of completed trips. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TripsActions(
    onJoinClick: (() -> Unit)?,
    onHistoryClick: () -> Unit,
    onPhoto: Boolean = false,
) {
  // Text buttons take the primary colour, which is too dark to read on a photo.
  Surface(
      color = if (onPhoto) MaterialTheme.colorScheme.surface else Color.Transparent,
      shape = CircleShape,
  ) {
    FlowRow {
      if (onJoinClick != null) JoinTripButton(onClick = onJoinClick)
      HistoryButton(onClick = onHistoryClick)
    }
  }
}

@Composable
private fun TripsEmptyState(
    onNewTripClick: () -> Unit,
    onJoinClick: (() -> Unit)?,
    onHistoryClick: () -> Unit,
) {
  Column(
      modifier = Modifier.fillMaxWidth().semantics { testTag = C.Tag.trips_empty },
      verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
        text = stringResource(Res.string.trips_empty_title),
        style = MaterialTheme.typography.displayMedium,
        color = PhotoTextColor,
    )
    Text(
        text = stringResource(Res.string.trips_empty),
        style = MaterialTheme.typography.bodyLarge,
        color = PhotoTextColor,
    )
    PhotoButton(
        stringResource(Res.string.trips_new_trip),
        onNewTripClick,
        Modifier.markNotImplemented(onNewTripClick).testTag(C.Tag.trips_new_trip_button),
    )
    TripsActions(onJoinClick = onJoinClick, onHistoryClick = onHistoryClick, onPhoto = true)
  }
}

@Composable
private fun TripsRefreshError(message: String, onRetryClick: () -> Unit) {
  Column(
      Modifier.padding(horizontal = 20.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.error,
    )
    OutlinedButton(
        onClick = onRetryClick,
        modifier = Modifier.semantics { testTag = C.Tag.trips_retry },
    ) {
      Text(stringResource(Res.string.trips_retry))
    }
  }
}

private val TripsMessage.resource: StringResource
  get() =
      when (this) {
        TripsMessage.LoadFailed -> Res.string.trips_load_error
        TripsMessage.RefreshFailed -> Res.string.trips_refresh_error
      }
