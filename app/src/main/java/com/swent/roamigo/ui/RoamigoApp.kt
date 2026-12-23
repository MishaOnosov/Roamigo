// Author : Constantin Dunoyer de Segonzac
// Co-author : ChatGPT-Codex
// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui

import android.content.Intent
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.util.Consumer
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.exceptions.ClearCredentialException
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.swent.roamigo.RoamigoApplication
import com.swent.roamigo.model.authentication.AccountSignOut
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.authentication.AuthRepositoryFirebase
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
import com.swent.roamigo.model.trip.inviting.InvitationLinks
import com.swent.roamigo.model.trip.inviting.TripInvitationService
import com.swent.roamigo.model.trip.voting.VoteRepository
import com.swent.roamigo.model.users.UserRepository
import com.swent.roamigo.model.weather.WeatherRepository
import com.swent.roamigo.ui.components.LocalHasPendingFriendRequests
import com.swent.roamigo.ui.components.LocalOpenHomeTripPhotos
import com.swent.roamigo.ui.components.LocalSharedTripScope
import com.swent.roamigo.ui.friends.PendingFriendRequestsViewModel
import com.swent.roamigo.ui.heatmap.VisitedCountryCounts
import com.swent.roamigo.ui.map.LocationSharingRestoreViewModel
import com.swent.roamigo.ui.navigation.Route
import com.swent.roamigo.ui.navigation.opensPhotos
import com.swent.roamigo.ui.navigation.token
import com.swent.roamigo.ui.navigation.tripId
import com.swent.roamigo.ui.profile.isProfileSigningOut
import com.swent.roamigo.ui.trip.inviting.DirectInvitationSheetRoute
import com.swent.roamigo.ui.trip.inviting.JoinWithCodeDialog
import com.swent.roamigo.ui.trip.itinerary.ActivityRemovalViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * New sign-ins continue through the permissions explainer to trips; existing sessions open trips.
 *
 * Data sources have no placeholder defaults, so the app always shows what its caller wires in:
 * MainActivity passes the production repositories, and tests pass fakes explicitly.
 *
 * @param activityRepository Provides live activity and suggestion updates for the trip map, and
 *   stores the activities created with the activity form.
 * @param voteRepository Shared backend for trip vote discovery, creation, and individual ballots.
 * @param photoRepository Takes trip photos and keeps them until they are uploaded.
 * @param connectivityRepository Tells whether the device is online; the device's own by default.
 * @param tripSyncRepository Tells the trip header how far the trip's offline work has been sent;
 *   without it the header only follows [connectivityRepository].
 * @param invitationService Creates, previews and accepts the links that invite people to a trip.
 * @param tripDeletionService Lets the organiser delete a trip from its Members screen.
 * @param locationRepository Shares the user's location on a trip map, and resumes at startup the
 *   sharing left on by a previous process. It must be the app-wide instance, since sharing must go
 *   through a single instance.
 * @param weatherRepository Forecasts the weather of a trip; the trip screen shows no forecast
 *   without one, so tests that do not care about it never reach the network.
 * @param placePhotoRepository Finds a photo for the place of each activity of the plan; `null`
 *   shows the place icon only, as the tests do.
 * @param popularPlaceRepository Suggests the best-known places of the trip's city when the user
 *   picks the place of an activity; `null` suggests none, as the tests do.
 * @param placeRepository Searches places for activity and suggestion forms; the app-wide instance
 *   of [RoamigoApplication] by default, since Search Box keeps one provider session.
 */
