// AI assistance was used for implementation support.
// Sample stand-ins for the phone's location, network and photo storage on iOS. Nothing is read
// from the device or stored, and the Android app never uses them.
package com.swent.roamigo.demo

import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.location.DeviceLocation
import com.swent.roamigo.model.location.LocationRepository
import com.swent.roamigo.model.location.MemberLocation
import com.swent.roamigo.model.photo.PendingPhoto
import com.swent.roamigo.model.photo.PhotoCoordinates
import com.swent.roamigo.model.photo.PhotoFile
import com.swent.roamigo.model.photo.PhotoRepository
import com.swent.roamigo.model.photo.TripPhoto
import kotlin.time.Duration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Has no location permission and shares nothing. */
class DemoLocationRepository : LocationRepository {
  override fun hasLocationPermission() = false

  override suspend fun getCurrentLocation(): DeviceLocation? = null

  override fun lastKnownLocation(maxAge: Duration): DeviceLocation? = null

  override suspend fun startSharing(tripId: String) =
      error("Location sharing is not on iOS yet.")

  override suspend fun stopSharing(tripId: String) = Unit

  override suspend fun stopAllSharing() = Unit

  override suspend fun restoreSharing() = Unit

  override fun observeMemberLocations(tripId: String): Flow<List<MemberLocation>> =
      flowOf(emptyList())

  override fun isSharing(tripId: String): Flow<Boolean> = flowOf(false)
}

/** Always online. */
class DemoConnectivityRepository : ConnectivityRepository {
  override val isOnline: Flow<Boolean> = flowOf(true)
}

/** An empty gallery: taking and picking photos are not on iOS yet. */
class DemoPhotoRepository : PhotoRepository {
  override fun pendingPhotos(tripId: String): Flow<List<PendingPhoto>> = flowOf(emptyList())

  override fun tripPhotos(tripId: String): Flow<List<TripPhoto>> = flowOf(emptyList())

  override fun newPhotoFile() = PhotoFile("")

  override fun isPhotoFile(file: PhotoFile) = false

  override fun fileOf(photo: PendingPhoto) = PhotoFile("")

  override suspend fun savePhoto(
      tripId: String,
      file: PhotoFile,
      takenAtMillis: Long,
      coordinates: PhotoCoordinates?,
  ) = error("Saving photos is not on iOS yet.")

  override fun discard(file: PhotoFile) = Unit

  override suspend fun retry(photoId: String) = Unit

  override fun resumeUploads() = Unit
}
