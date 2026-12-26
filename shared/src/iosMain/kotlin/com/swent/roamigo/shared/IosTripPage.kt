// AI assistance was used for implementation support.
package com.swent.roamigo.shared

import com.swent.roamigo.ui.trip.components.AddToTripSheet
import com.swent.roamigo.model.trip.defaultActivityDay
import com.swent.roamigo.model.trip.ActivityType
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import com.swent.roamigo.device.openDirections
import com.swent.roamigo.model.time.ZonedClock
import com.swent.roamigo.model.toLocalDate
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.TripReadResult
import com.swent.roamigo.model.trip.activity.ActivitySnapshot
import com.swent.roamigo.ui.map.TripMapRoute
import com.swent.roamigo.ui.map.TripMemberProfiles
import com.swent.roamigo.ui.map.memberDisplayInfo
import com.swent.roamigo.ui.trip.TripActivityObservation
import com.swent.roamigo.ui.trip.TripActivityState
import com.swent.roamigo.ui.trip.TripHeaderUiState
import com.swent.roamigo.ui.trip.TripScreen
import com.swent.roamigo.ui.trip.TripSection
import com.swent.roamigo.ui.trip.details.TripDetailsRoute
import com.swent.roamigo.ui.trip.itinerary.ItineraryRoute
import com.swent.roamigo.ui.trip.itinerary.TripLoadError
import com.swent.roamigo.ui.trip.voting.VotesRoute
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/** What the iOS trip page shows, read from the sample repositories. */
private data class IosTripData(
    val trip: Trip? = null,
    val members: TripMemberProfiles? = null,
    val missing: Boolean = false,
)

/** Holds one trip and its activities for the tabs of the iOS trip page. */
private class IosTripModel(tripId: String, private val dependencies: IosDependencies) :
    ViewModel(), TripActivityObservation {
  private val data = MutableStateFlow(IosTripData())
  val uiState: StateFlow<IosTripData> = data.asStateFlow()

  private val activities = MutableStateFlow<TripActivityState>(TripActivityState.Loading)
  override val activityState: StateFlow<TripActivityState> = activities.asStateFlow()

  private val id = tripId

  init {
    viewModelScope.launch {
      // Read again after the trip was edited or its members changed.
      dependencies.tripStore.trips
          .map { trips -> trips.firstOrNull { it.uid == id } }
          .distinctUntilChanged()
          .collectLatest { load() }
    }
    viewModelScope.launch {
      dependencies.activityRepository.observeActivitySnapshots(id).collect { result ->
        val snapshot: ActivitySnapshot? =
            when (result) {
              is TripReadResult.ServerConfirmed -> result.value
              is TripReadResult.Cached -> result.value
              else -> null
            }
        activities.value =
            snapshot?.let { TripActivityState.Current(it) } ?: TripActivityState.Unavailable(null)
      }
    }
  }

  private suspend fun load() {
    val trip = dependencies.tripRepository.getTrip(id)
    if (trip == null) {
      data.value = IosTripData(missing = true)
      return
    }
    val users = dependencies.userRepository.getUsers(trip.memberIds.toSet())
    val profiles =
        trip.memberIds.associateWith { userId ->
          memberDisplayInfo(userId, users.firstOrNull { it.uid == userId })
        }
    data.value = IosTripData(trip, TripMemberProfiles(profiles))
  }

  // The sample activities never fail to load.
  override fun retryActivities() = Unit
}

/**
 * The page of one trip on iOS, with its Details, Plan and Votes tabs and its map. The Android page
 * also syncs offline changes, which iOS does not do yet.
 */
