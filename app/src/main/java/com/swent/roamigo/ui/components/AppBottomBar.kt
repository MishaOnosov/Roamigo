// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.swent.roamigo.R
import com.swent.roamigo.resources.C

/** Supplied by `RoamigoApp` so destination bottom bars share the same Friends indicator. */
internal val LocalHasPendingFriendRequests = compositionLocalOf { false }

/**
 * Opens the photos of the trip shown on Trips home. Supplied by `RoamigoApp` for the screens that
 * are not about one trip; without it their bars have no Photos item.
 */
internal val LocalOpenHomeTripPhotos = compositionLocalOf<(() -> Unit)?> { null }

/**
 * Displays the primary Trips, Map, Photos and Friends navigation destinations.
 *
 * Navigation changes are delegated to the caller. The bar is shared with other screens that show
 * it.
 *
 * @param onTripsClick invoked when the Trips destination is selected.
 * @param onMapClick invoked when the Map destination is selected.
 * @param tripsSelected whether the Trips destination is highlighted; false on screens that are not
 *   the trips home.
 * @param onFriendsClick invoked when the Friends destination is selected.
 * @param friendsSelected whether the Friends destination is highlighted.
 * @param mapSelected whether the Map destination is highlighted.
 * @param onPhotosClick invoked when the Photos destination is selected; `null` hides it.
 * @param photosSelected whether the Photos destination is highlighted.
 */
@Composable
internal fun AppBottomBar(
    onTripsClick: () -> Unit,
    onMapClick: () -> Unit,
    tripsSelected: Boolean = true,
    onFriendsClick: () -> Unit = rememberNotImplementedAction(),
    friendsSelected: Boolean = false,
    mapSelected: Boolean = false,
    onPhotosClick: (() -> Unit)? = LocalOpenHomeTripPhotos.current,
    photosSelected: Boolean = false,
) {
  val hasPendingRequests = LocalHasPendingFriendRequests.current
  val pendingDescription = stringResource(R.string.friends_pending_requests_indicator)
  // Four labels do not fit the bar at the largest text sizes. Each icon keeps its description.
  val density = LocalDensity.current
  val barDensity = Density(density.density, density.fontScale.coerceAtMost(MAX_LABEL_FONT_SCALE))
  CompositionLocalProvider(LocalDensity provides barDensity) {
    // The bar floats above the screen edge; the system bar inset stays outside the card.
    Box(
        Modifier.fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .shadow(18.dp, MaterialTheme.shapes.large)
            .clip(MaterialTheme.shapes.large)
    ) {
      NavigationBar(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
          tonalElevation = 0.dp,
          windowInsets = WindowInsets(0),
      ) {
        NavigationBarItem(
            selected = tripsSelected,
            onClick = onTripsClick,
            modifier =
                Modifier.markNotImplemented(onTripsClick).semantics {
                  testTag = C.Tag.trips_navigation_trips
                },
            icon = {
              Icon(
                  imageVector = Icons.Outlined.CalendarToday,
                  contentDescription = stringResource(R.string.trips_nav_trips),
              )
            },
            label = { Text(stringResource(R.string.trips_nav_trips)) },
            colors = navigationColors(),
        )

        NavigationBarItem(
            selected = mapSelected,
            onClick = onMapClick,
            modifier =
                Modifier.markNotImplemented(onMapClick).semantics {
                  testTag = C.Tag.trips_navigation_map
                },
            icon = {
              Icon(
                  imageVector = Icons.Outlined.Map,
                  contentDescription = stringResource(R.string.trips_nav_map),
              )
            },
            label = { Text(stringResource(R.string.trips_nav_map)) },
            colors = navigationColors(),
        )

        if (onPhotosClick != null) {
          NavigationBarItem(
              selected = photosSelected,
              onClick = onPhotosClick,
              modifier = Modifier.semantics { testTag = C.Tag.trips_navigation_photos },
              icon = {
                Icon(
                    imageVector = Icons.Outlined.PhotoCamera,
                    contentDescription = stringResource(R.string.trips_nav_photos),
                )
              },
              label = { Text(stringResource(R.string.trips_nav_photos)) },
              colors = navigationColors(),
          )
        }

        NavigationBarItem(
            selected = friendsSelected,
            onClick = onFriendsClick,
            modifier =
                Modifier.markNotImplemented(onFriendsClick).semantics {
                  testTag = C.Tag.trips_navigation_friends
                  if (hasPendingRequests) stateDescription = pendingDescription
                },
            icon = {
              BadgedBox(badge = { if (hasPendingRequests) Badge() }) {
                Icon(
                    imageVector = Icons.Outlined.People,
                    contentDescription = stringResource(R.string.trips_nav_friends),
                )
              }
            },
            label = { Text(stringResource(R.string.trips_nav_friends)) },
            colors = navigationColors(),
        )
      }
    }
  }
}

private const val MAX_LABEL_FONT_SCALE = 1.3f

@Composable
private fun navigationColors() =
    NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
    )
