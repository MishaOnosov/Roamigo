// AI assistance was used for implementation support.
package com.swent.roamigo.model.place

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.MapKit.MKCoordinateRegionMakeWithDistance
import platform.MapKit.MKErrorDomain
import platform.MapKit.MKErrorPlacemarkNotFound
import platform.MapKit.MKLocalSearch
import platform.MapKit.MKLocalSearchRequest
import platform.MapKit.MKMapItem

/** Searches places with Apple's own search, which needs no key. */
@OptIn(ExperimentalForeignApi::class)
class MapKitPlaceRepository : PlaceRepository {
  // Apple gives no ids, so the results of this session are kept for resolving them.
  private val found = mutableMapOf<String, MKMapItem>()
  private var searches = 0

  override suspend fun searchPlaces(
      query: String,
      proximity: PlaceProximity?,
      countryCodes: Set<String>,
  ): List<PlaceCandidate> {
    val text = query.trim()
    if (text.length < MIN_PLACE_QUERY_LENGTH) return emptyList()
    return withContext(Dispatchers.Main) {
      val request = MKLocalSearchRequest()
      request.naturalLanguageQuery = text.take(MAX_PLACE_QUERY_LENGTH)
      proximity?.let {
        request.region =
            MKCoordinateRegionMakeWithDistance(
                CLLocationCoordinate2DMake(it.latitude, it.longitude),
                SEARCH_SPAN_METERS,
                SEARCH_SPAN_METERS,
            )
      }
      val countries = countryCodes.map { it.uppercase() }.toSet()
      val items =
          run(MKLocalSearch(request))
              .filter { countries.isEmpty() || it.placemark.ISOcountryCode in countries }
              .take(MAX_PLACE_RESULTS)
      searches++
      items.mapIndexed { index, item ->
        val id = "mapkit-$searches-$index"
        found[id] = item
        PlaceCandidate(
            id = id,
            name = item.name ?: text,
            address = item.placemark.title,
            distanceMeters = proximity?.let { item.distanceFrom(it) },
        )
      }
    }
  }

  override suspend fun resolvePlace(candidate: PlaceCandidate): Place {
    val item = found[candidate.id] ?: throw PlaceSearchException.InvalidPlace()
    val (latitude, longitude) = item.placemark.coordinate.useContents { latitude to longitude }
    return Place(
        name = candidate.name,
        address = candidate.address,
        latitude = latitude,
        longitude = longitude,
        countryCode = item.placemark.ISOcountryCode,
    )
  }

  private suspend fun run(search: MKLocalSearch): List<MKMapItem> =
      suspendCancellableCoroutine { result ->
        result.invokeOnCancellation { search.cancel() }
        search.startWithCompletionHandler { response, error ->
          when {
            response != null -> result.resume(response.mapItems.filterIsInstance<MKMapItem>())
            // Nothing matching is reported as an error.
            error?.domain == MKErrorDomain && error?.code == MKErrorPlacemarkNotFound.toLong() ->
                result.resume(emptyList())
            else ->
                result.resumeWithException(
                    PlaceSearchException.Unavailable(error?.localizedDescription.orEmpty())
                )
          }
        }
      }

  private fun MKMapItem.distanceFrom(point: PlaceProximity): Int {
    val (latitude, longitude) = placemark.coordinate.useContents { latitude to longitude }
    return CLLocation(latitude = latitude, longitude = longitude)
        .distanceFromLocation(CLLocation(latitude = point.latitude, longitude = point.longitude))
        .roundToInt()
  }

  private companion object {
    const val SEARCH_SPAN_METERS = 50_000.0
  }
}
