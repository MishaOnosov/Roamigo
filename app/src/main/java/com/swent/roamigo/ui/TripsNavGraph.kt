// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui

import android.os.Bundle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.swent.roamigo.ui.components.LocalTripVisibilityScope
import com.swent.roamigo.ui.heatmap.ExploredWorldRoute
import com.swent.roamigo.ui.map.TripOverviewMapRoute
import com.swent.roamigo.ui.navigation.Route
import com.swent.roamigo.ui.navigation.tripId
import com.swent.roamigo.ui.trip.creation.CreateTripRoute
import com.swent.roamigo.ui.trip.creation.TripReadyRoute
import com.swent.roamigo.ui.trip.creation.saveTripmates
import com.swent.roamigo.ui.trip.creation.toBundle
import com.swent.roamigo.ui.trip.creation.toDestinationPhoto
import com.swent.roamigo.ui.trip.history.TripHistoryRoute
import com.swent.roamigo.ui.trip.members.TripMembersRoute
import com.swent.roamigo.ui.trips.TripsRoute

/** Trips home, trip creation, history, the world map and the members screen. */
internal fun NavGraphBuilder.tripsGraph(env: NavGraphEnvironment) {
  val navController = env.navController
  composable(Route.TRIPS) { entry ->
    val refreshRequested by
        entry.savedStateHandle.getStateFlow(TRIP_CREATED_KEY, false).collectAsState()
    CompositionLocalProvider(LocalTripVisibilityScope provides this) {
      TripsRoute(
          refreshRequested = refreshRequested,
          onRefreshConsumed = { entry.savedStateHandle[TRIP_CREATED_KEY] = false },
          onMapClick = env.onMapClick,
          tripRepository = env.tripRepository,
          userRepository = env.userRepository,
          destinationRepository = env.destinationRepository,
          authRepository = env.authRepository,
          weatherRepository = env.weatherRepository,
          onInviteTrip = env.openInvitationSheet,
          onJoinClick = { env.openJoinCodeDialog() },
          onNewTripClick = { navController.navigate(Route.NEW_TRIP) },
          onProfileClick = { navController.navigate(Route.PROFILE) },
          onFriendsClick = env.onFriendsClick,
          onHistoryClick = {
            navController.navigate(Route.TRIP_HISTORY) { launchSingleTop = true }
          },
          onOpenTrip = { tripId -> navController.navigate(Route.tripDetails(tripId)) },
          onExploredWorldClick = {
            navController.navigate(Route.EXPLORED_WORLD) { launchSingleTop = true }
          },
      )
    }
  }
  screen(Route.MEMBERS) { entry ->
    val tripId = entry.tripId()
    env.SignedIn { userId ->
      TripMembersRoute(
          tripId = tripId,
          currentUserId = userId,
          tripRepository = env.tripRepository,
          userRepository = env.userRepository,
          invitationService = env.invitationService,
          onBack = dropUnlessResumed { navController.popBackStack() },
          onInviteClick = { env.openInvitationSheet(tripId) },
          // The profile source may not know the signed-in user; their account name does.
          currentUserName = env.authRepository.getCurrentUser()?.displayName,
          deletionService = env.tripDeletionService,
          onTripDeleted = {
            requestTripsRefresh(navController)
            leaveForTrips(navController)
          },
      )
    }
  }
  screen(Route.TRIP_HISTORY) { entry ->
    TripHistoryRoute(
        tripRepository = env.tripRepository,
        countryCounts = env.countryCounts,
        sharedOwner = entry,
        onBackClick = dropUnlessResumed { navController.popBackStack() },
        onMapClick = env.onMapClick,
        onTripsClick = env.onTripsClick,
        onOpenTrip = { tripId ->
          navController.navigate(Route.tripDetails(tripId, readOnly = true))
        },
        onOpenWorldMapClick = {
          navController.navigate(Route.EXPLORED_WORLD) { launchSingleTop = true }
        },
        onFriendsClick = env.onFriendsClick,
    )
  }

  screen(Route.EXPLORED_WORLD) { entry ->
    // Opened from the history it shares the trips loaded there; from Trips home it loads its own.
    val owner =
        remember(entry) {
          navController.previousBackStackEntry?.takeIf {
            it.destination.route == Route.TRIP_HISTORY
          } ?: entry
        }

    ExploredWorldRoute(
        tripRepository = env.tripRepository,
        countryCounts = env.countryCounts,
        sharedOwner = owner,
        onBackClick = dropUnlessResumed { navController.popBackStack() },
    )
  }
  composable(Route.TRIP_READY) { entry ->
    val id = entry.tripId()
    val photo by entry.savedStateHandle.getStateFlow<Bundle?>("ready_photo", null).collectAsState()
    fun openTrip(openMap: Boolean) {
      navController.navigate(Route.tripDetails(id, openMap = openMap)) {
        popUpTo(Route.TRIP_READY) { inclusive = true }
        launchSingleTop = true
      }
    }
    TripReadyRoute(
        tripRepository = env.tripRepository,
        tripId = id,
        photo = remember(photo) { photo?.toDestinationPhoto() },
        onInviteClick = { env.openInvitationSheet(id) },
        onShareLocationClick = { openTrip(openMap = true) },
        onOpenItineraryClick = { openTrip(openMap = false) },
        // Repeated taps must not start another navigation while this screen is leaving.
        onBackToTripsClick = dropUnlessResumed { leaveForTrips(navController) },
        currentUserId = env.authRepository.getCurrentUser()?.uid.orEmpty(),
        destinationRepository = env.destinationRepository,
        invitationService = env.invitationService,
        savedStateHandle = entry.savedStateHandle,
    )
  }
  composable(Route.NEW_TRIP) { entry ->
    CreateTripRoute(
        tripRepository = env.tripRepository,
        destinationRepository = env.destinationRepository,
        friendRepository = env.friendRepository,
        userRepository = env.userRepository,
        currentUserId = env.authRepository.getCurrentUser()?.uid.orEmpty(),
        savedStateHandle = entry.savedStateHandle,
        onClose = dropUnlessResumed { navController.popBackStack() },
        onSignIn = {
          navController.navigate(Route.AUTHENTICATION) {
            popUpTo(Route.TRIPS) { inclusive = true }
            launchSingleTop = true
          }
        },
        onTripCreated = { tripId, photo, tripmates ->
          requestTripsRefresh(navController)
          navController.navigate(Route.tripReady(tripId)) {
            popUpTo(Route.NEW_TRIP) { inclusive = true }
            launchSingleTop = true
          }
          // Saved before the new screen is composed, which then sends the invitations.
          navController.currentBackStackEntry?.savedStateHandle?.let { handle ->
            handle.saveTripmates(tripmates)
            if (photo != null) handle["ready_photo"] = photo.toBundle()
          }
        },
    )
  }

  screen(Route.TRIP_OVERVIEW_MAP) {
    TripOverviewMapRoute(
        tripRepository = env.tripRepository,
        onOpenTrip = { tripId ->
          navController.navigate(Route.tripDetails(tripId, openMap = true))
        },
        onTripsClick = env.onTripsClick,
        onMapClick = {},
        onFriendsClick = env.onFriendsClick,
        destinationRepository = env.destinationRepository,
        connectivityRepository = env.connectivityRepository,
    )
  }
}
