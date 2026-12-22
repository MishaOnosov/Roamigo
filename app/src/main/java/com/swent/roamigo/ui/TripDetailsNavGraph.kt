// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.swent.roamigo.ui.navigation.Route
import com.swent.roamigo.ui.navigation.activityId
import com.swent.roamigo.ui.navigation.highlightedVoteId
import com.swent.roamigo.ui.navigation.isReadOnly
import com.swent.roamigo.ui.navigation.opensMap
import com.swent.roamigo.ui.navigation.opensPhotos
import com.swent.roamigo.ui.navigation.tripId
import com.swent.roamigo.ui.navigation.voteId
import com.swent.roamigo.ui.trip.TripRoute

/** The trip screen, opened from Trips home or from a vote notification. */
internal fun NavGraphBuilder.tripDetailsGraph(env: NavGraphEnvironment) {
  val navController = env.navController
  @Composable
  fun TripDetailsDestination(
      entry: NavBackStackEntry,
      markHighlightedVoteRead: (() -> Unit)? = null,
  ) {
    val tripId = entry.tripId()
    val fromHistory = entry.isReadOnly()
    val suggestionAuthor by
        entry.savedStateHandle
            .getStateFlow<String?>(SUGGESTION_CREATED_KEY, null)
            .collectAsStateWithLifecycle()
    TripRoute(
        tripId = tripId,
        entryOwner = entry,
        fromHistory = fromHistory,
        openMap = entry.opensMap(),
        openPhotos = entry.opensPhotos(),
        highlightedVoteId = entry.highlightedVoteId(),
        onHighlightedVoteVisible = suggestionAwareVoteRead(entry, markHighlightedVoteRead),
        onVotesTabSelected = {
          if (markHighlightedVoteRead != null) {
            entry.savedStateHandle[SUGGESTION_RETURN_KEY] = false
          }
        },
        authRepository = env.authRepository,
        tripRepository = env.tripRepository,
        activityRepository = env.activityRepository,
        userRepository = env.userRepository,
        voteRepository = env.voteRepository,
        photoRepository = env.photoRepository,
        connectivityRepository = env.connectivityRepository,
        locationRepository = env.locationRepository,
        tripSyncRepository = env.tripSyncRepository,
        weatherRepository = env.weatherRepository,
        placePhotoRepository = env.placePhotoRepository,
        onBack = dropUnlessResumed { navController.leaveTripDetails(entry) },
        onAuthenticationRequired = { redirectToAuthentication(navController) },
        onOpenVote = { voteId, readOnly ->
          navController.navigate(Route.vote(tripId, voteId, readOnly))
        },
        onCreateVote = { navController.navigate(Route.newVote(tripId)) },
        onCreateActivity = { trip, day ->
          navController.openTripForm(entry, Route.newActivity(tripId, trip, day))
        },
        consumeSuggestionResult =
            suggestionAuthor?.let {
              { consumeSuggestionResult(entry, env.authRepository, env.context) }
            },
        onCreateSuggestion = { trip, author ->
          openSuggestionForm(entry, navController, author, trip)
        },
        onEditActivity = { trip, activityId ->
          navController.openTripForm(entry, Route.editActivity(tripId, activityId, trip))
        },
        activityRemovals = env.activityRemovals,
        onMembersClick = { navController.navigate(Route.members(tripId)) },
        onInviteClick = { env.openInvitationSheet(tripId) },
        onTripsClick = env.onTripsClick,
        onMapClick = env.onMapClick,
        onFriendsClick = env.onFriendsClick,
    )
  }
  composable(Route.TRIP_DETAILS) { TripDetailsDestination(it) }
  composable(Route.TRIP_DETAILS_FOR_VOTE) { entry ->
    TripDetailsDestination(
        entry,
        voteNotificationReadAction(
            entry,
            navController,
            env.notificationRepository,
            env.authRepository,
        ),
    )
  }
}

internal fun NavHostController.leaveTripDetails(entry: NavBackStackEntry) {
  if (currentBackStackEntry != entry) return
  if (entry.isReadOnly()) popBackStack() else popBackStack(Route.TRIPS, inclusive = false)
}
