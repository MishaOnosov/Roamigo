// AI assistance was used for implementation support.
// Sample data for the iOS app until it talks to Firebase. Nothing is stored or sent, and the
// Android app never uses it.
package com.swent.roamigo.demo

import com.swent.roamigo.model.destination.CachedDestinationPhoto
import com.swent.roamigo.model.destination.CachedSearch
import com.swent.roamigo.model.destination.DestinationPhotoStore
import com.swent.roamigo.model.photo.PhotoCoordinates
import com.swent.roamigo.model.photo.PhotoLocationResult
import com.swent.roamigo.model.photo.PhotoLocator
import com.swent.roamigo.model.photo.PhotoScheduler
import com.swent.roamigo.model.place.MAX_POPULAR_PLACES
import com.swent.roamigo.model.place.Place
import com.swent.roamigo.model.place.PlacePhoto
import com.swent.roamigo.model.place.PlacePhotoRepository
import com.swent.roamigo.model.place.PlaceProximity
import com.swent.roamigo.model.place.PopularPlace
import com.swent.roamigo.model.place.PopularPlaceRepository
import com.swent.roamigo.model.sync.SyncWorkMonitor
import com.swent.roamigo.model.sync.SyncWorkState
import com.swent.roamigo.model.trip.TripDeletionService
import kotlin.time.Duration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update

/** Finds no photo, so screens show their placeholder. */
class DemoPlacePhotoRepository : PlacePhotoRepository {
  override suspend fun findPhoto(
      placeName: String,
      activityName: String,
      latitude: Double,
      longitude: Double,
  ): PlacePhoto? = null

  override suspend fun findPhotos(
      query: String,
      latitude: Double,
      longitude: Double,
      placeNames: List<String>,
  ): List<PlacePhoto?> = placeNames.map { null }
}

/** The same two places of Lisbon for any city, with placeholder addresses for their photos. */
class DemoPopularPlaceRepository : PopularPlaceRepository {
  override suspend fun popularPlaces(
      city: String,
      countryCode: String?,
      near: PlaceProximity?,
  ): List<PopularPlace> =
      listOf(
              place("Belem Tower", 38.6916, -9.2160),
              place("Jeronimos Monastery", 38.6979, -9.2068),
          )
          .take(MAX_POPULAR_PLACES)

  private fun place(name: String, latitude: Double, longitude: Double) =
      PopularPlace(
          place = Place(name, address = null, latitude = latitude, longitude = longitude),
          photo = PlacePhoto("https://example.com/demo.jpg", "https://example.com/demo"),
          description = "Sample place",
      )
}

/** Places every photo in the middle of Lisbon. */
class DemoPhotoLocator : PhotoLocator {
  override suspend fun locate(timeout: Duration): PhotoLocationResult =
      PhotoLocationResult.Found(PhotoCoordinates(38.7223, -9.1393))
}

/** Uploads nothing. */
class DemoPhotoScheduler : PhotoScheduler {
  override fun schedule() = Unit
}

/** Reports that no background work is running. */
class DemoSyncWorkMonitor : SyncWorkMonitor {
  override fun state(userId: String): Flow<SyncWorkState> =
      flowOf(SyncWorkState(activityActive = false, photoActive = false))
}

/** Pretends every deletion succeeds. */
class DemoTripDeletionService : TripDeletionService {
  override suspend fun deleteTrip(tripId: String) = Unit
}

/** Keeps destination photos and searches in memory. */
class DemoDestinationPhotoStore : DestinationPhotoStore {
  private val photos = MutableStateFlow(emptyMap<String, CachedDestinationPhoto>())
  private val searches = MutableStateFlow(emptyMap<String, CachedSearch>())

  override suspend fun read(destinationId: String): CachedDestinationPhoto? =
      photos.value[destinationId]

  override suspend fun write(destinationId: String, photo: CachedDestinationPhoto) {
    photos.update { it + (destinationId to photo) }
  }

  override suspend fun readSearch(query: String): CachedSearch? = searches.value[query]

  override suspend fun writeSearch(query: String, search: CachedSearch) {
    searches.update { it + (query to search) }
  }

  override suspend fun deleteSearchesSavedBefore(savedBeforeMillis: Long) {
    searches.update { all -> all.filterValues { it.savedAtMillis >= savedBeforeMillis } }
  }
}
