// AI assistance was used for implementation support.
package com.swent.roamigo.ui.placepicker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.place.MapKitPlaceRepository
import com.swent.roamigo.model.place.PlaceProximity
import com.swent.roamigo.model.place.PlaceRepository
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.place_picker_map_description
import com.swent.roamigo.ui.map.AppleMap
import com.swent.roamigo.ui.map.MapCamera
import com.swent.roamigo.ui.map.MapEvents
import com.swent.roamigo.ui.map.MapPin
import com.swent.roamigo.ui.map.TripMapViewport
import com.swent.roamigo.ui.theme.Lagoon
import org.jetbrains.compose.resources.stringResource

private const val PICKED_ZOOM = 12.0
private const val WORLD_ZOOM = 1.0

/**
 * The place picker on iOS: Apple's search, and Apple's map where a long press picks a point. Call
 * it where a screen needs a place, and drop it once [onPlacePicked] or [onCancel] is called.
 */
@Composable
fun PlacePickerRoute(
    onPlacePicked: (TripLocation) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    placeRepository: PlaceRepository = remember { MapKitPlaceRepository() },
    initialLocation: TripLocation? = null,
    proximity: PlaceProximity? = null,
    countryCodes: Set<String> = emptySet(),
    initialQuery: String = "",
    city: String? = null,
    countryCode: String? = null,
) {
  // MapKit credits itself on the map.
  CompositionLocalProvider(LocalShowsMapboxAttribution provides false) {
    PlacePickerFlow(
        placeRepository = placeRepository,
        onPlacePicked = onPlacePicked,
        onCancel = onCancel,
        modifier = modifier,
        initialLocation = initialLocation,
        proximity = proximity,
        countryCodes = countryCodes,
        initialQuery = initialQuery,
        city = city,
        countryCode = countryCode,
    ) { state, onPointSelected, _, onLoaded, mapModifier ->
      // MapKit reports no loading errors: it shows what it has and fills in the rest.
      LaunchedEffect(state.mapLoadAttempt) { onLoaded() }
      val description = stringResource(Res.string.place_picker_map_description)
      // Placed once, so choosing a point does not move the map under the finger.
      val camera = remember {
        val center = state.mapInitialCenter
        MapCamera(
            TripMapViewport.Centered(center?.latitude ?: 20.0, center?.longitude ?: 0.0),
            if (center != null) PICKED_ZOOM else WORLD_ZOOM,
        )
      }
      val point = state.manualDraft.point
      AppleMap(
          pins =
              listOfNotNull(
                  point?.let { MapPin("picked", it.latitude, it.longitude, "", Lagoon) }
              ),
          camera = camera,
          events = MapEvents(onLongPress = onPointSelected),
          modifier =
              mapModifier.testTag(PlacePickerTestTags.MAP).semantics {
                contentDescription = description
              },
      )
    }
  }
}
