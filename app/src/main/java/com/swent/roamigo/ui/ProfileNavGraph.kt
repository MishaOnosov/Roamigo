// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.swent.roamigo.model.authentication.AccountDeletionService
import com.swent.roamigo.model.authentication.AccountDeletionServiceFunctions
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.notification.Notification
import com.swent.roamigo.model.notification.NotificationEvent
import com.swent.roamigo.model.notification.NotificationRepository
import com.swent.roamigo.ui.navigation.Route
import com.swent.roamigo.ui.navigation.token
import com.swent.roamigo.ui.navigation.tripId
import com.swent.roamigo.ui.navigation.voteId
import com.swent.roamigo.ui.notifications.NotificationsRoute
import com.swent.roamigo.ui.notifications.inboxViewModel
import com.swent.roamigo.ui.profile.DeleteAccountRoute
import com.swent.roamigo.ui.profile.ProfileRoute
import java.io.Serializable

/**
 * Profile, account deletion and the notification inbox, with the actions a notification opens.
 *
 * @param accountDeletionService Deletes the signed-in account.
 */
internal fun NavGraphBuilder.profileGraph(
    env: NavGraphEnvironment,
    accountDeletionService: AccountDeletionService = AccountDeletionServiceFunctions(),
) {
  val navController = env.navController
  composable(Route.PROFILE) {
    ProfileRoute(
        authRepository = env.authRepository,
        notificationRepository = env.notificationRepository,
        locationRepository = env.locationRepository,
        onNotificationsClick =
            dropUnlessResumed {
              navController.navigate(Route.NOTIFICATIONS) { launchSingleTop = true }
            },
        endSession = env.endProfileSession,
        onSignedOut = {
          navController.navigate(Route.AUTHENTICATION) {
            popUpTo(navController.graph.id)
            launchSingleTop = true
          }
        },
        onStillSignedIn = {
          env.getPendingJoinToken()?.let { token ->
            env.setPendingJoinToken(null)
            if (env.authRepository.getCurrentUser() != null) {
              navController.navigate(Route.join(token)) { launchSingleTop = true }
            }
          }
        },
        onTripsClick = env.onTripsClick,
        onMapClick = env.onMapClick,
        onFriendsClick = env.onFriendsClick,
        onIncomingInvitationsClick =
            dropUnlessResumed {
              navController.navigate(Route.INCOMING_INVITATIONS) { launchSingleTop = true }
            },
        onDeleteAccountClick =
            dropUnlessResumed {
              navController.navigate(Route.DELETE_ACCOUNT) { launchSingleTop = true }
            },
    )
  }

  composable(Route.DELETE_ACCOUNT) {
    env.SignedIn {
      DeleteAccountRoute(
          authRepository = env.authRepository,
          deletionService = accountDeletionService,
          locationRepository = env.locationRepository,
          connectivityRepository = env.connectivityRepository,
          credentialManager = env.credentialManager,
          endSession = env.endProfileSession,
          onBack = dropUnlessResumed { navController.popBackStack() },
          onDeleted = { redirectToAuthentication(navController) },
      )
    }
  }

  composable(Route.NOTIFICATIONS) {
    env.SignedIn { userId ->
      NotificationsRoute(
          notificationRepository = env.notificationRepository,
          authRepository = env.authRepository,
          currentUserId = userId,
          onBack = dropUnlessResumed { navController.popBackStack() },
          onSessionEnded = { redirectToAuthentication(navController) },
          onOpenNotification = { notification ->
            openNotification(
                navController,
                env.authRepository,
                userId,
                notification,
            )
          },
      )
    }
  }
}

private const val VOTE_NOTIFICATION_CONTEXT = "vote_notification_context"

private data class OpenedVoteNotification(val notificationId: String, val userId: String) :
    Serializable

private fun openNotification(
    navController: NavController,
    authRepository: AuthRepository,
    userId: String,
    notification: Notification,
) {
  // The account can switch before the inbox's auth observer clears its rows.
  if (
      authRepository.getCurrentUser()?.uid != userId ||
          navController.currentDestination?.route != Route.NOTIFICATIONS
  )
      return

  when (val event = notification.event) {
    is NotificationEvent.TripVoteCreated ->
        openVoteNotification(
            navController,
            userId,
            notification.uid,
            event,
        )

    is NotificationEvent.TripInvitationReceived ->
        navController.navigate(Route.INCOMING_INVITATIONS) { launchSingleTop = true }
  }
}

private fun openVoteNotification(
    navController: NavController,
    userId: String,
    notificationId: String,
    vote: NotificationEvent.TripVoteCreated,
) {
  navController.navigate(Route.tripDetailsForVote(vote.tripId, vote.voteId))

  navController
      .getBackStackEntry(Route.TRIP_DETAILS_FOR_VOTE)
      .savedStateHandle[VOTE_NOTIFICATION_CONTEXT] = OpenedVoteNotification(notificationId, userId)
}

@Composable
internal fun voteNotificationReadAction(
    entry: NavBackStackEntry,
    navController: NavController,
    notificationRepository: NotificationRepository,
    authRepository: AuthRepository,
): (() -> Unit)? {
  val notification by
      entry.savedStateHandle
          .getStateFlow<OpenedVoteNotification?>(VOTE_NOTIFICATION_CONTEXT, null)
          .collectAsStateWithLifecycle()
  val opened = notification ?: return null
  // The inbox stays on the back stack when it opens a vote notification.
  val inboxEntry = remember(entry) { navController.getBackStackEntry(Route.NOTIFICATIONS) }
  val inbox = inboxViewModel(notificationRepository, authRepository, opened.userId, inboxEntry)
  return { inbox.markAsReadAfterViewing(opened.notificationId) }
}
