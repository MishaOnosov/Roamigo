// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.photos

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.photo.PHOTO_LOCATION_TIMEOUT
import com.swent.roamigo.model.photo.PendingPhoto
import com.swent.roamigo.model.photo.PhotoCoordinates
import com.swent.roamigo.model.photo.PhotoFile
import com.swent.roamigo.model.photo.PhotoImporter
import com.swent.roamigo.model.photo.PhotoLocationResult
import com.swent.roamigo.model.photo.PhotoLocator
import com.swent.roamigo.model.photo.PhotoRepository
import com.swent.roamigo.model.photo.PhotoTooLargeException
import com.swent.roamigo.model.photo.PhotoUploadStatus
import com.swent.roamigo.model.photo.TripPhoto
import com.swent.roamigo.model.photo.filePath
import com.swent.roamigo.model.photo.isOnDisk
import com.swent.roamigo.model.photo.photoFileOf
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/**
 * Takes photos for one trip or adds them from the gallery, shows the ones waiting to be uploaded,
 * and the ones the trip already has.
 *
 * The camera permission is asked in context, only once the user wants to take a photo, and the
 * screen is told what to do through [effects]: this class holds the steps but no Android types.
 *
 * A photo is tagged with the position read when the camera returns it, using only a location
 * permission that is already granted: this screen never asks for it.
 *
 * A photo from the gallery goes through the same preview and upload, but never gets a position.
 *
 * @param locator reads where a photo is taken.
 * @param importer copies a photo picked from the gallery into the app.
 * @param clock returns the current time in epoch milliseconds.
 * @param zone returns the time zone that decides on which day a photo was taken.
 */
