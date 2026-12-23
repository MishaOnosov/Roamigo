// Author : Constantin Dunoyer de Segonzac
// Co-author : ChatGPT-Codex
// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui.trip

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.withResumed
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.destination.DestinationRepository
import com.swent.roamigo.model.location.LocationRepository
import com.swent.roamigo.model.photo.PhotoRepository
import com.swent.roamigo.model.place.PlacePhotoRepository
import com.swent.roamigo.model.sync.TripSyncRepository
import com.swent.roamigo.model.toLocalDate
import com.swent.roamigo.model.trip.ActivityType
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.activity.ActivityRepository
import com.swent.roamigo.model.trip.defaultActivityDay
import com.swent.roamigo.model.trip.isOrganizer
import com.swent.roamigo.model.trip.voting.VoteRepository
import com.swent.roamigo.model.users.UserRepository
import com.swent.roamigo.model.weather.WeatherRepository
import com.swent.roamigo.ui.map.TripMapRoute
import com.swent.roamigo.ui.photos.PhotosRoute
import com.swent.roamigo.ui.photos.rememberPhotoUri
import com.swent.roamigo.ui.trip.activity.ActivityFormTrip
import com.swent.roamigo.ui.trip.components.AddToTripSheet
import com.swent.roamigo.ui.trip.components.PrivateTripScreen
import com.swent.roamigo.ui.trip.details.TripDetailsRoute
import com.swent.roamigo.ui.trip.itinerary.ActivityRemovalViewModel
import com.swent.roamigo.ui.trip.options.LeaveTripHost
import com.swent.roamigo.ui.trip.options.LeaveTripViewModel
import com.swent.roamigo.ui.trip.options.TripOptionsSheet
import java.io.File
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.delay

/**
 * Coordinates a single trip: the selected section, the state its sections share, and the actions
 * that leave the trip. [rememberTripSharedState] loads the trip, [rememberTripLocationSharing] runs
 * the location sharing, and [TripSectionHost] shows the selected section.
 *
 * @param tripSyncRepository tells the header whether the trip's offline work is waiting, being sent
 *   or sent; without it the header only follows the connection.
 * @param openPhotos opens the trip on its photos.
 * @param onEditTrip opens the form that edits the trip; `null` hides it.
 * @param reloadRequested whether the trip was edited and must be read again, after which
 *   [onReloadStarted] is called.
 * @param onTripLeft called once the user left the trip; `null` hides leaving it.
 * @param clock tells today's date, which decides when the trip has ended and becomes read-only.
 */
