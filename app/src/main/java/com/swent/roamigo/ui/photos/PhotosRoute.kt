// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui.photos

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.swent.roamigo.R
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.location.LocationRepository
import com.swent.roamigo.model.photo.ContentPhotoImporter
import com.swent.roamigo.model.photo.DefaultPhotoLocator
import com.swent.roamigo.model.photo.PhotoImporter
import com.swent.roamigo.model.photo.PhotoRepository
import java.io.File

/**
 * Obtains [PhotosViewModel] for [tripId] and connects it to the permission dialog, camera, photo
 * picker and system settings.
 *
 * @param locationRepository only read to tag photos; this screen never asks for the permission.
 * @param tripId identifier of the trip whose photos are shown.
 * @param currentUserId identifier of the signed-in user, or null when signed out.
 * @param onOpenMap switches the trip to its Map tab; this screen never asks for the location
 *   permission itself.
 * @param memberCount the trip's member count, shown with its photo count, or null until known.
 * @param photographerNames the members' display names, keyed by user ID, to credit their photos.
 * @param photographerNamesState how far [photographerNames] has been read.
 * @param photoImporter copies a photo picked from the gallery into the app.
 * @param photoUri provides the content URI handed to the external camera for a capture file.
 */
@Composable
fun PhotosRoute(
    photoRepository: PhotoRepository,
    connectivityRepository: ConnectivityRepository,
    locationRepository: LocationRepository,
    tripId: String,
    currentUserId: String?,
    onOpenMap: () -> Unit,
    photographerNames: Map<String, String>,
    photographerNamesState: PhotographerNamesState,
    modifier: Modifier = Modifier,
    memberCount: Int? = null,
    readOnly: Boolean = false,
    photoImporter: PhotoImporter = rememberPhotoImporter(),
    photoUri: (File) -> Uri = rememberPhotoUri(),
) {
  val viewModel =
      viewModel(
          PhotosViewModel::class,
          key = "photos-$tripId-$currentUserId",
          factory =
              photosViewModelFactory(
                  photoRepository,
                  connectivityRepository,
                  locationRepository,
                  photoImporter,
                  tripId,
                  currentUserId,
              ),
      )
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val activity = LocalActivity.current

  val cameraLauncher =
      rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        viewModel.onPictureTaken(taken)
      }
  // Registered with a saved key, so a pick made after the app was killed still arrives here.
  // Held while the actions are closed: after the app was killed the pick arrives before the trip
  // has
  // loaded. A trip that has ended never opens them again, so its pick is never read.
  var pendingPick by rememberSaveable { mutableStateOf<String?>(null) }
  val pickerLauncher =
      rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        pendingPick = uri?.toString()
      }
  LaunchedEffect(pendingPick, readOnly) {
    val pick = pendingPick
    if (pick != null && !readOnly) {
      pendingPick = null
      viewModel.onPhotoPicked(pick)
    }
  }
  val permissionLauncher =
      rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // Asked after the answer: only then does the system tell a refusal it will repeat from one
        // that is final.
        val canAskAgain =
            activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.CAMERA,
                )
        viewModel.onCameraPermissionResult(granted, canAskAgain)
      }

  LaunchedEffect(viewModel) {
    viewModel.effects.collect { effect ->
      when (effect) {
        PhotosEffect.RequestCameraPermission ->
            permissionLauncher.launch(Manifest.permission.CAMERA)
        is PhotosEffect.LaunchCamera ->
            try {
              cameraLauncher.launch(photoUri(effect.file))
            } catch (_: ActivityNotFoundException) {
              // The camera is optional in the manifest, so a device may have no app to take photos.
              viewModel.onCameraUnavailable()
              Toast.makeText(context, R.string.photos_no_camera, Toast.LENGTH_LONG).show()
            }
        PhotosEffect.PickPhoto ->
            try {
              pickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            } catch (_: ActivityNotFoundException) {
              Toast.makeText(context, R.string.photos_no_picker, Toast.LENGTH_LONG).show()
            }
        is PhotosEffect.ImportFailed ->
            Toast.makeText(
                    context,
                    if (effect.tooLarge) R.string.photos_import_too_large
                    else R.string.photos_import_failed,
                    Toast.LENGTH_LONG,
                )
                .show()
        PhotosEffect.RetryFailed ->
            Toast.makeText(context, R.string.photos_retry_failed, Toast.LENGTH_LONG).show()
        PhotosEffect.OpenSettings ->
            try {
              context.startActivity(
                  Intent(
                      Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                      Uri.fromParts("package", context.packageName, null),
                  )
              )
            } catch (_: ActivityNotFoundException) {
              // Some devices have no app that handles this screen, e.g. a restricted profile. The
              // general settings are not a fallback: on such a device they are restricted too, and
              // the message tells the user where to allow the camera.
              viewModel.onSettingsUnavailable()
              Toast.makeText(context, R.string.photos_no_settings, Toast.LENGTH_LONG).show()
            }
      }
    }
  }

  // The map tab, where the permission is asked, leaves this screen composed out, not paused.
  LaunchedEffect(viewModel, state.preview) {
    viewModel.onLocationPermissionChecked(locationRepository.hasLocationPermission())
  }

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    viewModel.onLocationPermissionChecked(locationRepository.hasLocationPermission())
    viewModel.onScreenResumed(
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
    )
  }

  BackHandler(enabled = state.preview != null) { viewModel.onPreviewClosed() }

  val preview = state.preview
  val viewing = state.viewing
  if (preview != null) {
    PhotoPreview(
        file = preview,
        isOnline = state.isOnline,
        saving = state.saving,
        saveFailed = state.saveFailed,
        location = state.previewLocation,
        onSave = viewModel::onSave,
        onRetake = viewModel::onRetake,
        onClose = viewModel::onPreviewClosed,
        onOpenMap = onOpenMap,
        fromGallery = state.previewFromGallery,
        dateUnknown = state.previewDateUnknown,
        modifier = modifier,
    )
  } else if (viewing != null) {
    PhotoViewer(
        photo = viewing,
        currentUserId = state.currentUserId,
        onClose = viewModel::onViewerClosed,
        modifier = modifier,
        photographerName = photographerNames[viewing.uploadedBy],
        photographerNamesState = photographerNamesState,
    )
  } else {
    PhotosScreen(
        state = state,
        fileOf = photoRepository::fileOf,
        onTakePhotoClick = {
          viewModel.onTakePhotoClick(
              ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                  PackageManager.PERMISSION_GRANTED
          )
        },
        onAddFromGalleryClick = viewModel::onAddFromGalleryClick,
        onImportCancelClick = viewModel::onImportCancelled,
        onDaySelect = viewModel::onDaySelected,
        onRetryClick = viewModel::onRetry,
        onRetryAllClick = viewModel::onRetryAll,
        onPendingRetryClick = viewModel::onPendingRetry,
        onPhotoClick = viewModel::onPhotoClick,
        onGalleryRetryClick = viewModel::onGalleryRetry,
        memberCount = memberCount,
        photographerNames = photographerNames,
        photographerNamesState = photographerNamesState,
        readOnly = readOnly,
        modifier = modifier,
    )
  }
  CameraPermissionSheet(
      step = state.cameraStep,
      onContinue = viewModel::onRationaleContinue,
      onOpenSettings = viewModel::onOpenSettings,
      onDismiss = viewModel::onStepDismissed,
  )
}

private fun photosViewModelFactory(
    photoRepository: PhotoRepository,
    connectivityRepository: ConnectivityRepository,
    locationRepository: LocationRepository,
    photoImporter: PhotoImporter,
    tripId: String,
    currentUserId: String?,
) = viewModelFactory {
  initializer {
    PhotosViewModel(
        repository = photoRepository,
        connectivity = connectivityRepository,
        tripId = tripId,
        locator = DefaultPhotoLocator(locationRepository),
        importer = photoImporter,
        currentUserId = currentUserId,
        savedStateHandle = createSavedStateHandle(),
    )
  }
}

/** Returns a function that turns a file into a content URI that the camera app may write to. */
@Composable
internal fun rememberPhotoUri(): (File) -> Uri {
  val context = LocalContext.current
  return remember(context) {
    { file -> FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file) }
  }
}

@Composable
internal fun rememberPhotoImporter(): PhotoImporter {
  // The view model outlives the activity, so it is only given the application's resolver.
  val context = LocalContext.current.applicationContext
  return remember(context) { ContentPhotoImporter(context.contentResolver) }
}
