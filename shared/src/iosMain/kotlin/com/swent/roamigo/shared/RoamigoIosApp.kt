// AI assistance was used for implementation support.
package com.swent.roamigo.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.savedstate.read
import com.swent.roamigo.demo.DemoActivityRepository
import com.swent.roamigo.demo.DemoAuthRepository
import com.swent.roamigo.demo.DemoCredential
import com.swent.roamigo.demo.DemoDestinationRepository
import com.swent.roamigo.demo.DemoFriendRepository
import com.swent.roamigo.demo.DemoNotificationRepository
import com.swent.roamigo.demo.DemoTripRepository
import com.swent.roamigo.demo.DemoTripStore
import com.swent.roamigo.demo.DemoUserRepository
import com.swent.roamigo.demo.DemoWeatherRepository
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.home_ios_back
import com.swent.roamigo.shared.resources.home_ios_not_available
import com.swent.roamigo.shared.resources.home_ios_sign_in_notice
import com.swent.roamigo.shared.resources.trips_nav_friends
import com.swent.roamigo.shared.resources.trips_nav_map
import com.swent.roamigo.shared.resources.trips_nav_photos
import com.swent.roamigo.demo.DemoAccountDeletionService
import com.swent.roamigo.demo.DemoConnectivityRepository
import com.swent.roamigo.demo.DemoLocationRepository
import com.swent.roamigo.demo.DemoPhotoRepository
import com.swent.roamigo.ui.friends.FriendsRoute
import com.swent.roamigo.ui.friends.FriendsSearchRoute
import com.swent.roamigo.ui.heatmap.ExploredWorldRoute
import com.swent.roamigo.ui.heatmap.VisitedCountryCounts
import com.swent.roamigo.ui.notifications.NotificationsRoute
import com.swent.roamigo.ui.photos.PhotographerNamesState
import com.swent.roamigo.ui.photos.PhotosRoute
import com.swent.roamigo.ui.profile.DeleteAccountRoute
import com.swent.roamigo.ui.profile.ProfileRoute
import androidx.compose.runtime.produceState
import com.swent.roamigo.demo.DemoVoteRepository
import com.swent.roamigo.ui.trip.creation.CreateTripRoute
import com.swent.roamigo.ui.trip.creation.TripReadyRoute
import com.swent.roamigo.ui.trip.voting.CreateVoteRoute
import com.swent.roamigo.ui.trip.voting.VoteRoute
import com.swent.roamigo.ui.authentication.AuthenticationRoute
import com.swent.roamigo.ui.components.AppBottomBar
import com.swent.roamigo.ui.components.rememberNotImplementedAction
import com.swent.roamigo.ui.components.LocalHasPendingFriendRequests
import com.swent.roamigo.ui.components.LocalOpenHomeTripPhotos
import com.swent.roamigo.ui.permissions.PermissionsScreen
import com.swent.roamigo.ui.trips.TripsRoute
import org.jetbrains.compose.resources.stringResource

/**
 * The in-memory data behind the iOS app, one instance for as long as it is shown. Screens ported
 * later take their repositories from here.
 */
internal class IosDependencies {
  val tripStore = DemoTripStore()
  val authRepository = DemoAuthRepository(initialUser = null)
  val tripRepository = DemoTripRepository(tripStore)
  val activityRepository = DemoActivityRepository(tripStore)
  val userRepository = DemoUserRepository()
  val friendRepository = DemoFriendRepository()
  val notificationRepository = DemoNotificationRepository()
  val destinationRepository = DemoDestinationRepository()
  val weatherRepository = DemoWeatherRepository()
  val locationRepository = DemoLocationRepository()
  val connectivityRepository = DemoConnectivityRepository()
  val photoRepository = DemoPhotoRepository()
  val accountDeletionService = DemoAccountDeletionService()
  val voteRepository = DemoVoteRepository()
  val activityForms by lazy { IosActivityForms(this) }
}

/** The destinations of the iOS app. */
private object IosRoute {
  const val AUTHENTICATION = "authentication"
  const val PERMISSIONS = "permissions"
  const val TRIPS = "trips"
  const val NEW_TRIP = "new_trip"
  const val MAP = "map"
  const val PHOTOS = "photos"
  const val FRIENDS = "friends"
  const val PROFILE = "profile"
  const val TRIP_HISTORY = "trip_history"
  const val EXPLORED_WORLD = "explored_world"
  const val TRIP_DETAILS = "trip_details"
  const val JOIN = "join"
  const val INVITE = "invite"
  const val FRIENDS_SEARCH = "friends_search"
  const val NOTIFICATIONS = "notifications"
  const val DELETE_ACCOUNT = "delete_account"
  const val TRIP = "trip/{tripId}"
  const val TRIP_READY = "trip_ready/{tripId}"
  const val VOTE = "trip/{tripId}/vote/{voteId}"
  const val NEW_VOTE = "trip/{tripId}/new_vote"