@Composable
internal fun TripRoute(
    tripId: String,
    fromHistory: Boolean,
    openMap: Boolean,
    authRepository: AuthRepository,
    tripRepository: TripRepository,
    activityRepository: ActivityRepository,
    userRepository: UserRepository,
    voteRepository: VoteRepository,
    photoRepository: PhotoRepository,
    connectivityRepository: ConnectivityRepository?,
    locationRepository: LocationRepository?,
    tripSyncRepository: TripSyncRepository? = null,
    weatherRepository: WeatherRepository? = null,
    placePhotoRepository: PlacePhotoRepository? = null,
    destinationRepository: DestinationRepository? = null,
    onBack: () -> Unit,
    onAuthenticationRequired: () -> Unit,
    onOpenVote: (String, Boolean) -> Unit,
    onCreateVote: () -> Unit,
    onCreateActivity: (ActivityFormTrip, LocalDate?) -> Unit,
    onAddPlaces: ((ActivityFormTrip, LocalDate) -> Unit)? = null,
    consumeSuggestionResult: (() -> Boolean)? = null,
    onCreateSuggestion: ((ActivityFormTrip, String) -> Unit)? = null,
    onEditActivity: ((ActivityFormTrip, String) -> Unit)? = null,
    activityRemovals: ActivityRemovalViewModel? = null,
    onMembersClick: () -> Unit,
    onInviteClick: (() -> Unit)? = null,
    onEditTrip: (() -> Unit)? = null,
    reloadRequested: Boolean = false,
    onReloadStarted: () -> Unit = {},
    onTripLeft: (() -> Unit)? = null,
    onTripsClick: () -> Unit,
    onMapClick: () -> Unit,
    onFriendsClick: () -> Unit,
    openPhotos: Boolean = false,
    highlightedVoteId: String? = null,
    onHighlightedVoteVisible: (() -> Unit)? = null,
    clock: Clock = Clock.systemDefaultZone(),
    onVotesTabSelected: () -> Unit = {},
    entryOwner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current),
    photoUri: (File) -> Uri = rememberPhotoUri(),
) {
  val scopeStore =
      viewModel(TripScopeStore::class, entryOwner, factory = TripScopeStore.factory(authRepository))
  val session by scopeStore.session.collectAsStateWithLifecycle()
  val currentUserId = authRepository.getCurrentUser()?.uid
  if (currentUserId == null) {
    LaunchedEffect(Unit) { onAuthenticationRequired() }
    return
  }
  if (session.userId != currentUserId) return
  val tripDataOwner = scopeStore.ownerFor(tripId, entryOwner)
  val removalOwner = activityRemovals?.accountId?.collectAsStateWithLifecycle()?.value
  val scopedRemovals = activityRemovals.takeIf { removalOwner == currentUserId }
  var tab by
      key(tripDataOwner.saveKey) {
        rememberSaveable {
          mutableStateOf(
              when {
                highlightedVoteId != null -> TripSection.Votes
                openMap -> TripSection.Map
                openPhotos -> TripSection.Photos
                else -> TripSection.Detail
              }
          )
        }
      }

  // Shared state: the trip every section shows, and whether its actions are open.
  val shared =
      rememberTripSharedState(
          tripId = tripId,
          currentUserId = currentUserId,
          fromHistory = fromHistory,
          owner = tripDataOwner,
          tripRepository = tripRepository,
          activityRepository = activityRepository,
          userRepository = userRepository,
          photoRepository = photoRepository,
          connectivityRepository = connectivityRepository,
          tripSyncRepository = tripSyncRepository,
          clock = clock,
      )
  val loaded = shared.loaded
  val header = shared.header
  val readOnly = shared.readOnly
  val sharing =
      rememberTripLocationSharing(
          tripId = tripId,
          currentUserId = currentUserId,
          owner = tripDataOwner,
          trip = loaded?.trip,
          readOnly = readOnly,
          mapSelected = tab == TripSection.Map,
          locationRepository = locationRepository,
          connectivity = shared.connectivity,
      )

  LaunchedEffect(reloadRequested, shared.model) {
    if (reloadRequested) {
      shared.model.retryTrip()
      onReloadStarted()
    }
  }

  // Leaving is shown before the private trip screen, because a user whose answer was lost sees
  // the trip as private and must still be able to retry.
  val leaving = rememberLeaveTrip(tripId, tripDataOwner, tripRepository, locationRepository, shared)
  if (onTripLeft != null) LeaveTripHost(leaving, beforeLeaving = sharing.pause, onTripLeft)

  if (shared.isPrivate) {
    BackHandler(onBack = onBack)
    PrivateTripScreen(onBackToTrips = onTripsClick)
    return
  }

  // Actions: each one checks again that the account that opened the trip is still signed in.
  // The map and the photos are opened from the Details tab, so Back returns there first.
  val back = { if (tab.isTab) onBack() else tab = TripSection.Detail }
  BackHandler(onBack = back)
  fun canUseTrip(): Boolean {
    val current = authRepository.getCurrentUser()?.uid
    if (current == null) onAuthenticationRequired()
    return current == currentUserId
  }

  val writableTrip =
      header?.takeUnless { readOnly }?.let { ActivityFormTrip(it.name, it.startDate, it.endDate) }
  val openActivityForm = onCreateActivity.forWritableTrip(writableTrip, ::canUseTrip)
  // The plan adds through the grid of places; the "+" menu keeps the single-activity form.
  val addPlaces = onAddPlaces?.forWritableTrip(writableTrip, ::canUseTrip)
  val addFromPlan: ((LocalDate?) -> Unit)? =
      if (addPlaces == null || writableTrip == null) openActivityForm
      else { day -> addPlaces(day ?: writableTrip.startDate) }
  val (planDay, onPlanDayChange) = key(tripDataOwner.saveKey) { rememberPlanDay() }
  val createVote = onCreateVote.forTripAccount(::canUseTrip)
  val editActivity = onEditActivity?.forWritableTrip(writableTrip, ::canUseTrip)
  var showAdd by key(tripDataOwner.saveKey) { rememberSaveable { mutableStateOf(false) } }
  val openAdd = writableTrip?.takeIf { tab.isTab }?.let { { showAdd = true } }
  val openTab = { section: TripSection -> if (canUseTrip()) tab = section }
  val canSuggest = loaded != null && currentUserId in loaded.trip.memberIds
  val suggestPlace =
      onCreateSuggestion
          ?.takeIf { canSuggest }
          ?.forWritableTrip(writableTrip, ::canUseTrip)
          ?.let { create -> { create(currentUserId) } }
  ShowSuggestionResult(consumeSuggestionResult) { openTab(TripSection.Votes) }

  // The confirmation is drawn over the Plan's own messages, and Undo only lasts a few seconds. It
  // waits until the Plan has told its removal message.
  val removalMessage =
      scopedRemovals?.uiState?.collectAsStateWithLifecycle()?.value?.messageFor(tripId)
  val planTellsRemoval = tab == TripSection.Itinerary && removalMessage != null

  val invite =
      onInviteClick
          ?.takeIf { loaded?.trip?.isOrganizer(currentUserId) == true }
          ?.forTripAccount(::canUseTrip)

  // The options sheet offers what this user may do with the trip as a whole.
  var showOptions by key(tripDataOwner.saveKey) { rememberSaveable { mutableStateOf(false) } }
  val isOrganizer = loaded?.trip?.isOrganizer(currentUserId) == true
  if (showOptions && header != null) {
    TripOptionsSheet(
        tripName = header.name,
        memberCount = header.memberCount,
        onDismiss = { showOptions = false },
        onEdit = onEditTrip?.takeIf { isOrganizer && !readOnly }?.forTripAccount(::canUseTrip),
        onMembers = onMembersClick.forTripAccount(::canUseTrip),
        onLeave =
            onTripLeft
                ?.takeIf { loaded?.trip?.canBeLeftBy(currentUserId) == true }
                ?.let { { leaving.request(header.name) } },
    )
  }

  val photo =
      rememberTripPhoto(
          tripId,
          tripDataOwner,
          loaded?.trip?.destinations?.firstOrNull(),
          destinationRepository,
      )

  // Header, tabs and the selected section.
  TripScreen(
      tripId = tripId,
      photo = photo,
      trip = header,
      selectedTab = tab,
      isSharing = sharing.isSharing,
      syncState = shared.syncState,
      lastConfirmedAt = shared.lastConfirmedAt,
      today = shared.today,
      zone = shared.zone,
      onBack = back,
      onTabSelected = { section ->
        if (canUseTrip()) {
          if (section == TripSection.Votes) onVotesTabSelected()
          tab = section
        }
      },
      onPauseSharing = sharing.pause,
      onMembersClick = onMembersClick.forTripAccount(::canUseTrip),
      onAddClick = openAdd,
      onShareClick = invite?.takeUnless { readOnly },
      onMoreClick = if (header == null) null else ({ showOptions = true }),
      showEndedBanner = readOnly && loaded?.trip != null,
      onRetryStopSharing = sharing.onRetryStop,
      sentConfirmation = shared.sentConfirmation.takeUnless { planTellsRemoval },
      onConfirmationShown = shared.sync::onConfirmationShown,
      onTripsClick = onTripsClick,
      onMapClick = onMapClick,
      onPhotosClick = { openTab(TripSection.Photos) },
      onFriendsClick = onFriendsClick,
  ) {
    TripSectionHost(
        owner = tripDataOwner,
        selected = tab,
        waitingForTrip = highlightedVoteId != null && loaded == null,
        tripError = shared.error,
        onRetryTrip = shared.model::retryTrip,
    ) { section ->
      when (section) {
        TripSection.Detail ->
            TripDetailsRoute(
                tripId = tripId,
                activityObservation = shared.model,
                voteRepository = voteRepository,
                memberCount = header?.memberCount,
                tripError = shared.error?.toTripLoadError(),
                onRetryTrip = shared.model::retryTrip,
                isSharing = sharing.isSharing,
                onMembersClick = onMembersClick.forTripAccount(::canUseTrip),
                onInviteClick = invite,
                onPlacesClick = { openTab(TripSection.Itinerary) },
                onVotesClick = { openTab(TripSection.Votes) },
                onPhotosClick = { openTab(TripSection.Photos) },
                onMapClick = { openTab(TripSection.Map) },
                clock = clock,
            )
        TripSection.Itinerary ->
            TripItinerarySection(
                tripId = tripId,
                shared = shared,
                voteRepository = voteRepository,
                weatherRepository = weatherRepository,
                placePhotoRepository = placePhotoRepository,
                onAddActivity = addFromPlan,
                onSelectedDayChange = onPlanDayChange,
                onOpenActivity = editActivity,
                activityRemovals = scopedRemovals,
                onOpenVotes = { openTab(TripSection.Votes) },
                activityRepository = activityRepository,
                currentUserId = currentUserId,
                onSuggestPlace = suggestPlace,
                onOpenMap = { openTab(TripSection.Map) },
            )
        // Keep the map and its camera state when trip loading changes action availability.
        TripSection.Map ->
            TripMapRoute(
                tripId = tripId,
                locationViewModelFactory = sharing.factory,
                readOnly = readOnly,
                currentUserId = currentUserId,
                sharedTripModel = shared.model,
            )
        TripSection.Votes ->
            TripVotes(
                tripId,
                currentUserId,
                shared.votesReadOnly,
                voteRepository,
                tripRepository,
                shared.model,
                loaded?.memberProfiles,
                ::canUseTrip,
                {
                  hasVoteWriteAccess(
                      shared.model.uiState.value,
                      authRepository,
                      currentUserId,
                      fromHistory,
                      clock,
                  )
                },
                onOpenVote,
                onCreateVote,
                suggestPlace,
                highlightedVoteId,
                onHighlightedVoteVisible,
                clock,
            )
        TripSection.Photos ->
            PhotosRoute(
                photoRepository = photoRepository,
                connectivityRepository = shared.connectivity,
                locationRepository =
                    resolveLocationRepository(locationRepository, LocalContext.current),
                tripId = tripId,
                currentUserId = currentUserId,
                onOpenMap = { openTab(TripSection.Map) },
                memberCount = header?.memberCount,
                photographerNames = loaded?.photographerNames.orEmpty(),
                photographerNamesState = shared.state.photographerNamesState,
                readOnly = readOnly,
                photoUri = photoUri,
            )
      }
    }
  }

  // The add sheet, open only while the trip can change.
  val canInvite = loaded != null && loaded.trip.isOrganizer(currentUserId)
  val dismissAdd = { showAdd = false }
  TripAddSheet(showAdd, writableTrip, dismissAdd) { trip ->
    val suggest = onCreateSuggestion?.takeIf { canSuggest }
    AddToTripSheet(
        onDismiss = dismissAdd,
        onActivity = {
          // The day tapped in the plan, else today or the next free day.
          openActivityForm?.invoke(
              defaultActivityDay(
                  trip.startDate,
                  trip.endDate,
                  LocalDate.now(clock),
                  plannedDays(shared.model.activityState.value, shared.zone),
                  tapped = planDay,
              )
          )
        },
        onSuggestion =
            suggest?.let { create ->
              {
                if (authRepository.getCurrentUser()?.uid == currentUserId)
                    create(trip, currentUserId)
              }
            },
        onVote = createVote,
        tripName = trip.name,
        onInvite = onInviteClick?.takeIf { canInvite },
    )
  }
}