@Composable
fun RoamigoApp(
    voteRepository: VoteRepository,
    friendRepository: FriendRepository,
    tripRepository: TripRepository,
    activityRepository: ActivityRepository,
    suggestionVoteRepository: SuggestionVoteRepository,
    userRepository: UserRepository,
    navController: NavHostController = rememberNavController(),
    authRepository: AuthRepository = remember { AuthRepositoryFirebase() },
    credentialManager: CredentialManager? = null,
    destinationRepository: DestinationRepository,
    photoRepository: PhotoRepository,
    connectivityRepository: ConnectivityRepository? = null,
    tripSyncRepository: TripSyncRepository? = null,
    locationRepository: LocationRepository,
    placeRepository: PlaceRepository? = null,
    placePhotoRepository: PlacePhotoRepository? = null,
    popularPlaceRepository: PopularPlaceRepository? = null,
    weatherRepository: WeatherRepository? = null,
    countryCounts: VisitedCountryCounts,
    invitationService: TripInvitationService,
    tripDeletionService: TripDeletionService,
    notificationRepository: NotificationRepository,
    accountSignOut: AccountSignOut = AccountSignOut.Direct,
) {
  ProvidePendingFriendRequests(authRepository, friendRepository) {
    RoamigoNavigation(
        voteRepository = voteRepository,
        friendRepository = friendRepository,
        tripRepository = tripRepository,
        activityRepository = activityRepository,
        suggestionVoteRepository = suggestionVoteRepository,
        userRepository = userRepository,
        navController = navController,
        authRepository = authRepository,
        credentialManager = credentialManager,
        destinationRepository = destinationRepository,
        photoRepository = photoRepository,
        connectivityRepository = connectivityRepository,
        tripSyncRepository = tripSyncRepository,
        locationRepository = locationRepository,
        placeRepository = placeRepository,
        weatherRepository = weatherRepository,
        placePhotoRepository = placePhotoRepository,
        popularPlaceRepository = popularPlaceRepository,
        countryCounts = countryCounts,
        invitationService = invitationService,
        tripDeletionService = tripDeletionService,
        notificationRepository = notificationRepository,
        accountSignOut = accountSignOut,
    )
  }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun RoamigoNavigation(
    voteRepository: VoteRepository,
    friendRepository: FriendRepository,
    tripRepository: TripRepository,
    activityRepository: ActivityRepository,
    suggestionVoteRepository: SuggestionVoteRepository,
    userRepository: UserRepository,
    navController: NavHostController,
    authRepository: AuthRepository,
    credentialManager: CredentialManager?,
    destinationRepository: DestinationRepository,
    photoRepository: PhotoRepository,
    connectivityRepository: ConnectivityRepository?,
    tripSyncRepository: TripSyncRepository?,
    locationRepository: LocationRepository,
    placeRepository: PlaceRepository?,
    weatherRepository: WeatherRepository?,
    placePhotoRepository: PlacePhotoRepository?,
    popularPlaceRepository: PopularPlaceRepository?,
    countryCounts: VisitedCountryCounts,
    invitationService: TripInvitationService,
    tripDeletionService: TripDeletionService,
    notificationRepository: NotificationRepository,
    accountSignOut: AccountSignOut,
) {
  val context = LocalContext.current
  val manager = credentialManager ?: remember(context) { CredentialManager.create(context) }
  // Restore independently of the start destination, without delaying navigation.
  viewModel<LocationSharingRestoreViewModel>(
      factory =
          LocationSharingRestoreViewModel.factory(
              locationRepository = locationRepository,
              authRepository = authRepository,
          )
  )
  // Keep the Undo window when the user leaves the activity form or the trip screen.
  val activityRemovals: ActivityRemovalViewModel =
      viewModel(factory = ActivityRemovalViewModel.factory(activityRepository, authRepository))
  val scope = rememberCoroutineScope()
  // Profile and the new-intent listener's lookup of Profile's ViewModel share this, so both build
  // that ViewModel the same way.
  val endProfileSession = accountSessionEnd(accountSignOut, authRepository, manager)
  // MainActivity is singleTop, so a link opened while the app is running arrives as a new intent
  // on the same activity. The navigation graph only follows it when it is told about it.
  val hostActivity = LocalActivity.current as? ComponentActivity
  // An invitation opened while signed out, or received while signing out, is kept and followed
  // once the user has signed in. If that sign-out fails, or the process dies during it, Profile
  // settles back in the signed-in state and the invitation opens then, so it never waits for a
  // sign-in that could be by another account. A sign-out can fail after the account was already
  // signed out; the invitation is then dropped rather than kept for whoever signs in next.
  var pendingJoinToken by rememberSaveable { mutableStateOf<String?>(null) }
  DisposableEffect(navController, hostActivity) {
    val listener =
        Consumer<Intent> { intent ->
          // A link from another app comes with FLAG_ACTIVITY_NEW_TASK, and handleDeepLink then
          // rebuilds the back stack. The app is running, so the join screen opens on top instead.
          // The token is not checked here, as for a link that starts the app: the server answers
          // "invalid" for a truncated one, so the user sees the same result either way.
          val link = intent.data
          if (
              link?.scheme.equals(InvitationLinks.SCHEME, ignoreCase = true) &&
                  link?.host.equals(InvitationLinks.HOST, ignoreCase = true)
          ) {
            link
                ?.lastPathSegment
                ?.takeIf { it.isNotBlank() }
                ?.let { token ->
                  // Opening Join over Profile while signing out would stop Profile from reacting
                  // when the sign-out completes, leaving the user signed out on Join.
                  if (
                      isSigningOutFromProfile(
                          navController,
                          authRepository,
                          notificationRepository,
                          locationRepository,
                          endProfileSession,
                      )
                  ) {
                    pendingJoinToken = token
                  } else {
                    navController.navigate(Route.join(token)) { launchSingleTop = true }
                  }
                }
          }
        }
    hostActivity?.addOnNewIntentListener(listener)
    onDispose { hostActivity?.removeOnNewIntentListener(listener) }
  }
  // The trip whose invitation sheet is open, and whether the "join with a code" dialog is.
  var inviteTripId by rememberSaveable { mutableStateOf<String?>(null) }
  var joinCodeOpen by rememberSaveable { mutableStateOf(false) }
  LaunchedEffect(authRepository, userRepository) {
    if (authRepository.getCurrentUser() != null) {
      publishProfileSafely(userRepository)
    }
  }
  // Bottom-bar destinations are defined once so every screen switches tabs the same way.
  val onMapClick: () -> Unit = { navigateRoot(navController, Route.TRIP_OVERVIEW_MAP) }
  val onFriendsClick: () -> Unit = { navigateRoot(navController, Route.FRIENDS) }
  val onTripsClick: () -> Unit = {
    navController.popBackStack(Route.TRIPS, inclusive = false, saveState = true)
  }
  // Kept screens belong to the account that opened them, so signing out drops them.
  DisposableEffect(navController) {
    val listener = NavController.OnDestinationChangedListener { controller, destination, _ ->
      if (destination.route == Route.AUTHENTICATION) {
        controller.clearBackStack(Route.FRIENDS)
        controller.clearBackStack(Route.TRIP_OVERVIEW_MAP)
      }
    }
    navController.addOnDestinationChangedListener(listener)
    onDispose { navController.removeOnDestinationChangedListener(listener) }
  }
  val startDestination =
      remember(authRepository) {
        if (authRepository.getCurrentUser() == null) Route.AUTHENTICATION else Route.TRIPS
      }
  val env =
      NavGraphEnvironment(
          navController = navController,
          context = context,
          voteRepository = voteRepository,
          friendRepository = friendRepository,
          tripRepository = tripRepository,
          activityRepository = activityRepository,
          suggestionVoteRepository = suggestionVoteRepository,
          userRepository = userRepository,
          authRepository = authRepository,
          credentialManager = credentialManager,
          destinationRepository = destinationRepository,
          photoRepository = photoRepository,
          connectivityRepository = connectivityRepository,
          tripSyncRepository = tripSyncRepository,
          locationRepository = locationRepository,
          placeRepository = placeRepository,
          weatherRepository = weatherRepository,
          placePhotoRepository = placePhotoRepository,
          popularPlaceRepository = popularPlaceRepository,
          countryCounts = countryCounts,
          invitationService = invitationService,
          tripDeletionService = tripDeletionService,
          notificationRepository = notificationRepository,
          activityRemovals = activityRemovals,
          endProfileSession = endProfileSession,
          publishProfile = { scope.launch { publishProfileSafely(userRepository) } },
          getPendingJoinToken = { pendingJoinToken },
          setPendingJoinToken = { pendingJoinToken = it },
          openInvitationSheet = { inviteTripId = it },
          openJoinCodeDialog = { joinCodeOpen = true },
          onMapClick = onMapClick,
          onFriendsClick = onFriendsClick,
          onTripsClick = onTripsClick,
      )
  // Leaving Profile while signing out would stop it from reacting when the sign-out completes.
  val openPhotos: () -> Unit = {
    val signingOut =
        isSigningOutFromProfile(
            navController,
            authRepository,
            notificationRepository,
            locationRepository,
            endProfileSession,
        )
    if (!signingOut) openHomeTripPhotos(env)
  }
  CompositionLocalProvider(LocalOpenHomeTripPhotos provides openPhotos) {
    // Lets the trip card grow into the header of the trip it opens.
    SharedTransitionLayout {
      CompositionLocalProvider(LocalSharedTripScope provides this) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            // Between the screens of the bottom bar nothing slides, so the bar stays where it is:
            // the new screen fades in over the old one, which stays opaque underneath.
            enterTransition = {
              if (switchesTabs()) fadeIn(tween(TAB_FADE_MILLIS))
              else fadeIn(tween(280)) + slideInHorizontally(tween(320)) { it / 6 }
            },
            exitTransition = {
              if (switchesTabs()) fadeOut(tween(1, delayMillis = TAB_FADE_MILLIS))
              else fadeOut(tween(200))
            },
            popEnterTransition = {
              // The leaving screen is on top while going back, so it is the one that fades.
              if (switchesTabs()) fadeIn(tween(1))
              else fadeIn(tween(280)) + slideInHorizontally(tween(320)) { -it / 6 }
            },
            popExitTransition = {
              if (switchesTabs()) fadeOut(tween(TAB_FADE_MILLIS))
              else fadeOut(tween(200)) + slideOutHorizontally(tween(260)) { it / 6 }
            },
        ) {
          authGraph(env)
          tripsGraph(env)
          tripDetailsGraph(env)
          voteGraph(env)
          activityFormsGraph(env)
          friendsGraph(env)
          profileGraph(env)
          invitationsGraph(env)
        }
      }
    }
  }
  // After the NavHost, so that it is asked first (the last handler added is).
  IgnoreSystemBackWhileNavigating(navController)
  inviteTripId?.let { tripId ->
    DirectInvitationSheetRoute(
        tripId = tripId,
        service = invitationService,
        friendRepository = friendRepository,
        tripRepository = tripRepository,
        userRepository = userRepository,
        authRepository = authRepository,
        onDismiss = { inviteTripId = null },
    )
  }
  if (joinCodeOpen) {
    JoinWithCodeDialog(
        onSubmit = { token ->
          joinCodeOpen = false
          navController.navigate(Route.join(token))
        },
        onDismiss = { joinCodeOpen = false },
    )
  }
}