  fun trip(tripId: String) = "trip/$tripId"
}

/** The iOS app: its navigation over sample data, starting at sign-in. */
@Composable
internal fun RoamigoIosApp() = RoamigoTheme {
  val dependencies = remember { IosDependencies() }
  val navController = rememberNavController()
  val pendingRequests by
      remember(dependencies) { dependencies.friendRepository.observeIncomingRequests() }
          .collectAsStateWithLifecycle(emptyList())

  CompositionLocalProvider(
      LocalHasPendingFriendRequests provides pendingRequests.isNotEmpty(),
      LocalOpenHomeTripPhotos provides { navController.openTab(IosRoute.PHOTOS) },
  ) {
    IosNavHost(navController, dependencies)
  }
}

@Composable
private fun IosNavHost(navController: NavHostController, dependencies: IosDependencies) {
  val back: () -> Unit = { navController.popBackStack() }
  fun open(route: String): () -> Unit = { navController.navigate(route) { launchSingleTop = true } }

  NavHost(navController, startDestination = IosRoute.AUTHENTICATION) {
    composable(IosRoute.AUTHENTICATION) {
      AuthenticationRoute(
          authRepository = dependencies.authRepository,
          onSignedIn = {
            navController.navigate(IosRoute.PERMISSIONS) {
              popUpTo(IosRoute.AUTHENTICATION) { inclusive = true }
              launchSingleTop = true
            }
          },
          // Google sign-in is not on iOS yet, so the button signs in to the sample account.
          onSignInClick = { viewModel -> viewModel.signIn { DemoCredential() } },
          notice = stringResource(Res.string.home_ios_sign_in_notice),
      )
    }
    composable(IosRoute.PERMISSIONS) {
      Box(Modifier.background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        PermissionsScreen(
            onContinue = {
              navController.navigate(IosRoute.TRIPS) {
                popUpTo(IosRoute.PERMISSIONS) { inclusive = true }
                launchSingleTop = true
              }
            }
        )
      }
    }
    composable(IosRoute.TRIPS) { TripsHome(navController, dependencies) }
    tripScreens(navController, dependencies)
    activityScreens(navController, dependencies)

    // Tabs and screens that are not ported yet: replace a placeholder with the real screen here.
    composable(IosRoute.MAP) { TabPlaceholder(navController, IosRoute.MAP) }
    composable(IosRoute.PHOTOS) { PhotosTab(navController, dependencies) }
    socialScreens(navController, dependencies)
    listOf(
            IosRoute.TRIP_HISTORY,
            IosRoute.JOIN,
            IosRoute.INVITE,
        )
        .forEach { route -> composable(route) { Placeholder(onBack = back) } }
  }
}

/** A trip's page, its votes, and creating a new trip. */
private fun NavGraphBuilder.tripScreens(
    navController: NavHostController,
    dependencies: IosDependencies,
) {
  val back: () -> Unit = { navController.popBackStack() }
  val toTrips: () -> Unit = { navController.popBackStack(IosRoute.TRIPS, inclusive = false) }
  val toSignIn: () -> Unit = {
    navController.navigate(IosRoute.AUTHENTICATION) { popUpTo(IosRoute.TRIPS) { inclusive = true } }
  }
  fun userId() = dependencies.authRepository.getCurrentUser()?.uid.orEmpty()
  val background: @Composable () -> Modifier = {
    Modifier.background(MaterialTheme.colorScheme.background).statusBarsPadding()
  }

  composable(IosRoute.TRIP) { entry ->
    val tripId = entry.arguments?.read { getString("tripId") }.orEmpty()
    // The trip's header is drawn behind the status bar, as on Android.
    Box {
      IosTripPage(
          tripId = tripId,
          dependencies = dependencies,
          onBack = back,
          onTripsClick = toTrips,
          onMapClick = { navController.openTab(IosRoute.MAP) },
          onPhotosClick = { navController.openTab(IosRoute.PHOTOS) },
          onFriendsClick = { navController.openTab(IosRoute.FRIENDS) },
          onOpenVote = { navController.navigate("trip/$tripId/vote/$it") },
          onCreateVote = { navController.navigate("trip/$tripId/new_vote") },
          onOpenForm = { navController.navigate(it) { launchSingleTop = true } },
      )
    }
  }
  composable(IosRoute.VOTE) { entry ->
    Box(background()) {
      VoteRoute(
          voteRepository = dependencies.voteRepository,
          tripId = entry.arguments?.read { getString("tripId") }.orEmpty(),
          voteId = entry.arguments?.read { getString("voteId") }.orEmpty(),
          currentUserId = userId(),
          onBack = back,
          userRepository = dependencies.userRepository,
      )
    }
  }
  composable(IosRoute.NEW_VOTE) { entry ->
    Box(background()) {
      CreateVoteRoute(
          voteRepository = dependencies.voteRepository,
          tripId = entry.arguments?.read { getString("tripId") }.orEmpty(),
          currentUserId = userId(),
          onBack = back,
          onVoteCreated = { back() },
      )
    }
  }
  composable(IosRoute.NEW_TRIP) { entry ->
    CreateTripRoute(
        tripRepository = dependencies.tripRepository,
        destinationRepository = dependencies.destinationRepository,
        friendRepository = dependencies.friendRepository,
        userRepository = dependencies.userRepository,
        currentUserId = userId(),
        savedStateHandle = entry.savedStateHandle,
        onClose = back,
        onSignIn = toSignIn,
        onTripCreated = { tripId, _, _ ->
          navController.navigate("trip_ready/$tripId") { popUpTo(IosRoute.TRIPS) }
        },
    )
  }
  composable(IosRoute.TRIP_READY) { entry ->
    val tripId = entry.arguments?.read { getString("tripId") }.orEmpty()
    val notImplemented = rememberNotImplementedAction()
    val openTrip = {
      navController.navigate(IosRoute.trip(tripId)) { popUpTo(IosRoute.TRIPS) }
    }
    TripReadyRoute(
        tripRepository = dependencies.tripRepository,
        tripId = tripId,
        photo = null,
        onInviteClick = notImplemented,
        onShareLocationClick = notImplemented,
        onOpenItineraryClick = openTrip,
        onBackToTripsClick = toTrips,
        currentUserId = userId(),
        destinationRepository = dependencies.destinationRepository,
    )
  }
}

