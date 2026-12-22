// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.swent.roamigo.ui.authentication.AuthenticationRoute
import com.swent.roamigo.ui.navigation.Route
import com.swent.roamigo.ui.permissions.PermissionsScreen

/** Sign-in and the permissions explainer that follows it. */
internal fun NavGraphBuilder.authGraph(env: NavGraphEnvironment) {
  val navController = env.navController
  composable(Route.PERMISSIONS) {
    PermissionsScreen(
        onContinue = {
          navController.navigate(Route.TRIPS) {
            popUpTo(Route.PERMISSIONS) { inclusive = true }
            launchSingleTop = true
          }
          env.getPendingJoinToken()?.let { token ->
            env.setPendingJoinToken(null)
            navController.navigate(Route.join(token))
          }
        }
    )
  }
  composable(Route.AUTHENTICATION) {
    AuthenticationRoute(
        authRepository = env.authRepository,
        credentialManager = env.credentialManager,
        onSignedIn = {
          env.publishProfile()

          // Back from trips must not return to authentication or permissions.
          navController.navigate(Route.PERMISSIONS) {
            popUpTo(Route.AUTHENTICATION) { inclusive = true }
            launchSingleTop = true
          }
        },
    )
  }
}