/** The days that already have an accepted activity; empty while the activities are unknown. */
private fun plannedDays(state: TripActivityState, zone: ZoneId): Set<LocalDate> =
    state.snapshot
        ?.activities
        .orEmpty()
        .filter { it.activityType == ActivityType.ACCEPTED }
        .mapNotNull { it.startTime?.toLocalDate(zone) }
        .toSet()

/** The organiser cannot leave the trip, only delete it. */
private fun Trip.canBeLeftBy(userId: String): Boolean = userId in memberIds && ownerId != userId

private fun (() -> Unit).forTripAccount(canUseTrip: () -> Boolean): () -> Unit = {
  if (canUseTrip()) this()
}

private fun <T> ((ActivityFormTrip, T) -> Unit).forWritableTrip(
    trip: ActivityFormTrip?,
    canUseTrip: () -> Boolean,
): ((T) -> Unit)? {
  if (trip == null) return null
  return { input -> if (canUseTrip()) this(trip, input) }
}

/** The photo of where the trip goes, or `null` while unknown or without a source of photos. */
@Composable
private fun rememberTripPhoto(
    tripId: String,
    owner: TripScopeOwner,
    destination: TripLocation?,
    repository: DestinationRepository?,
): DestinationPhoto? {
  if (repository == null) return null
  val model: TripPhotoViewModel =
      viewModel(
          owner,
          key = "trip_photo_$tripId",
          factory = TripPhotoViewModel.factory(repository),
      )
  LaunchedEffect(model, destination) { destination?.let(model::load) }
  val photo by model.photo.collectAsStateWithLifecycle()
  return photo
}

