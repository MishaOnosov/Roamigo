// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.swent.roamigo.ui.navigation.Route
import com.swent.roamigo.ui.navigation.isReadOnly
import com.swent.roamigo.ui.navigation.tripId
import com.swent.roamigo.ui.navigation.voteId
import com.swent.roamigo.ui.trip.TripScopeStore
import com.swent.roamigo.ui.trip.voting.CreateVoteRoute
import com.swent.roamigo.ui.trip.voting.VoteRoute

/** A single vote and the form that creates one. */
internal fun NavGraphBuilder.voteGraph(env: NavGraphEnvironment) {
  val navController = env.navController
  composable(Route.VOTE) { entry ->
    val tripId = entry.tripId()
    val voteId = entry.voteId()
    env.SignedIn { userId ->
      val store = viewModel<TripScopeStore>(factory = TripScopeStore.factory(env.authRepository))
      val session by store.session.collectAsStateWithLifecycle()
      if (session.userId != userId) return@SignedIn
      key(session) {
        CompositionLocalProvider(LocalViewModelStoreOwner provides store.ownerFor(tripId, entry)) {
          VoteRoute(
              userRepository = env.userRepository,
              voteRepository = env.voteRepository,
              tripId = tripId,
              voteId = voteId,
              currentUserId = userId,
              onBack = dropUnlessResumed { navController.popBackStack() },
              readOnly = entry.isReadOnly(),
          )
        }
      }
    }
  }
  composable(Route.NEW_VOTE) { entry ->
    val tripId = entry.tripId()
    env.SignedIn { userId ->
      // Ignores a second back or save during the exit animation, which would also pop the trip.
      val leave = dropUnlessResumed { navController.popBackStack() }
      CreateVoteRoute(
          voteRepository = env.voteRepository,
          tripId = tripId,
          currentUserId = userId,
          onBack = leave,
          onVoteCreated = { leave() },
      )
    }
  }
}
