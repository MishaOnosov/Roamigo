// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.trip

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.connectivity.DefaultConnectivityRepository
import com.swent.roamigo.model.photo.PhotoRepository
import com.swent.roamigo.model.sync.ConnectivityTripSyncRepository
import com.swent.roamigo.model.sync.TripSentWork
import com.swent.roamigo.model.sync.TripSyncRepository
import com.swent.roamigo.model.sync.TripSyncState
import com.swent.roamigo.model.time.ZonedClock
import com.swent.roamigo.model.time.toLocalDate
import com.swent.roamigo.model.toLocalDate
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.activity.ActivityRepository
import com.swent.roamigo.model.trip.isCompletedOn
import com.swent.roamigo.model.trip.isWritableBy
import com.swent.roamigo.model.users.UserRepository
import com.swent.roamigo.ui.map.MemberDisplayInfo
import com.swent.roamigo.ui.map.TripMapUiState
import com.swent.roamigo.ui.map.TripMapViewModel
import kotlin.time.Instant
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** What every section of one trip shares: the trip, its header and whether it can change. */
internal class TripSharedState(
    val model: TripMapViewModel,
    val state: TripMapUiState,
    val lastConfirmedAt: Instant?,
    val syncState: TripSyncState?,
    val sync: TripSyncViewModel,
    val sentConfirmation: TripSentWork?,
    val connectivity: ConnectivityRepository,
    val today: LocalDate,
    val zone: TimeZone,
    val readOnly: Boolean,
    val votesReadOnly: Boolean,
    private val access: TripAccess = TripAccess.UNKNOWN,
) {
  val loaded: TripMapUiState.Loaded?
    get() = state as? TripMapUiState.Loaded

  /** Why the trip could not load; not yet known while a missing trip may still be private. */
  val error: TripMapUiState.Error?
    get() =
        (state as? TripMapUiState.Error)?.takeUnless {
          it.isMissing && access == TripAccess.UNKNOWN
        }

  /** Whether the trip exists but the user is not one of its members. */
  val isPrivate: Boolean
    get() = access == TripAccess.PRIVATE && (state as? TripMapUiState.Error)?.isMissing == true

  val header: TripHeaderUiState? = loaded?.let { it.trip.toHeader(it.members, zone) }
}

private val TripMapUiState.Error.isMissing: Boolean
  get() = notFound && !unavailableOffline

/**
 * Loads trip [tripId] once for all its sections, in [owner], and refreshes it when the device comes
 * back online.
 */
@Composable
internal fun rememberTripSharedState(
    tripId: String,
    currentUserId: String,
    fromHistory: Boolean,
    owner: TripScopeOwner,
    tripRepository: TripRepository,
    activityRepository: ActivityRepository,
    userRepository: UserRepository,
    photoRepository: PhotoRepository,
    connectivityRepository: ConnectivityRepository?,
    tripSyncRepository: TripSyncRepository?,
    clock: ZonedClock,
): TripSharedState {
  val context = LocalContext.current
  val factory =
      remember(tripId, tripRepository, activityRepository, userRepository, photoRepository) {
        TripMapViewModel.factory(
            tripId = tripId,
            tripRepository = tripRepository,
            activityRepository = activityRepository,
            userRepository = userRepository,
            photoRepository = photoRepository,
        )
      }
  val model: TripMapViewModel = viewModel(owner, key = "trip_map_$tripId", factory = factory)
  val state by model.uiState.collectAsStateWithLifecycle()
  val lastConfirmedAt by model.lastConfirmedAt.collectAsStateWithLifecycle()
  val connectivity =
      remember(context, connectivityRepository) {
        connectivityRepository ?: DefaultConnectivityRepository(context)
      }
  val sync: TripSyncViewModel =
      viewModel(
          owner,
          key = "trip_sync_$tripId",
          factory =
              TripSyncViewModel.factory(
                  tripId,
                  tripSyncRepository ?: ConnectivityTripSyncRepository(connectivity),
              ),
      )
  val accessModel: TripAccessViewModel =
      viewModel(
          owner,
          key = "trip_access_$tripId",
          factory = TripAccessViewModel.factory(tripId, tripRepository),
      )
  val access by accessModel.access.collectAsStateWithLifecycle()
  val missing = (state as? TripMapUiState.Error)?.isMissing == true
  LaunchedEffect(accessModel, missing) { accessModel.onTripLoad(notFound = missing) }
  // A collected state keeps its last value until the new flow emits. The key drops it with its
  // trip, account and session, so the previous one's state and confirmation are never shown.
  val syncState = key(owner.saveKey) { sync.syncState.collectAsStateWithLifecycle().value }
  val sentConfirmation =
      key(owner.saveKey) { sync.confirmation.collectAsStateWithLifecycle().value }
  LaunchedEffect(connectivity, model) {
    connectivity.isOnline.drop(1).filter { it }.collect { model.refreshTrip() }
  }
  val today by rememberLocalDate(clock)
  val trip = (state as? TripMapUiState.Loaded)?.trip
  return TripSharedState(
      model = model,
      state = state,
      lastConfirmedAt = lastConfirmedAt,
      syncState = syncState,
      sync = sync,
      sentConfirmation = sentConfirmation,
      connectivity = connectivity,
      today = today,
      zone = clock.zone,
      readOnly = isTripReadOnly(trip, fromHistory, today, clock.zone),
      votesReadOnly = areTripVotesReadOnly(trip, currentUserId, fromHistory, today, clock.zone),
      access = access,
  )
}

/**
 * Whether the trip's actions are closed. They stay closed until the trip has loaded and its end
 * date is known.
 */
internal fun isTripReadOnly(
    trip: Trip?,
    fromHistory: Boolean,
    today: LocalDate,
    zone: TimeZone,
): Boolean = fromHistory || trip?.isCompletedOn(today, zone) != false

/**
 * Whether the votes are closed. Unlike the other actions they are not closed while the trip loads:
 * the votes check write access again before each change.
 */
internal fun areTripVotesReadOnly(
    trip: Trip?,
    userId: String,
    fromHistory: Boolean,
    today: LocalDate,
    zone: TimeZone,
): Boolean = fromHistory || trip?.isWritableBy(userId, today, zone) == false

/** The header of the trip, with its dates in [zone] and each member counted once. */
internal fun Trip.toHeader(members: Map<String, MemberDisplayInfo>, zone: TimeZone) =
    TripHeaderUiState(
        name = name,
        startDate = startDate.toLocalDate(zone),
        endDate = endDate.toLocalDate(zone),
        memberCount = memberIds.distinct().size,
        members = memberIds.distinct().mapNotNull { members[it] },
    )