/**
 * Ignores the system Back while a screen is still arriving or leaving. The Back buttons already
 * ignore a tap then ([dropUnlessResumed]), but the system Back goes to the NavHost's own handler,
 * which pops again for each press and so could leave two screens at once.
 *
 * The handler is switched by navigation and lifecycle events and not by composition, so it is up to
 * date at the moment of a press even when no frame has been drawn since the last one.
 */
@Composable
private fun IgnoreSystemBackWhileNavigating(navController: NavHostController) {
  val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher ?: return
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(navController, dispatcher, lifecycleOwner) {
    // Added after the NavHost's own handler, so it is asked first (the last one added is).
    val ignoreBack =
        object : OnBackPressedCallback(false) {
          override fun handleOnBackPressed() = Unit
        }
    var watched: NavBackStackEntry? = null
    val resumed = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) ignoreBack.isEnabled = false
    }
    val onDestination = NavController.OnDestinationChangedListener { controller, _, _ ->
      watched?.lifecycle?.removeObserver(resumed)
      // The controller only reports a destination that has an entry on the back stack.
      val entry = controller.currentBackStackEntry!!
      watched = entry
      ignoreBack.isEnabled = entry.lifecycle.currentState != Lifecycle.State.RESUMED
      entry.lifecycle.addObserver(resumed)
    }
    dispatcher.addCallback(lifecycleOwner, ignoreBack)
    navController.addOnDestinationChangedListener(onDestination)
    onDispose {
      navController.removeOnDestinationChangedListener(onDestination)
      watched?.lifecycle?.removeObserver(resumed)
      ignoreBack.remove()
    }
  }
}

