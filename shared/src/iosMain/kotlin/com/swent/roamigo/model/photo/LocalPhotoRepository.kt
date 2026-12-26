// AI assistance was used for implementation support.
package com.swent.roamigo.model.photo

import com.swent.roamigo.device.readBytes
import com.swent.roamigo.device.writeText
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDomainMask
import platform.Foundation.stringWithContentsOfFile

private const val IMAGE_SUFFIX = ".jpg"
private const val DETAILS_SUFFIX = ".txt"

/** As many photos as the Android gallery lists. */
private const val MAX_GALLERY_PHOTOS = 50

/**
 * The trip photos taken or picked on this iPhone, kept in the app's documents folder and never
 * uploaded: the iOS app has no server yet, so nobody else sees them and nothing is ever waiting.
 * Each photo is a JPEG with a text file next to it that says what it belongs to.
 *
 * @param currentUserId the signed-in user, or null when signed out.
 */
@OptIn(ExperimentalForeignApi::class)
class LocalPhotoRepository(private val currentUserId: () -> String?) : PhotoRepository {
  private val files = NSFileManager.defaultManager
  private val changes = MutableStateFlow(0)

  // Only file names are stored: iOS moves the app's folder when the app is updated.
  private val folder: String =
      (NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true).first()
              as String) + "/photos"

  init {
    createFolder()
  }

  private fun createFolder() {
    files.createDirectoryAtPath(folder, true, null, null)
    // The photos and where they were taken stay out of device and iCloud backups, as on Android.
    NSURL.fileURLWithPath(folder, isDirectory = true)
        .setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)
  }

  /** Removes every photo kept on this iPhone, for when the account is deleted. */
  fun deleteAll() {
    files.removeItemAtPath(folder, null)
    createFolder()
    changes.update { it + 1 }
  }

  override fun pendingPhotos(tripId: String): Flow<List<PendingPhoto>> = flowOf(emptyList())

  override fun tripPhotos(tripId: String): Flow<List<TripPhoto>> =
      changes.map { read(tripId) }.flowOn(Dispatchers.IO)

  private fun read(tripId: String): List<TripPhoto> =
      files
          .contentsOfDirectoryAtPath(folder, null)
          .orEmpty()
          .filterIsInstance<String>()
          .filter { it.endsWith(DETAILS_SUFFIX) }
          .mapNotNull(::detailsOf)
          // The next person to sign in on this iPhone does not see them.
          .filter { it.tripId == tripId && it.userId == currentUserId() }
          .sortedByDescending { it.takenAtMillis }
          .take(MAX_GALLERY_PHOTOS)
          .mapNotNull { details ->
            val image = readBytes("$folder/${details.id}$IMAGE_SUFFIX") ?: return@mapNotNull null
            TripPhoto(
                id = details.id,
                uploadedBy = details.userId,
                takenAtMillis = details.takenAtMillis,
                position = PhotoCoordinates.fromStored(details.latitude, details.longitude),
                image = image,
            )
          }

  private class Details(
      val id: String,
      val tripId: String,
      val userId: String,
      val takenAtMillis: Long,
      val latitude: Double?,
      val longitude: Double?,
  )

  private fun detailsOf(name: String): Details? {
    val lines =
        NSString.stringWithContentsOfFile("$folder/$name", NSUTF8StringEncoding, null)
            ?.split('\n') ?: return null
    if (lines.size < 5) return null
    return Details(
        id = name.removeSuffix(DETAILS_SUFFIX),
        tripId = lines[0],
        userId = lines[1],
        takenAtMillis = lines[2].toLongOrNull() ?: return null,
        latitude = lines[3].toDoubleOrNull(),
        longitude = lines[4].toDoubleOrNull(),
    )
  }

  override fun newPhotoFile(): PhotoFile {
    val path = "$folder/${NSUUID().UUIDString}$IMAGE_SUFFIX"
    files.createFileAtPath(path, null, null)
    return PhotoFile(path)
  }

  override fun isPhotoFile(file: PhotoFile): Boolean =
      file.path.startsWith("$folder/") && ".." !in file.path

  // Nothing waits for an upload, so this is never asked for a photo.
  override fun fileOf(photo: PendingPhoto) = PhotoFile("$folder/${photo.fileName}")

  override suspend fun savePhoto(
      tripId: String,
      file: PhotoFile,
      takenAtMillis: Long,
      coordinates: PhotoCoordinates?,
  ) {
    val userId = checkNotNull(currentUserId()) { "No user is signed in" }
    withContext(Dispatchers.IO) {
      check(isPhotoFile(file) && readBytes(file.path)?.isNotEmpty() == true) {
        "There is no photo to save"
      }
      val details =
          listOf(tripId, userId, takenAtMillis, coordinates?.latitude, coordinates?.longitude)
              .joinToString("\n") { it?.toString().orEmpty() }
      check(writeText(file.path.removeSuffix(IMAGE_SUFFIX) + DETAILS_SUFFIX, details)) {
        "The photo could not be saved"
      }
    }
    changes.update { it + 1 }
  }

  override fun discard(file: PhotoFile) {
    if (!isPhotoFile(file)) return
    files.removeItemAtPath(file.path, null)
    files.removeItemAtPath(file.path.removeSuffix(IMAGE_SUFFIX) + DETAILS_SUFFIX, null)
    changes.update { it + 1 }
  }

  override suspend fun retry(photoId: String) = Unit

  override fun resumeUploads() = Unit
}