@Composable
internal fun IosTripPage(
    tripId: String,
    dependencies: IosDependencies,
    navController: NavHostController,
    onBack: () -> Unit,
    onTripsClick: () -> Unit,
    onPhotosClick: () -> Unit,
    onFriendsClick: () -> Unit,
    onOpenVote: (String) -> Unit,
    onCreateVote: () -> Unit,
    onOpenForm: (String) -> Unit,
) {
  val model: IosTripModel =
      viewModel(
          key = "trip_$tripId",
          factory = viewModelFactory { initializer { IosTripModel(tripId, dependencies) } },
      )
  val data by model.uiState.collectAsStateWithLifecycle()
  var tab by rememberSaveable { mutableStateOf(TripSection.Detail) }
  val clock = ZonedClock.systemDefaultZone()
  // Sharing stays visible on every tab of the trip, with a way to pause it.
  val isSharing by
      remember(tripId) { dependencies.locationRepository.isSharing(tripId) }
          .collectAsStateWithLifecycle(false)
  val scope = rememberCoroutineScope()
  val today = clock.today()
  val trip = data.trip
  val header =
      trip?.let {
        TripHeaderUiState(
            name = it.name,
            startDate = it.startDate.toLocalDate(clock.zone),
            endDate = it.endDate.toLocalDate(clock.zone),
            memberCount = it.memberIds.size,
            members = data.members?.members?.values?.toList().orEmpty(),
        )
      }
  val ended = header != null && today > header.endDate
  val error = if (data.missing) TripLoadError.NOT_FOUND else null
  val userId = dependencies.authRepository.getCurrentUser()?.uid.orEmpty()
  val actions = rememberIosTripActions(tripId, trip, ended, navController, dependencies)

  // Ended and unknown trips cannot be changed.
  val writable = header?.takeUnless { ended }
  val forms = dependencies.activityForms
  val suggest = writable?.let { { onOpenForm(IosActivityRoute.suggestion(tripId)) } }
  var showAdd by rememberSaveable { mutableStateOf(false) }
  LaunchedEffect(forms.suggestionAdded) {
    if (forms.suggestionAdded) {
      forms.suggestionAdded = false
      tab = TripSection.Votes
    }
  }

  TripScreen(
      tripId = tripId,
      trip = header,
      selectedTab = tab,
      isSharing = isSharing,
      syncState = null,
      lastConfirmedAt = null,
      today = today,
      zone = clock.zone,
      onBack = onBack,
      onTabSelected = { tab = it },
      onPauseSharing = { scope.launch { dependencies.locationRepository.stopSharing(tripId) } },
      onAddClick = writable?.takeIf { tab.isTab }?.let { { showAdd = true } },
      onMembersClick = actions.onMembers,
      onShareClick = actions.onInvite,
      onMoreClick = actions.onMore,
      onTripsClick = onTripsClick,
      onMapClick = { tab = TripSection.Map },
      onPhotosClick = onPhotosClick,
      onFriendsClick = onFriendsClick,
      showEndedBanner = ended,
      sentConfirmation = null,
      onConfirmationShown = {},
  ) {
    when (tab) {
      TripSection.Itinerary ->
          ItineraryRoute(
              tripId = tripId,
              activityObservation = model,
              voteRepository = dependencies.voteRepository,
              tripStartDate = header?.startDate,
              tripEndDate = header?.endDate,
              // As on Android, the plan adds through the grid of places.
              onAddActivity =
                  writable?.let { trip ->
                    { day ->
                      onOpenForm(IosActivityRoute.addPlaces(tripId, day ?: trip.startDate))
                    }
                  },
              onOpenActivity =
                  writable?.let { { id -> onOpenForm(IosActivityRoute.edit(tripId, id)) } },
              activityRemovals = forms.removals,
              activityRepository = dependencies.activityRepository,
              onSuggestPlace = suggest,
              onSortDay =
                  writable?.let { { day -> onOpenForm(IosActivityRoute.sortDay(tripId, day)) } },
              onOpenMap = { tab = TripSection.Map },
              onOpenVotes = { tab = TripSection.Votes },
              tripError = error,
          )
      TripSection.Votes ->
          VotesRoute(
              voteRepository = dependencies.voteRepository,
              tripId = tripId,
              currentUserId = userId,
              onOpenVote = onOpenVote,
              onOpenLiveVote = onOpenVote,
              onCreateVote = onCreateVote,
              readOnly = ended,
              onSuggestPlace = suggest,
              tripRepository = dependencies.tripRepository,
              activityObservation = model,
              members = data.members,
          )
      TripSection.Map ->
          TripMapRoute(
              tripId = tripId,
              currentUserId = userId,
              tripRepository = dependencies.tripRepository,
              activityRepository = dependencies.activityRepository,
              userRepository = dependencies.userRepository,
              photoRepository = dependencies.photoRepository,
              locationRepository = dependencies.locationRepository,
              connectivityRepository = dependencies.connectivityRepository,
              readOnly = ended,
          )
      else ->
          TripDetailsRoute(
              tripId = tripId,
              activityObservation = model,
              voteRepository = dependencies.voteRepository,
              memberCount = header?.memberCount,
              tripError = error,
              onRetryTrip = {},
              isSharing = isSharing,
              onMembersClick = actions.onMembers,
              onInviteClick = actions.onInvite,
              onPlacesClick = { tab = TripSection.Itinerary },
              onVotesClick = { tab = TripSection.Votes },
              onPhotosClick = onPhotosClick,
              onMapClick = { tab = TripSection.Map },
              clock = clock,
              canPlan = !ended,
              onOpenDirections = { openDirections(it.latitude, it.longitude) },
          )
    }
  }

  if (showAdd && writable != null) {
    AddToTripSheet(
        onDismiss = { showAdd = false },
        onActivity = {
          // Today, or the next day with nothing planned.
          val planned =
              (model.activityState.value as? TripActivityState.Current)
                  ?.snapshot
                  ?.activities
                  .orEmpty()
                  .filter { it.activityType == ActivityType.ACCEPTED }
                  .mapNotNull { it.startTime?.toLocalDate(clock.zone) }
                  .toSet()
          val day = defaultActivityDay(writable.startDate, writable.endDate, today, planned)
          onOpenForm(IosActivityRoute.newActivity(tripId, day))
        },
        onSuggestion = suggest,
        onVote = onCreateVote,
        tripName = writable.name,
        onInvite = actions.onInvite,
    )
  }
}
