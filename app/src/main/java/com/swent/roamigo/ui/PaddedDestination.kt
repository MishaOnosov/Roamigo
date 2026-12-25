// AI assistance was used for implementation support.
package com.swent.roamigo.ui

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDeepLink
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

/**
 * A destination kept clear of the system bars and the keyboard. The app draws edge to edge, so a
 * screen that is not declared with this has to handle those insets itself, as the photo screens of
 * trip creation do.
 */
internal fun NavGraphBuilder.screen(
    route: String,
    deepLinks: List<NavDeepLink> = emptyList(),
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) =
    composable(route, deepLinks = deepLinks) { entry ->
      Box(
          Modifier.fillMaxSize()
              .background(MaterialTheme.colorScheme.background)
              .safeDrawingPadding(),
          propagateMinConstraints = true,
      ) {
        content(entry)
      }
    }
