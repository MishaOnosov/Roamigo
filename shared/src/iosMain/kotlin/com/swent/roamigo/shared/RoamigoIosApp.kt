// AI assistance was used for implementation support.
package com.swent.roamigo.shared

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
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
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
import com.swent.roamigo.ui.authentication.AuthenticationRoute
import com.swent.roamigo.ui.components.AppBottomBar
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
  private val tripStore = DemoTripStore()
  val authRepository = DemoAuthRepository(initialUser = null)
  val tripRepository = DemoTripRepository(tripStore)
  val activityRepository = DemoActivityRepository(tripStore)
  val userRepository = DemoUserRepository()
  val friendRepository = DemoFriendRepository()
  val notificationRepository = DemoNotificationRepository()
  val destinationRepository = DemoDestinationRepository()
  val weatherRepository = DemoWeatherRepository()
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
      Box(Modifier.statusBarsPadding()) {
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
    composable(IosRoute.NEW_TRIP) {
      Box(Modifier.fillMaxSize()) {
        WhereToNextScreen()
        BackButton(back, Modifier.statusBarsPadding().padding(8.dp), onPhoto = true)
      }
    }

    // Tabs and screens that are not ported yet: replace a placeholder with the real screen here.
    composable(IosRoute.MAP) { TabPlaceholder(navController, IosRoute.MAP) }
    composable(IosRoute.PHOTOS) { TabPlaceholder(navController, IosRoute.PHOTOS) }
    composable(IosRoute.FRIENDS) { TabPlaceholder(navController, IosRoute.FRIENDS) }
    listOf(
            IosRoute.PROFILE,
            IosRoute.TRIP_HISTORY,
            IosRoute.EXPLORED_WORLD,
            IosRoute.TRIP_DETAILS,
            IosRoute.JOIN,
            IosRoute.INVITE,
        )
        .forEach { route -> composable(route) { Placeholder(onBack = back) } }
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
      onOpenTrip = { open(IosRoute.TRIP_DETAILS) },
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