/** Friends, profile, notifications and the explored world. */
private fun NavGraphBuilder.socialScreens(
    navController: NavHostController,
    dependencies: IosDependencies,
) {
  val back: () -> Unit = { navController.popBackStack() }
  val toTrips: () -> Unit = { navController.popBackStack(IosRoute.TRIPS, inclusive = false) }
  val toSignIn: () -> Unit = {
    navController.navigate(IosRoute.AUTHENTICATION) { popUpTo(IosRoute.TRIPS) { inclusive = true } }
  }
  fun open(route: String): () -> Unit = { navController.navigate(route) { launchSingleTop = true } }
  fun userId() = dependencies.authRepository.getCurrentUser()?.uid.orEmpty()

  composable(IosRoute.FRIENDS) {
    Box(Modifier.background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
      FriendsRoute(
          friendRepository = dependencies.friendRepository,
          userRepository = dependencies.userRepository,
          authRepository = dependencies.authRepository,
          currentUserId = userId(),
          onSessionEnded = toSignIn,
          onTripsClick = toTrips,
          onMapClick = { navController.openTab(IosRoute.MAP) },
          onAddFriendClick = open(IosRoute.FRIENDS_SEARCH),
          tripRepository = dependencies.tripRepository,
      )
    }
  }
  composable(IosRoute.FRIENDS_SEARCH) {
    Box(Modifier.background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
      FriendsSearchRoute(
          userRepository = dependencies.userRepository,
          friendRepository = dependencies.friendRepository,
          authRepository = dependencies.authRepository,
          currentUserId = userId(),
          onBack = back,
          onSessionEnded = toSignIn,
      )
    }
  }
  composable(IosRoute.PROFILE) {
    Box(Modifier.background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
      ProfileRoute(
          authRepository = dependencies.authRepository,
          notificationRepository = dependencies.notificationRepository,
          locationRepository = dependencies.locationRepository,
          onSignedOut = toSignIn,
          onTripsClick = toTrips,
          onFriendsClick = { navController.openTab(IosRoute.FRIENDS) },
          onMapClick = { navController.openTab(IosRoute.MAP) },
          onNotificationsClick = open(IosRoute.NOTIFICATIONS),
          onDeleteAccountClick = open(IosRoute.DELETE_ACCOUNT),
      )
    }
  }
  composable(IosRoute.DELETE_ACCOUNT) {
    Box(Modifier.background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
      DeleteAccountRoute(
          authRepository = dependencies.authRepository,
          deletionService = dependencies.accountDeletionService,
          locationRepository = dependencies.locationRepository,
          connectivityRepository = dependencies.connectivityRepository,
          requestCredential = { DemoCredential() },
          endSession = { dependencies.authRepository.signOut() },
          onBack = back,
          onDeleted = toSignIn,
      )
    }
  }
  composable(IosRoute.NOTIFICATIONS) {
    Box(Modifier.background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
      NotificationsRoute(
          notificationRepository = dependencies.notificationRepository,
          authRepository = dependencies.authRepository,
          currentUserId = userId(),
          onBack = back,
          onSessionEnded = toSignIn,
          // What a notification opens is part of the trip screens, which are not on iOS yet.
          onOpenNotification = { toTrips() },
      )
    }
  }
  composable(IosRoute.EXPLORED_WORLD) {
    Box(Modifier.background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
      ExploredWorldRoute(
          countryCounts = VisitedCountryCounts { mapOf("PT" to 2, "ES" to 1, "FR" to 1) },
          completedTripCount = 4,
          onBackClick = back,
      )
    }
  }
}

