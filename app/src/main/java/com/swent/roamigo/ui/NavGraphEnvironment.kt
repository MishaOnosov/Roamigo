// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.credentials.CredentialManager
import androidx.navigation.NavHostController
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.destination.DestinationRepository
import com.swent.roamigo.model.friends.FriendRepository
import com.swent.roamigo.model.location.LocationRepository
import com.swent.roamigo.model.notification.NotificationRepository
import com.swent.roamigo.model.photo.PhotoRepository
import com.swent.roamigo.model.place.PlacePhotoRepository
import com.swent.roamigo.model.place.PlaceRepository
import com.swent.roamigo.model.place.PopularPlaceRepository
import com.swent.roamigo.model.sync.TripSyncRepository
import com.swent.roamigo.model.trip.TripDeletionService
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.activity.ActivityRepository
import com.swent.roamigo.model.trip.activity.SuggestionVoteRepository
import com.swent.roamigo.model.trip.inviting.TripInvitationService
import com.swent.roamigo.model.trip.voting.VoteRepository
import com.swent.roamigo.model.users.UserRepository
import com.swent.roamigo.model.weather.WeatherRepository
import com.swent.roamigo.ui.heatmap.VisitedCountryCounts
import com.swent.roamigo.ui.navigation.Route
import com.swent.roamigo.ui.trip.itinerary.ActivityRemovalViewModel

/**
 * What the per-feature navigation graphs share: the injected data sources and the app-level state
 * and actions that [RoamigoNavigation] owns (bottom-bar tabs, invitation sheet and dialog, a join
 * token kept across sign-in). Graph builders read it and do not own state of their own.
 */
internal class NavGraphEnvironment(
    val navController: NavHostController,
    val context: Context,
    val voteRepository: VoteRepository,
    val friendRepository: FriendRepository,
    val tripRepository: TripRepository,
    val activityRepository: ActivityRepository,
    val suggestionVoteRepository: SuggestionVoteRepository,
    val userRepository: UserRepository,
    val authRepository: AuthRepository,
    val credentialManager: CredentialManager?,
    val destinationRepository: DestinationRepository,
    val photoRepository: PhotoRepository,
    val connectivityRepository: ConnectivityRepository?,
    val tripSyncRepository: TripSyncRepository?,
    val locationRepository: LocationRepository,
    val placeRepository: PlaceRepository?,
    val weatherRepository: WeatherRepository?,
    val placePhotoRepository: PlacePhotoRepository?,
    val popularPlaceRepository: PopularPlaceRepository?,
    val countryCounts: VisitedCountryCounts,
    val invitationService: TripInvitationService,
    val tripDeletionService: TripDeletionService,
    val notificationRepository: NotificationRepository,
    val activityRemovals: ActivityRemovalViewModel,
    val endProfileSession: suspend () -> Result<Unit>,
    val publishProfile: () -> Unit,
    val getPendingJoinToken: () -> String?,
    val setPendingJoinToken: (String?) -> Unit,
    val openInvitationSheet: (tripId: String) -> Unit,
    val openJoinCodeDialog: () -> Unit,
    val onMapClick: () -> Unit,
    val onFriendsClick: () -> Unit,
    val onTripsClick: () -> Unit,
)

/** The saved-state key that asks Trips home to reload, after a trip was created or joined. */
internal const val TRIP_CREATED_KEY = "trip_created"

/**
 * Shows [content] for the signed-in user, or sends the user to authentication when the session is
 * gone, so routes that need an account do not each repeat the check.
 */
@Composable
internal fun SignedIn(
    authRepository: AuthRepository,
    navController: NavHostController,
    content: @Composable (userId: String) -> Unit,
) {
  val userId = authRepository.getCurrentUser()?.uid
  if (userId == null) {
    LaunchedEffect(Unit) { redirectToAuthentication(navController) }
  } else {
    content(userId)
  }
}

@Composable
internal fun NavGraphEnvironment.SignedIn(content: @Composable (userId: String) -> Unit) =
    SignedIn(authRepository, navController, content)

internal fun redirectToAuthentication(navController: NavHostController) {
  navController.navigate(Route.AUTHENTICATION) {
    popUpTo(navController.graph.id)
    launchSingleTop = true
  }
}

internal fun navigateRoot(navController: NavHostController, route: String) {
  navController.navigate(route) {
    // The screen left behind is kept, so going back to it does not load everything again.
    popUpTo(Route.TRIPS) { saveState = true }
    launchSingleTop = true
    // Only for the fixed destinations of the bar: a saved trip screen may be of another trip.
    restoreState = route == Route.TRIP_OVERVIEW_MAP || route == Route.FRIENDS
  }
  // What was opened on top of a destination is restored with it; the bar leads to the destination.
  navController.popBackStack(route, inclusive = false)
}

internal fun leaveForTrips(navController: NavHostController) {
  if (!navController.popBackStack(Route.TRIPS, inclusive = false)) {
    navController.navigate(Route.TRIPS) {
      popUpTo(navController.graph.id)
      launchSingleTop = true
    }
  }
}

/**
 * Asks Trips home to reload. Trips home is missing from the back stack only when a link was opened
 * while Permissions was still showing; it then loads fresh when it is opened.
 */
internal fun requestTripsRefresh(navController: NavHostController) {
  try {
    navController.getBackStackEntry(Route.TRIPS).savedStateHandle[TRIP_CREATED_KEY] = true
  } catch (_: IllegalArgumentException) {
    // Trips home is not on the back stack.
  }
}
