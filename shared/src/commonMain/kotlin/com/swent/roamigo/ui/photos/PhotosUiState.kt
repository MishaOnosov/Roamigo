// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.photos

import com.swent.roamigo.model.photo.PendingPhoto
import com.swent.roamigo.model.photo.PhotoFile
import com.swent.roamigo.model.photo.TripPhoto
import com.swent.roamigo.model.time.toLocalDate
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** The sheet explaining the camera permission, if one is open. */
enum class CameraStep {
  NONE,

  /** Why the camera is needed, shown before the system asks. */
  RATIONALE,

  /** The user refused. The camera stays off, and the system asks again next time. */
  DENIED,

  /** The system no longer asks, so only the app's settings can allow the camera. */
  BLOCKED,
}

/** Whether the photo in the preview has a position, as far as the user can tell. */
sealed interface PhotoLocationStatus {
  /** The position is still being read. */
  data object Locating : PhotoLocationStatus

  /** The photo is tagged with this position. */
  data class Attached(val latitude: Double, val longitude: Double) : PhotoLocationStatus

  /** The permission is granted, but no position could be read in time. */
  data object Unavailable : PhotoLocationStatus

  /** The location permission is off, so the photo has no position. */
  data object Off : PhotoLocationStatus

  /**
   * The permission has been granted since this photo was taken, so the photo itself still has no
   * position: only the next one will.
   */
  data object NextPhotoOnly : PhotoLocationStatus

  /**
   * The photo was picked from the gallery, which gives no position. The phone's own position is
   * never used instead: it says where the phone is now, not where the photo was taken.
   */
  data object GalleryPhoto : PhotoLocationStatus
}

/**
 * @param isOnline whether the device can reach the internet.
 * @param photos the trip's photos saved on this device and not uploaded yet.
 * @param uploaded the latest photos of the trip that the server has, newest first.
 * @param galleryLoading whether the first read of [uploaded] is still to come, so that an empty
 *   list is not mistaken for a trip without photos.
 * @param galleryFailed whether [uploaded] could not be read.
 * @param pendingFailed whether [photos] could not be read from the device.
 * @param viewing the uploaded photo shown full screen, if any.
 * @param currentUserId the signed-in user, to tell their photos from the others.
 * @param preview the photo just taken or picked, waiting for the user to keep it or not.
 * @param saving whether [preview] is being saved.
 * @param saveFailed whether the last attempt to save [preview] failed.
 * @param previewDateUnknown whether [preview] was picked without a readable capture date, so it
 *   will be saved as taken when it was picked.
 * @param previewLocation whether [preview] has a position, or null when there is no preview.
 * @param importing whether a photo picked from the gallery is being read.
 * @param requestedDay the day the user filtered by, or null for all. See [selectedDay].
 * @param zone the time zone that decides on which day a photo was taken.
 */
data class PhotosUiState(
    val isOnline: Boolean = true,
    val photos: List<PendingPhoto> = emptyList(),
    val uploaded: List<TripPhoto> = emptyList(),
    val galleryLoading: Boolean = false,
    val galleryFailed: Boolean = false,
    val pendingFailed: Boolean = false,
    val viewing: TripPhoto? = null,
    val currentUserId: String? = null,
    val cameraStep: CameraStep = CameraStep.NONE,
    val preview: PhotoFile? = null,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    val previewDateUnknown: Boolean = false,
    val previewLocation: PhotoLocationStatus? = null,
    val importing: Boolean = false,
    val requestedDay: LocalDate? = null,
    val zone: TimeZone = TimeZone.currentSystemDefault(),
) {
  /** The days with at least one photo, waiting ones included, oldest first. */
  val days: List<LocalDate> =
      (photos.map { it.takenAtMillis } + uploaded.map { it.takenAtMillis })
          .map(::dayOf)
          .distinct()
          .sorted()

  /** The day the photos are filtered by, or null for all, also once that day has no photo left. */
  val selectedDay: LocalDate? = requestedDay?.takeIf { it in days }

  /** The [photos] of the selected day. */
  val visiblePhotos: List<PendingPhoto> = photos.filter { isVisible(it.takenAtMillis) }

  /** The [uploaded] photos of the selected day. */
  val visibleUploaded: List<TripPhoto> = uploaded.filter { isVisible(it.takenAtMillis) }

  /** Whether [preview] was picked from the gallery rather than taken now. */
  val previewFromGallery: Boolean
    get() = previewLocation == PhotoLocationStatus.GalleryPhoto

  /** How many photos the trip has, or null while they are being read or could not be read. */
  val photoCount: Int?
    get() = uploaded.size.takeUnless { galleryLoading || galleryFailed }

  private fun isVisible(takenAtMillis: Long) =
      selectedDay == null || dayOf(takenAtMillis) == selectedDay

  private fun dayOf(takenAtMillis: Long): LocalDate =
      Instant.fromEpochMilliseconds(takenAtMillis).toLocalDate(zone)
}

/** One-off requests to the screen, which owns the Android parts: permission, camera, settings. */
sealed interface PhotosEffect {
  /** Show the system dialog asking for the camera permission. */
  data object RequestCameraPermission : PhotosEffect

  /** Open the camera, which writes the photo into [file]. */
  data class LaunchCamera(val file: PhotoFile) : PhotosEffect

  /** Open the system photo picker. */
  data object PickPhoto : PhotosEffect

  /** The picked photo could not be used, because it is [tooLarge] or cannot be read. */
  data class ImportFailed(val tooLarge: Boolean) : PhotosEffect

  /** Open the app's page in the system settings. */
  data object OpenSettings : PhotosEffect

  /** A photo could not be queued for another try, e.g. because the device storage failed. */
  data object RetryFailed : PhotosEffect
}
