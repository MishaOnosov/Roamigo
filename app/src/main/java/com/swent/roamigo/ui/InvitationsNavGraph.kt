// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.trip.inviting.InvitationLinks
import com.swent.roamigo.model.trip.inviting.TripInvitationService
import com.swent.roamigo.ui.navigation.Route
import com.swent.roamigo.ui.navigation.token
import com.swent.roamigo.ui.navigation.tripId
import com.swent.roamigo.ui.trip.inviting.IncomingInvitationsRoute
import com.swent.roamigo.ui.trip.inviting.IncomingInvitationsViewModel
import com.swent.roamigo.ui.trip.inviting.JoinTripRoute

/** Joining a trip by link or code, and the invitations received. */
internal fun NavGraphBuilder.invitationsGraph(env: NavGraphEnvironment) {
  val navController = env.navController
  composable(Route.INCOMING_INVITATIONS) { entry ->
    IncomingInvitationsDestination(
        entry = entry,
        navController = navController,
        authRepository = env.authRepository,
        invitationService = env.invitationService,
    )
  }
  composable(
      Route.JOIN,
      deepLinks =
          listOf(
              navDeepLink {
                uriPattern = "${InvitationLinks.SCHEME}://${InvitationLinks.HOST}/{token}"
              }
          ),
  ) { entry ->
    val token = entry.token()
    if (env.authRepository.getCurrentUser() == null) {
      LaunchedEffect(token) {
        env.setPendingJoinToken(token)
        redirectToAuthentication(navController)
      }
    } else {
      JoinTripRoute(
          token = token,
          service = env.invitationService,
          onJoined = { tripId ->
            // The join screen is removed, not the trips list below it, which can be missing (a
            // link
            // opened while Permissions was showing). Otherwise back would return to a joined
            // screen that joins again.
            // Trips home does not know the trip yet. Creating a trip refreshes it the same way.
            requestTripsRefresh(navController)
            navController.navigate(Route.tripDetails(tripId)) {
              popUpTo(Route.JOIN) { inclusive = true }
              launchSingleTop = true
            }
          },
          onClose =
              dropUnlessResumed {
                if (!navController.popBackStack()) {
                  navController.navigate(Route.TRIPS) { launchSingleTop = true }
                }
              },
      )
    }
  }
}

@Composable
private fun IncomingInvitationsDestination(
    entry: NavBackStackEntry,
    navController: NavHostController,
    authRepository: AuthRepository,
    invitationService: TripInvitationService,
) {
  SignedIn(authRepository, navController) { userId ->
    // Keep an in-flight response and its recovery when the invitation destination is popped.
    val owner =
        remember(entry) {
          try {
            navController.getBackStackEntry(Route.TRIPS)
          } catch (_: IllegalArgumentException) {
            null
          }
        }
    if (owner == null) {
      // A restored or malformed stack without Trips cannot own a recipient operation.
      LaunchedEffect(entry) {
        if (navController.currentBackStackEntry == entry) leaveForTrips(navController)
      }
      return@SignedIn
    }
    val refreshHandle = owner.savedStateHandle
    val model: IncomingInvitationsViewModel =
        viewModel(
            viewModelStoreOwner = owner,
            key = "incoming_invitations_$userId",
            factory =
                IncomingInvitationsViewModel.factory(userId, invitationService, authRepository) {
                  refreshHandle[TRIP_CREATED_KEY] = true
                },
        )
    IncomingInvitationsRoute(
        sharedModel = model,
        service = invitationService,
        authRepository = authRepository,
        currentUserId = userId,
        onBack = dropUnlessResumed { navController.popBackStack() },
        onSessionEnded = {
          if (navController.currentBackStackEntry == entry) {
            redirectToAuthentication(navController)
          }
        },
        onAccepted = { tripId ->
          if (
              authRepository.getCurrentUser()?.uid == userId &&
                  navController.currentBackStackEntry == entry
          ) {
            navController.navigate(Route.tripDetails(tripId)) {
              popUpTo(Route.TRIPS)
              launchSingleTop = true
            }
          }
        },
    )
  }
}