@Composable
private fun rememberLeaveTrip(
    tripId: String,
    owner: TripScopeOwner,
    tripRepository: TripRepository,
    locationRepository: LocationRepository?,
    shared: TripSharedState,
): LeaveTripViewModel {
  val context = LocalContext.current
  return viewModel(
      owner,
      key = "trip_leave_$tripId",
      factory =
          LeaveTripViewModel.factory(tripId, tripRepository, shared.connectivity) {
            resolveLocationRepository(locationRepository, context)
          },
  )
}

@Composable
private fun TripAddSheet(
    visible: Boolean,
    writableTrip: ActivityFormTrip?,
    onDismiss: () -> Unit,
    content: @Composable (ActivityFormTrip) -> Unit,
) {
  if (!visible) return
  if (writableTrip == null) SideEffect(onDismiss) else content(writableTrip)
}

@Composable
private fun ShowSuggestionResult(
    consume: (() -> Boolean)?,
    openVotes: () -> Unit,
) {
  val lifecycle = LocalLifecycleOwner.current.lifecycle
  val latestConsume by rememberUpdatedState(consume)
  val latestOpenVotes by rememberUpdatedState(openVotes)
  if (consume != null) {
    LaunchedEffect(lifecycle) {
      lifecycle.withResumed { if (latestConsume?.invoke() == true) latestOpenVotes() }
    }
  }
}

/** Today's date in [clock]'s time zone, updated when the day changes. */
@Composable
internal fun rememberLocalDate(clock: Clock) =
    produceState(initialValue = LocalDate.now(clock), key1 = clock) {
      while (true) {
        val nextDate = LocalDate.now(clock).plusDays(1).atStartOfDay(clock.zone).toInstant()
        val remainingMillis =
            Duration.between(Instant.now(clock), nextDate).toMillis().coerceAtLeast(1)
        delay(remainingMillis)
        value = LocalDate.now(clock)
      }
    }

/**
 * The day the plan shows, and how to change it. A plan that shows no day yet keeps the last chosen
 * one. It is saved as text, since a day is not a type the saved state can hold.
 */
@Composable
private fun rememberPlanDay(): Pair<LocalDate?, (LocalDate?) -> Unit> {
  var text by rememberSaveable { mutableStateOf<String?>(null) }
  return text?.let(LocalDate::parse) to { day -> day?.let { text = it.toString() } }
}
