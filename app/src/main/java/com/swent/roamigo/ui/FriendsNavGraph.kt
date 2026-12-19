// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui

import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.swent.roamigo.ui.friends.FriendsRoute
import com.swent.roamigo.ui.friends.FriendsSearchRoute
import com.swent.roamigo.ui.navigation.Route

/** The friends list and the search for new friends. */
internal fun NavGraphBuilder.friendsGraph(env: NavGraphEnvironment) {
  val navController = env.navController
  composable(Route.FRIENDS) {
    env.SignedIn { userId ->
      FriendsRoute(
          friendRepository = env.friendRepository,
          userRepository = env.userRepository,
          authRepository = env.authRepository,
          currentUserId = userId,
          onSessionEnded = { redirectToAuthentication(navController) },
          onTripsClick = env.onTripsClick,
          onMapClick = env.onMapClick,
          onAddFriendClick = { navController.navigate(Route.FRIENDS_SEARCH) },
          tripRepository = env.tripRepository,
      )
    }
  }

  composable(Route.FRIENDS_SEARCH) {
    env.SignedIn { userId ->
      FriendsSearchRoute(
          userRepository = env.userRepository,
          friendRepository = env.friendRepository,
          authRepository = env.authRepository,
          currentUserId = userId,
          onBack = dropUnlessResumed { navController.popBackStack() },
          onSessionEnded = { redirectToAuthentication(navController) },
      )
    }
  }
}
