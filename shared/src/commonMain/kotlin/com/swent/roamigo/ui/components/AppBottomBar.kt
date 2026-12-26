// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.components

import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.friends_pending_requests_indicator
import com.swent.roamigo.shared.resources.trips_nav_trips
import com.swent.roamigo.shared.resources.trips_nav_map
import com.swent.roamigo.shared.resources.trips_nav_photos
import com.swent.roamigo.shared.resources.trips_nav_friends
import com.swent.roamigo.shared.resources.ic_nav_trips
import com.swent.roamigo.shared.resources.ic_nav_map
import com.swent.roamigo.shared.resources.ic_nav_photos
import com.swent.roamigo.shared.resources.ic_nav_friends
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/** Test tags of the bar; the same values as the `trips_navigation_*` tags of the Android app. */
object AppBottomBarTestTags {
  const val TRIPS = "trips_navigation_trips"
  const val MAP = "trips_navigation_map"
  const val PHOTOS = "trips_navigation_photos"
  const val FRIENDS = "trips_navigation_friends"
}

/** Supplied by `RoamigoApp` so destination bottom bars share the same Friends indicator. */
val LocalHasPendingFriendRequests = compositionLocalOf { false }

/**
 * Opens the photos of the trip shown on Trips home. Supplied by `RoamigoApp` for the screens that
 * are not about one trip; without it their bars have no Photos item.
 */
val LocalOpenHomeTripPhotos = compositionLocalOf<(() -> Unit)?> { null }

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
fun AppBottomBar(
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
  val pendingDescription = stringResource(Res.string.friends_pending_requests_indicator)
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
                  testTag = AppBottomBarTestTags.TRIPS
                },
            icon = {
              Icon(
                  imageVector = vectorResource(Res.drawable.ic_nav_trips),
                  contentDescription = stringResource(Res.string.trips_nav_trips),
              )
            },
            label = { Text(stringResource(Res.string.trips_nav_trips)) },
            colors = navigationColors(),
        )

        NavigationBarItem(
            selected = mapSelected,
            onClick = onMapClick,
            modifier =
                Modifier.markNotImplemented(onMapClick).semantics {
                  testTag = AppBottomBarTestTags.MAP
                },
            icon = {
              Icon(
                  imageVector = vectorResource(Res.drawable.ic_nav_map),
                  contentDescription = stringResource(Res.string.trips_nav_map),
              )
            },
            label = { Text(stringResource(Res.string.trips_nav_map)) },
            colors = navigationColors(),
        )

        if (onPhotosClick != null) {
          NavigationBarItem(
              selected = photosSelected,
              onClick = onPhotosClick,
              modifier = Modifier.semantics { testTag = AppBottomBarTestTags.PHOTOS },
              icon = {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_nav_photos),
                    contentDescription = stringResource(Res.string.trips_nav_photos),
                )
              },
              label = { Text(stringResource(Res.string.trips_nav_photos)) },
              colors = navigationColors(),
          )
        }

        NavigationBarItem(
            selected = friendsSelected,
            onClick = onFriendsClick,
            modifier =
                Modifier.markNotImplemented(onFriendsClick).semantics {
                  testTag = AppBottomBarTestTags.FRIENDS
                  if (hasPendingRequests) stateDescription = pendingDescription
                },
            icon = {
              BadgedBox(badge = { if (hasPendingRequests) Badge() }) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_nav_friends),
                    contentDescription = stringResource(Res.string.trips_nav_friends),
                )
              }
            },
            label = { Text(stringResource(Res.string.trips_nav_friends)) },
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