class PhotosViewModel(
    private val repository: PhotoRepository,
    connectivity: ConnectivityRepository,
    val tripId: String,
    private val locator: PhotoLocator,
    private val importer: PhotoImporter,
    private val currentUserId: String? = null,
    private val savedStateHandle: SavedStateHandle,
    private val clock: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val zone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : ViewModel() {

  private data class Local(
      val cameraStep: CameraStep = CameraStep.NONE,
      val preview: PhotoFile? = null,
      val saving: Boolean = false,
      val saveFailed: Boolean = false,
      val location: PhotoLocationStatus? = null,
      val dateUnknown: Boolean = false,
      val viewingId: String? = null,
      val importing: Boolean = false,
      val day: LocalDate? = null,
  )

  /** The photos waiting on the device, and whether reading them failed. */
  private data class Waiting(
      val photos: List<PendingPhoto> = emptyList(),
      val failed: Boolean = false,
  )

  private data class Gallery(
      val photos: List<TripPhoto> = emptyList(),
      val loading: Boolean = true,
      val failed: Boolean = false,
  )

  private val local =
      MutableStateFlow(
          Local(day = savedStateHandle.get<Long>(DAY_KEY)?.let(LocalDate::fromEpochDays))
      )
  private val gallery = MutableStateFlow(Gallery())
  private var galleryJob: Job? = null
  private val waiting = MutableStateFlow(Waiting())
  private var waitingJob: Job? = null

  // The file the camera is writing into, until it reports back. It is kept in the saved state
  // because Android may kill the app while the camera is open.
  private var captureFile: PhotoFile?
    get() = savedPhotoFile(CAPTURE_FILE_KEY)
    set(value) = savedStateHandle.set(CAPTURE_FILE_KEY, value?.filePath)

  // The photo being copied from the gallery and the file it is copied into. They are kept in the
  // saved state to start the copy again if the process is killed before it ends.
  private var importJob: Job? = null
  private var importGeneration = 0

  private var cleared = false

  // When the camera returned the photo in the preview, and when its position fetch started. The
  // fetch start gives the part of the timeout that is left when the user saves, or after the
  // process was killed. Both are kept in the saved state along with the position.
  private var takenAtMillis = 0L
  private var fetchStartedAtMillis = 0L
  private var locationJob: Job? = null

  // Identifies the current fetch, so that a result arriving after a retake, a close or a timeout
  // cannot overwrite the state of the photo that replaced it.
  private var fetchGeneration = 0

  // Set while the user is in the app's settings, to resume the photo they asked for. It is kept in
  // the saved state because Android may kill the app while the user is away.
  private var awaitingSettings: Boolean
    get() = savedStateHandle.get<Boolean>(AWAITING_SETTINGS_KEY) ?: false
    set(value) = savedStateHandle.set(AWAITING_SETTINGS_KEY, value)

  val uiState: StateFlow<PhotosUiState> =
      combine(waiting, connectivity.isOnline, local, gallery) { waiting, online, local, gallery ->
            PhotosUiState(
                isOnline = online,
                photos = waiting.photos,
                uploaded = gallery.photos,
                galleryLoading = gallery.loading,
                galleryFailed = gallery.failed,
                pendingFailed = waiting.failed,
                // A photo that is no longer in the gallery cannot stay open.
                viewing = gallery.photos.firstOrNull { it.id == local.viewingId },
                currentUserId = currentUserId,
                cameraStep = local.cameraStep,
                preview = local.preview,
                saving = local.saving,
                saveFailed = local.saveFailed,
                previewDateUnknown = local.dateUnknown,
                previewLocation = local.location,
                importing = local.importing,
                requestedDay = local.day,
                zone = zone(),
            )
          }
          .stateIn(viewModelScope, SharingStarted.Eagerly, PhotosUiState(galleryLoading = true))

  init {
    // Photos left by a user who signed out are only uploaded once something starts a round.
    repository.resumeUploads()
  }

  private val _effects = Channel<PhotosEffect>(Channel.BUFFERED)
  val effects: Flow<PhotosEffect> = _effects.receiveAsFlow()

  init {
    observeWaiting()
    observeGallery()
    restorePreview()
    restoreImport()
  }

  /** Reads the trip's photos again after they could not be read. */
  fun onGalleryRetry() {
    if (gallery.value.failed) observeGallery()
  }

  /** Reads the photos waiting on the device again after they could not be read. */
  fun onPendingRetry() {
    if (waiting.value.failed) observeWaiting()
  }

  /** Opens an uploaded photo full screen. */
  fun onPhotoClick(photoId: String) = local.update { it.copy(viewingId = photoId) }

  /** The user closed the photo viewer. */
  fun onViewerClosed() = local.update { it.copy(viewingId = null) }

  /** Shows only the photos taken on [day], or all of them when it is null. */
  fun onDaySelected(day: LocalDate?) {
    savedStateHandle[DAY_KEY] = day?.toEpochDays()
    local.update { it.copy(day = day) }
  }

  /** The user wants to add a photo they already have. */
  fun onAddFromGalleryClick() {
    if (!local.value.importing) _effects.trySend(PhotosEffect.PickPhoto)
  }

  /** The photo picker closed. [source] is the content URI picked, or null if the user cancelled. */
  fun onPhotoPicked(source: String?) {
    if (source == null || local.value.importing || local.value.preview != null) return
    startImport(source, repository.newPhotoFile())
  }

  /** The user no longer wants the photo being read, e.g. because it takes too long to arrive. */
  fun onImportCancelled() {
    importJob?.cancel()
    endImport()
  }

  /** The user wants a photo. [permissionGranted] tells whether the camera is already allowed. */
  fun onTakePhotoClick(permissionGranted: Boolean) {
    // The photo being read is about to open in the preview, which holds one photo.
    if (local.value.importing) return
    if (permissionGranted) startCapture() else showStep(CameraStep.RATIONALE)
  }

  /** The user agreed to be asked for the camera permission. */
  fun onRationaleContinue() {
    showStep(CameraStep.NONE)
    _effects.trySend(PhotosEffect.RequestCameraPermission)
  }

  /** Closes the open permission sheet without doing anything. */
  fun onStepDismissed() = showStep(CameraStep.NONE)

  /**
   * The system answered the permission request.
   *
   * @param shouldShowRationale what the system says after a refusal: true if it will ask again,
   *   false if it never will, i.e. the permission is blocked.
   */
  fun onCameraPermissionResult(granted: Boolean, shouldShowRationale: Boolean) {
    when {
      granted -> startCapture()
      shouldShowRationale -> showStep(CameraStep.DENIED)
      else -> showStep(CameraStep.BLOCKED)
    }
  }

  /** The user chose to open the app's settings to give a permission. */
  fun onOpenSettings() {
    showStep(CameraStep.NONE)
    awaitingSettings = true
    _effects.trySend(PhotosEffect.OpenSettings)
  }

  /**
   * The screen is back in front, e.g. after the user visited the app's settings. If the camera was
   * allowed there, the photo they asked for is taken without asking again.
   */
  fun onScreenResumed(permissionGranted: Boolean) {
    if (!awaitingSettings) return
    awaitingSettings = false
    if (permissionGranted) startCapture()
  }

  /**
   * The Photos screen is shown, or back in front, and the location permission may have changed
   * since the photo in the preview was taken, e.g. on the trip map. The photo keeps the position it
   * was taken with, so the status never claims one it does not have.
   */
  fun onLocationPermissionChecked(granted: Boolean) {
    val status = local.value.location
    if (granted && status == PhotoLocationStatus.Off) setLocation(PhotoLocationStatus.NextPhotoOnly)
    else if (!granted && status == PhotoLocationStatus.NextPhotoOnly) {
      setLocation(PhotoLocationStatus.Off)
    }
  }

  /** The settings could not be opened, so there is no return from them to wait for. */
  fun onSettingsUnavailable() {
    awaitingSettings = false
  }

  /** The camera could not be opened, e.g. because no camera app is installed. */
  fun onCameraUnavailable() {
    captureFile?.let(repository::discard)
    captureFile = null
  }

  /** The camera closed. [taken] is false if the user cancelled. */
  fun onPictureTaken(taken: Boolean) {
    val file = captureFile ?: return
    captureFile = null
    if (!taken) return repository.discard(file)
    takenAtMillis = clock()
    fetchStartedAtMillis = takenAtMillis
    local.update { it.copy(preview = file, saveFailed = false) }
    savedStateHandle[PREVIEW_FILE_KEY] = file.filePath
    savedStateHandle[TAKEN_AT_KEY] = takenAtMillis
    savedStateHandle[FETCH_STARTED_AT_KEY] = fetchStartedAtMillis
    setLocation(PhotoLocationStatus.Locating)
    startLocationFetch(PHOTO_LOCATION_TIMEOUT)
  }

  /**
   * Keeps the photo shown in the preview. If the screen is left while the position is still being
   * read, the photo is still saved, but without a position, because no new read is started once the
   * ViewModel is cleared.
   */
  fun onSave() {
    val current = local.value
    val file = current.preview ?: return
    if (current.saving) return
    local.update { it.copy(saving = true, saveFailed = false) }
    viewModelScope.launch {
      // Leaving the screen must not stop the save: the file is only safe once it is in the queue.
      withContext(NonCancellable) {
        try {
          val coordinates = awaitCoordinates()
          repository.savePhoto(tripId, file, takenAtMillis, coordinates)
          clearCapture()
          local.update { it.copy(preview = null, saving = false) }
        } catch (_: Exception) {
          // The photo stays in the preview so the user can try again, unless nobody is left to.
          if (cleared) repository.discard(file)
          else local.update { it.copy(saving = false, saveFailed = true) }
        }
      }
    }
  }

  /** Throws the photo in the preview away and opens the camera, or the photo picker, again. */
  fun onRetake() {
    val fromGallery = local.value.location == PhotoLocationStatus.GalleryPhoto
    if (!closePreview()) return
    if (fromGallery) _effects.trySend(PhotosEffect.PickPhoto) else startCapture()
  }

  /** Throws the photo in the preview away. */
  fun onPreviewClosed() {
    closePreview()
  }

  /** Tries again to upload the photo [photoId]. */
  fun onRetry(photoId: String) = queueAgain(listOf(photoId))

  /** Queues every photo that failed to upload again. */
  fun onRetryAll() =
      queueAgain(
          uiState.value.photos.filter { it.status == PhotoUploadStatus.FAILED }.map { it.id }
      )

  /** Tries each photo, and tells the screen once, however many of them could not be queued. */
  private fun queueAgain(photoIds: List<String>) {
    viewModelScope.launch {
      var failed = false
      for (photoId in photoIds) {
        try {
          repository.retry(photoId)
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          failed = true
        }
      }
      // The photos stay failed on screen, so the user is told and can try again.
      if (failed) _effects.trySend(PhotosEffect.RetryFailed)
    }
  }

  override fun onCleared() {
    cleared = true
    captureFile?.let(repository::discard)
    captureFile = null
    // The copy deletes its own file when it is cancelled.
    IMPORT_KEYS.forEach { savedStateHandle.remove<Any>(it) }
    PREVIEW_KEYS.forEach { savedStateHandle.remove<Any>(it) }
    savedStateHandle.remove<Boolean>(AWAITING_SETTINGS_KEY)
    // A photo being saved is the repository's now. Deleting it here could lose it.
    local.value.takeUnless { it.saving }?.preview?.let(repository::discard)
  }

  private fun observeWaiting() {
    waitingJob?.cancel()
    waiting.update { it.copy(failed = false) }
    waitingJob = viewModelScope.launch {
      try {
        repository.pendingPhotos(tripId).collect { photos -> waiting.value = Waiting(photos) }
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // The photos read before stay on the screen, with a way to read them again.
        waiting.update { it.copy(failed = true) }
      }
    }
  }

  private fun observeGallery() {
    galleryJob?.cancel()
    gallery.update { it.copy(loading = true, failed = false) }
    galleryJob = viewModelScope.launch {
      try {
        repository.tripPhotos(tripId).collect { photos ->
          gallery.value = Gallery(photos, loading = false)
        }
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // The photos read before stay on the screen, with a way to try again.
        gallery.update { it.copy(loading = false, failed = true) }
      }
    }
  }

  private fun startImport(source: String, target: PhotoFile) {
    savedStateHandle[IMPORT_SOURCE_KEY] = source
    savedStateHandle[IMPORT_FILE_KEY] = target.filePath
    local.update { it.copy(importing = true) }
    val generation = ++importGeneration
    importJob = viewModelScope.launch {
      try {
        val takenAt = importer.import(source, target)
        ensureActive()
        endImport()
        showGalleryPhoto(target, takenAt)
      } catch (e: CancellationException) {
        repository.discard(target)
        throw e
      } catch (e: Exception) {
        repository.discard(target)
        // A copy that was cancelled may still end with an error, which is no news to the user.
        if (generation == importGeneration) {
          endImport()
          _effects.trySend(PhotosEffect.ImportFailed(tooLarge = e is PhotoTooLargeException))
        }
      }
    }
  }

  private fun endImport() {
    importGeneration++
    IMPORT_KEYS.forEach { savedStateHandle.remove<Any>(it) }
    local.update { it.copy(importing = false) }
  }

  /** [takenAt] is null when the photo has no readable date: it then counts as taken now. */
  private fun showGalleryPhoto(file: PhotoFile, takenAt: Long?) {
    takenAtMillis = takenAt ?: clock()
    local.update { it.copy(preview = file, saveFailed = false, dateUnknown = takenAt == null) }
    savedStateHandle[PREVIEW_FILE_KEY] = file.filePath
    savedStateHandle[TAKEN_AT_KEY] = takenAtMillis
    savedStateHandle[DATE_UNKNOWN_KEY] = takenAt == null
    setLocation(PhotoLocationStatus.GalleryPhoto)
  }

  /** Copies again the photo that was being copied when the process was killed. */
  /**
   * The photo file saved under [key], or null. Saved state can be seeded by an intent, so a path is
   * only used when it is one of the app's own photos.
   */
  private fun savedPhotoFile(key: String): PhotoFile? =
      savedStateHandle.get<String>(key)?.let(::photoFileOf)?.takeIf(repository::isPhotoFile)

  private fun restoreImport() {
    val source = savedStateHandle.get<String>(IMPORT_SOURCE_KEY) ?: return
    val target = savedPhotoFile(IMPORT_FILE_KEY)
    // The photo picker only returns content addresses, and the target is always a new photo.
    if (!source.startsWith("content://") || target == null) {
      IMPORT_KEYS.forEach { savedStateHandle.remove<Any>(it) }
      return
    }
    startImport(source, target)
  }

  private fun startLocationFetch(budget: Duration) {
    locationJob?.cancel()
    val generation = ++fetchGeneration
    locationJob = viewModelScope.launch {
      val status =
          try {
            locator.locate(budget).toStatus()
          } catch (e: CancellationException) {
            throw e
          } catch (_: Exception) {
            // Only a safety net for a locator that breaks its contract: a photo is worth more than
            // its position.
            PhotoLocationStatus.Unavailable
          }
      // A cancelled fetch may still return a result, e.g. one it had already read.
      if (generation == fetchGeneration) setLocation(status)
    }
  }

  /**
   * The position to save the photo with, or null if there is none. Waits only for what is left of
   * the fetch's time budget, so the user never waits longer than the timeout in total.
   */
  private suspend fun awaitCoordinates(): PhotoCoordinates? {
    if (local.value.location == PhotoLocationStatus.Locating) {
      // A fetch cancelled with the view model also ends the join, and counts as no position.
      withTimeoutOrNull(remainingBudget()) { locationJob?.join() }
      locationJob?.cancel()
      fetchGeneration++
      if (local.value.location == PhotoLocationStatus.Locating) {
        // The budget is measured on the wall clock, so the fetch may be stopped just before the
        // locator fell back to a recent known position. Without a timeout it only reads that one,
        // without waiting.
        setLocation(if (cleared) PhotoLocationStatus.Unavailable else locateAtOnce())
      }
    }
    return (local.value.location as? PhotoLocationStatus.Attached)?.let {
      PhotoCoordinates.orNull(it.latitude, it.longitude)
    }
  }

  /** The status of a read that does not wait, or [PhotoLocationStatus.Unavailable] if it would. */
  private fun locateAtOnce(): PhotoLocationStatus {
    var status: PhotoLocationStatus = PhotoLocationStatus.Unavailable
    // Run only until its first suspension: a locator that waits despite the zero timeout must not
    // make the user wait longer than the timeout.
    viewModelScope
        .launch(start = CoroutineStart.UNDISPATCHED) {
          status =
              try {
                locator.locate(Duration.ZERO).toStatus()
              } catch (e: CancellationException) {
                throw e
              } catch (_: Exception) {
                // Same safety net as in startLocationFetch.
                PhotoLocationStatus.Unavailable
              }
        }
        .cancel()
    return status
  }

  private fun remainingBudget(): Duration =
      (PHOTO_LOCATION_TIMEOUT - (clock() - fetchStartedAtMillis).milliseconds).coerceIn(
          Duration.ZERO,
          PHOTO_LOCATION_TIMEOUT,
      )

  /** Shows [status] for the preview, if there still is one, and keeps it in the saved state. */
  private fun setLocation(status: PhotoLocationStatus) {
    if (local.value.preview == null) return
    local.update { it.copy(location = status) }
    savedStateHandle[LOCATION_STATUS_KEY] =
        when (status) {
          PhotoLocationStatus.Locating -> STATUS_LOCATING
          is PhotoLocationStatus.Attached -> STATUS_ATTACHED
          PhotoLocationStatus.Unavailable -> STATUS_UNAVAILABLE
          // Saved as off: whether the next photo gets a position is checked again on return.
          PhotoLocationStatus.Off,
          PhotoLocationStatus.NextPhotoOnly -> STATUS_OFF
          PhotoLocationStatus.GalleryPhoto -> STATUS_GALLERY
        }
    val attached = status as? PhotoLocationStatus.Attached
    savedStateHandle[LATITUDE_KEY] = attached?.latitude
    savedStateHandle[LONGITUDE_KEY] = attached?.longitude
  }

  /** Forgets the position and times of the photo that leaves the preview, and stops its fetch. */
  private fun clearCapture() {
    locationJob?.cancel()
    locationJob = null
    fetchGeneration++
    takenAtMillis = 0L
    fetchStartedAtMillis = 0L
    PREVIEW_KEYS.forEach { savedStateHandle.remove<Any>(it) }
    local.update { it.copy(location = null, dateUnknown = false) }
  }

  /** Brings back the preview that was open when the process was killed, and its position. */
  private fun restorePreview() {
    val file = savedPhotoFile(PREVIEW_FILE_KEY)
    if (file == null || !file.isOnDisk()) {
      // Without its photo the position belongs to nothing.
      PREVIEW_KEYS.forEach { savedStateHandle.remove<Any>(it) }
      return
    }
    takenAtMillis = savedStateHandle.get<Long>(TAKEN_AT_KEY) ?: clock()
    fetchStartedAtMillis = savedStateHandle.get<Long>(FETCH_STARTED_AT_KEY) ?: takenAtMillis
    val dateUnknown = savedStateHandle.get<Boolean>(DATE_UNKNOWN_KEY) ?: false
    local.update { it.copy(preview = file, dateUnknown = dateUnknown) }
    val latitude = savedStateHandle.get<Double>(LATITUDE_KEY)
    val longitude = savedStateHandle.get<Double>(LONGITUDE_KEY)
    when (savedStateHandle.get<String>(LOCATION_STATUS_KEY)) {
      STATUS_ATTACHED ->
          setLocation(
              // A corrupt saved pair must not reach awaitCoordinates, which would then throw.
              if (latitude != null && longitude != null) {
                PhotoCoordinates.orNull(latitude, longitude)?.let {
                  PhotoLocationStatus.Attached(it.latitude, it.longitude)
                } ?: PhotoLocationStatus.Unavailable
              } else PhotoLocationStatus.Unavailable
          )
      STATUS_OFF -> setLocation(PhotoLocationStatus.Off)
      STATUS_GALLERY -> setLocation(PhotoLocationStatus.GalleryPhoto)
      STATUS_LOCATING -> {
        val budget = remainingBudget()
        if (budget > Duration.ZERO) {
          setLocation(PhotoLocationStatus.Locating)
          startLocationFetch(budget)
        } else setLocation(PhotoLocationStatus.Unavailable)
      }
      else -> setLocation(PhotoLocationStatus.Unavailable)
    }
  }

  private fun PhotoLocationResult.toStatus(): PhotoLocationStatus =
      when (this) {
        is PhotoLocationResult.Found ->
            PhotoLocationStatus.Attached(coordinates.latitude, coordinates.longitude)
        PhotoLocationResult.PermissionOff -> PhotoLocationStatus.Off
        PhotoLocationResult.Unavailable,
        PhotoLocationResult.TimedOut -> PhotoLocationStatus.Unavailable
      }

  private fun showStep(step: CameraStep) = local.update { it.copy(cameraStep = step) }

  private fun startCapture() {
    captureFile?.let(repository::discard)
    val file = repository.newPhotoFile()
    captureFile = file
    _effects.trySend(PhotosEffect.LaunchCamera(file))
  }

  /** Returns whether a photo was thrown away; nothing happens while it is being saved. */
  private fun closePreview(): Boolean {
    val current = local.value
    val file = current.preview ?: return false
    if (current.saving) return false
    repository.discard(file)
    clearCapture()
    local.update { it.copy(preview = null, saveFailed = false) }
    return true
  }

  private companion object {
    const val CAPTURE_FILE_KEY = "capture_file"
    const val AWAITING_SETTINGS_KEY = "awaiting_settings"
    const val PREVIEW_FILE_KEY = "preview_file"
    const val LOCATION_STATUS_KEY = "preview_location_status"
    const val LATITUDE_KEY = "preview_latitude"
    const val LONGITUDE_KEY = "preview_longitude"
    const val TAKEN_AT_KEY = "preview_taken_at"
    const val FETCH_STARTED_AT_KEY = "preview_fetch_started_at"
    const val DATE_UNKNOWN_KEY = "preview_date_unknown"
    val PREVIEW_KEYS =
        listOf(
            PREVIEW_FILE_KEY,
            LOCATION_STATUS_KEY,
            LATITUDE_KEY,
            LONGITUDE_KEY,
            TAKEN_AT_KEY,
            FETCH_STARTED_AT_KEY,
            DATE_UNKNOWN_KEY,
        )
    const val STATUS_LOCATING = "locating"
    const val STATUS_ATTACHED = "attached"
    const val STATUS_UNAVAILABLE = "unavailable"
    const val STATUS_OFF = "off"
    const val STATUS_GALLERY = "gallery"
    const val DAY_KEY = "selected_day"
    const val IMPORT_SOURCE_KEY = "import_source"
    const val IMPORT_FILE_KEY = "import_file"
    val IMPORT_KEYS = listOf(IMPORT_SOURCE_KEY, IMPORT_FILE_KEY)
  }
}
