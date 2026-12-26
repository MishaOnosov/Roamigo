// AI assistance was used for implementation support.
// Trip management and social flows of the iOS app: history, explored world, members, trip options,
// invitations and joining.
package com.swent.roamigo.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.savedstate.read
import com.swent.roamigo.demo.DemoInvitationService
import com.swent.roamigo.demo.DemoStoreTripDeletionService
import com.swent.roamigo.demo.DemoTripStore
import com.swent.roamigo.demo.addPastTrips
import com.swent.roamigo.model.country.VisitedCountryRepository
import com.swent.roamigo.model.notification.Notification
import com.swent.roamigo.model.notification.NotificationEvent
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.isOrganizer
import com.swent.roamigo.ui.heatmap.ExploredWorldRoute
import com.swent.roamigo.ui.heatmap.VisitedCountryCounts
import com.swent.roamigo.ui.trip.history.TripHistoryRoute
import com.swent.roamigo.ui.trip.inviting.DirectInvitationSheetRoute
import com.swent.roamigo.ui.trip.inviting.IncomingInvitationsRoute
import com.swent.roamigo.ui.trip.inviting.JoinTripRoute
import com.swent.roamigo.ui.trip.inviting.JoinWithCodeDialog
import com.swent.roamigo.ui.trip.members.TripMembersRoute
import com.swent.roamigo.ui.trip.options.EditTripRoute
import com.swent.roamigo.ui.trip.options.LeaveTripHost
import com.swent.roamigo.ui.trip.options.LeaveTripViewModel
import com.swent.roamigo.ui.trip.options.TripOptionsSheet
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/** The services behind these flows, and the invitation sheet and dialog shown over any screen. */
internal class IosManage(store: DemoTripStore) {
  init {
    store.addPastTrips()
  }

  val invitationService = DemoInvitationService(store)
  val deletionService = DemoStoreTripDeletionService(store)

  /** The trip whose invitation sheet is open. */
  var inviteTripId by mutableStateOf<String?>(null)
  var joinCodeOpen by mutableStateOf(false)
}

internal object ManageRoute {
  const val HISTORY = "trip_history"
  const val EXPLORED_WORLD = "explored_world"
  const val INCOMING_INVITATIONS = "incoming_invitations"
  const val JOIN = "join/{token}"
  const val MEMBERS = "trip/{tripId}/members"
  const val EDIT_TRIP = "trip/{tripId}/edit"

  fun join(token: String) = "join/$token"
}

/** Opens the invitations received, from Profile or from a notification. */
internal fun NavHostController.openIncomingInvitations() {
  navigate(ManageRoute.INCOMING_INVITATIONS) { launchSingleTop = true }
}

/** What tapping a notification opens. */
@Composable
internal fun rememberIosNotificationOpener(
    navController: NavHostController,
    dependencies: IosDependencies,
): (Notification) -> Unit {
  val scope = rememberCoroutineScope()
  return { notification ->
    when (val event = notification.event) {
      is NotificationEvent.TripVoteCreated -> {
        // Started at once, because leaving the inbox cancels the scope.
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
          dependencies.notificationRepository.markAsRead(notification.uid)
        }
        navController.navigate("trip/${event.tripId}/vote/${event.voteId}")
      }
      is NotificationEvent.TripInvitationReceived -> navController.openIncomingInvitations()
    }
  }
}