/** Signs the account out, then clears its saved credentials, within [accountSignOut]. */
private fun accountSessionEnd(
    accountSignOut: AccountSignOut,
    authRepository: AuthRepository,
    credentialManager: CredentialManager,
): suspend () -> Result<Unit> = {
  accountSignOut.end {
    authRepository.signOut().getOrThrow()
    try {
      credentialManager.clearCredentialState(ClearCredentialStateRequest())
    } catch (e: ClearCredentialException) {
      Log.w("RoamigoApp", "Could not clear credential state", e)
    }
  }
}

/**
 * Whether Profile is on screen with a sign-out in progress or just completed. The state itself is
 * read by [isProfileSigningOut], which owns the coupling to Profile's ViewModel.
 */
private fun isSigningOutFromProfile(
    navController: NavHostController,
    authRepository: AuthRepository,
    notificationRepository: NotificationRepository,
    locationRepository: LocationRepository,
    endSession: suspend () -> Result<Unit>,
): Boolean {
  // NavHost sets the graph first, so an entry is expected; without one, opening Join is safe.
  val entry = navController.currentBackStackEntry ?: return false
  if (entry.destination.route != Route.PROFILE) return false
  return isProfileSigningOut(
      entry,
      authRepository,
      notificationRepository,
      locationRepository,
      endSession,
  )
}