/** The photos tab shows the gallery of the next sample trip. */
@Composable
private fun PhotosTab(navController: NavHostController, dependencies: IosDependencies) {
  val tripId by
      produceState<String?>(null) {
        value = dependencies.tripRepository.getTrips().firstOrNull()?.uid
      }
  Scaffold(
      bottomBar = {
        AppBottomBar(
            onTripsClick = { navController.popBackStack(IosRoute.TRIPS, inclusive = false) },
            onMapClick = { navController.openTab(IosRoute.MAP) },
            tripsSelected = false,
            onFriendsClick = { navController.openTab(IosRoute.FRIENDS) },
            photosSelected = true,
        )
      }
  ) { padding ->
    val id = tripId ?: return@Scaffold
    PhotosRoute(
        photoRepository = dependencies.photoRepository,
        connectivityRepository = dependencies.connectivityRepository,
        tripId = id,
        currentUserId = dependencies.authRepository.getCurrentUser()?.uid,
        onOpenMap = { navController.openTab(IosRoute.MAP) },
        photographerNames = emptyMap(),
        photographerNamesState = PhotographerNamesState.LOADED,
        modifier = Modifier.padding(padding),
    )
  }
}

@Composable
private fun TripsHome(navController: NavHostController, dependencies: IosDependencies) {
  fun open(route: String) = navController.navigate(route) { launchSingleTop = true }
  // The demo data lives in memory, so coming back to this screen reads it again.
  var refresh by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { refresh = true }
  TripsRoute(
      tripRepository = dependencies.tripRepository,
      userRepository = dependencies.userRepository,
      destinationRepository = dependencies.destinationRepository,
      authRepository = dependencies.authRepository,
      weatherRepository = dependencies.weatherRepository,
      refreshRequested = refresh,
      onRefreshConsumed = { refresh = false },
      onInviteTrip = { open(IosRoute.INVITE) },
      onJoinClick = { open(IosRoute.JOIN) },
      onNewTripClick = { open(IosRoute.NEW_TRIP) },
      onMapClick = { navController.openTab(IosRoute.MAP) },
      onFriendsClick = { navController.openTab(IosRoute.FRIENDS) },
      onProfileClick = { open(IosRoute.PROFILE) },
      onHistoryClick = { open(IosRoute.TRIP_HISTORY) },
      onOpenTrip = { open(IosRoute.trip(it)) },
      onExploredWorldClick = { open(IosRoute.EXPLORED_WORLD) },
  )
}

/** Opens a tab of the bottom bar above Trips home, so that going back returns there. */
private fun NavHostController.openTab(route: String) {
  navigate(route) {
    popUpTo(IosRoute.TRIPS)
    launchSingleTop = true
  }
}

@Composable
private fun TabPlaceholder(navController: NavHostController, route: String) {
  val title =
      when (route) {
        IosRoute.MAP -> Res.string.trips_nav_map
        IosRoute.PHOTOS -> Res.string.trips_nav_photos
        else -> Res.string.trips_nav_friends
      }
  Scaffold(
      bottomBar = {
        AppBottomBar(
            onTripsClick = { navController.popBackStack(IosRoute.TRIPS, inclusive = false) },
            onMapClick = { navController.openTab(IosRoute.MAP) },
            tripsSelected = false,
            onFriendsClick = { navController.openTab(IosRoute.FRIENDS) },
            friendsSelected = route == IosRoute.FRIENDS,
            mapSelected = route == IosRoute.MAP,
            photosSelected = route == IosRoute.PHOTOS,
        )
      }
  ) { padding ->
    Placeholder(Modifier.padding(padding), title = stringResource(title))
  }
}

/** Says plainly that a screen is not on iOS yet. */
@Composable
private fun Placeholder(
    modifier: Modifier = Modifier,
    title: String? = null,
    onBack: (() -> Unit)? = null,
) {
  Column(
      modifier
          .fillMaxSize()
          .statusBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
      horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    if (title != null) {
      Text(
          title,
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.semantics { heading() },
      )
    }
    Text(
        stringResource(Res.string.home_ios_not_available),
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (onBack != null) BackButton(onBack)
  }
}

@Composable
private fun BackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onPhoto: Boolean = false,
) {
  TextButton(onClick = onClick, modifier = modifier) {
    Text(
        stringResource(Res.string.home_ios_back),
        color = if (onPhoto) Color.White else MaterialTheme.colorScheme.primary,
    )
  }
}