/** The history, the explored world, joining, the invitations received, members and editing. */
internal fun NavGraphBuilder.manageScreens(
    navController: NavHostController,
    dependencies: IosDependencies,
) {
  val manage = dependencies.manage
  val back: () -> Unit = { navController.popBackStack() }
  val toTrips: () -> Unit = { navController.popBackStack("trips", inclusive = false) }
  val toSignIn: () -> Unit = {
    navController.navigate("authentication") { popUpTo("trips") { inclusive = true } }
  }
  fun userId() = dependencies.authRepository.getCurrentUser()?.uid.orEmpty()
  val countries =
      VisitedCountryCounts {
        VisitedCountryRepository(dependencies.tripRepository, { it.countryCode }).visitCounts()
      }
  val background: @Composable () -> Modifier = {
    Modifier.background(MaterialTheme.colorScheme.background).statusBarsPadding()
  }
  fun openTrip(tripId: String) {
    navController.navigate("trip/$tripId") {
      popUpTo("trips")
      launchSingleTop = true
    }
  }

  composable(ManageRoute.HISTORY) { entry ->
    Box(background()) {
      TripHistoryRoute(
          tripRepository = dependencies.tripRepository,
          countryCounts = countries,
          sharedOwner = entry,
          onBackClick = back,
          onTripsClick = toTrips,
          onMapClick = { navController.navigate("map") { popUpTo("trips") } },
          // A trip that is over opens read-only, as its dates say.
          onOpenTrip = { navController.navigate("trip/$it") },
          onOpenWorldMapClick = {
            navController.navigate(ManageRoute.EXPLORED_WORLD) { launchSingleTop = true }
          },
          onFriendsClick = { navController.navigate("friends") { popUpTo("trips") } },
      )
    }
  }
  composable(ManageRoute.EXPLORED_WORLD) { entry ->
    // Opened from the history it shares the trips loaded there; from Trips home it loads its own.
    val owner =
        remember(entry) {
          navController.previousBackStackEntry?.takeIf {
            it.destination.route == ManageRoute.HISTORY
          } ?: entry
        }
    Box(background()) {
      ExploredWorldRoute(
          tripRepository = dependencies.tripRepository,
          countryCounts = countries,
          sharedOwner = owner,
          onBackClick = back,
      )
    }
  }
  composable(ManageRoute.JOIN) { entry ->
    JoinTripRoute(
        token = entry.arguments?.read { getString("token") }.orEmpty(),
        service = manage.invitationService,
        onJoined = ::openTrip,
        onClose = back,
    )
  }
  composable(ManageRoute.INCOMING_INVITATIONS) {
    IncomingInvitationsRoute(
        service = manage.invitationService,
        authRepository = dependencies.authRepository,
        currentUserId = userId(),
        onBack = back,
        onSessionEnded = toSignIn,
        onAccepted = ::openTrip,
    )
  }
  composable(ManageRoute.MEMBERS) { entry ->
    val tripId = entry.arguments?.read { getString("tripId") }.orEmpty()
    Box(background()) {
      TripMembersRoute(
          tripId = tripId,
          currentUserId = userId(),
          tripRepository = dependencies.tripRepository,
          userRepository = dependencies.userRepository,
          invitationService = manage.invitationService,
          onBack = back,
          onInviteClick = { manage.inviteTripId = tripId },
          currentUserName = dependencies.authRepository.getCurrentUser()?.displayName,
          deletionService = manage.deletionService,
          onTripDeleted = toTrips,
      )
    }
  }
  composable(ManageRoute.EDIT_TRIP) { entry ->
    Box(background()) {
      EditTripRoute(
          tripId = entry.arguments?.read { getString("tripId") }.orEmpty(),
          currentUserId = userId(),
          tripRepository = dependencies.tripRepository,
          destinationRepository = dependencies.destinationRepository,
          connectivityRepository = dependencies.connectivityRepository,
          deletionService = manage.deletionService,
          onClose = back,
          onSaved = back,
          onTripDeleted = toTrips,
      )
    }
  }
}

/** The invitation sheet and the code dialog, which can open over more than one screen. */
@Composable
internal fun IosInvitationOverlays(
    navController: NavHostController,
    dependencies: IosDependencies,
) {
  val manage = dependencies.manage
  manage.inviteTripId?.let { tripId ->
    DirectInvitationSheetRoute(
        tripId = tripId,
        service = manage.invitationService,
        friendRepository = dependencies.friendRepository,
        tripRepository = dependencies.tripRepository,
        userRepository = dependencies.userRepository,
        authRepository = dependencies.authRepository,
        onDismiss = { manage.inviteTripId = null },
    )
  }
  if (manage.joinCodeOpen) {
    JoinWithCodeDialog(
        onSubmit = { token ->
          manage.joinCodeOpen = false
          navController.navigate(ManageRoute.join(token))
        },
        onDismiss = { manage.joinCodeOpen = false },
    )
  }
}

/** What the buttons of a trip's header do; a null one is not offered. */
internal class IosTripActions(
    val onMembers: () -> Unit,
    val onMore: (() -> Unit)?,
    val onInvite: (() -> Unit)?,
)

/** The actions on [trip] as a whole, with the options sheet and leaving that they open. */
@Composable
internal fun rememberIosTripActions(
    tripId: String,
    trip: Trip?,
    ended: Boolean,
    navController: NavHostController,
    dependencies: IosDependencies,
): IosTripActions {
  val userId = dependencies.authRepository.getCurrentUser()?.uid.orEmpty()
  val isOrganizer = trip?.isOrganizer(userId) == true
  val openMembers: () -> Unit = { navController.navigate("trip/$tripId/members") }
  val leaving: LeaveTripViewModel =
      viewModel(
          key = "trip_leave_$tripId",
          factory =
              LeaveTripViewModel.factory(
                  tripId,
                  dependencies.tripRepository,
                  dependencies.connectivityRepository,
              ) {
                dependencies.locationRepository
              },
      )
  val scope = rememberCoroutineScope()
  val stopSharing: () -> Unit = {
    scope.launch { dependencies.locationRepository.stopSharing(tripId) }
  }
  LeaveTripHost(leaving, beforeLeaving = stopSharing) {
    navController.popBackStack("trips", inclusive = false)
  }
  var showOptions by rememberSaveable(tripId) { mutableStateOf(false) }
  if (showOptions && trip != null) {
    TripOptionsSheet(
        tripName = trip.name,
        memberCount = trip.memberIds.size,
        onDismiss = { showOptions = false },
        onEdit =
            if (isOrganizer && !ended) ({ navController.navigate("trip/$tripId/edit") }) else null,
        onMembers = openMembers,
        onLeave =
            if (userId in trip.memberIds && trip.ownerId != userId) ({ leaving.request(trip.name) })
            else null,
    )
  }
  return IosTripActions(
      onMembers = openMembers,
      onMore = if (trip == null) null else ({ showOptions = true }),
      onInvite =
          if (isOrganizer && !ended) ({ dependencies.manage.inviteTripId = tripId }) else null,
  )
}