/** Makes the signed-in account's pending request indicator available across app destinations. */
@Composable
private fun ProvidePendingFriendRequests(
    authRepository: AuthRepository,
    friendRepository: FriendRepository,
    content: @Composable () -> Unit,
) {
  val model: PendingFriendRequestsViewModel =
      viewModel(factory = PendingFriendRequestsViewModel.factory(authRepository, friendRepository))
  val hasPendingFriendRequests by model.hasPending.collectAsStateWithLifecycle()
  CompositionLocalProvider(
      LocalHasPendingFriendRequests provides hasPendingFriendRequests,
      content = content,
  )
}

private suspend fun publishProfileSafely(userRepository: UserRepository) {
  try {
    userRepository.publishCurrentUser()
  } catch (error: CancellationException) {
    throw error
  } catch (error: Exception) {
    Log.w("RoamigoApp", "Could not publish user directory profile", error)
  }
}

private const val TAB_FADE_MILLIS = 220

/** Whether this goes from one destination of the bottom bar to another. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.switchesTabs(): Boolean =
    initialState.isBarDestination() && targetState.isBarDestination()

private fun NavBackStackEntry.isBarDestination(): Boolean =
    when (destination.route) {
      Route.TRIPS,
      Route.TRIP_OVERVIEW_MAP,
      Route.FRIENDS -> true
      // The Photos item opens the current trip on its photos.
      Route.TRIP_DETAILS -> opensPhotos()
      else -> false
    }
