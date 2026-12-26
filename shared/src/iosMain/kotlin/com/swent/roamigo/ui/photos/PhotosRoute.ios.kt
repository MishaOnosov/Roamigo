// AI assistance was used for implementation support.
package com.swent.roamigo.ui.photos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.swent.roamigo.device.hasCameraPermission
import com.swent.roamigo.device.openAppSettings
import com.swent.roamigo.device.openCamera
import com.swent.roamigo.device.openPhotoPicker
import com.swent.roamigo.device.requestCameraPermission
import com.swent.roamigo.device.showMessage
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.location.LocationRepository
import com.swent.roamigo.model.photo.CorePhotoLocator
import com.swent.roamigo.model.photo.FilePhotoImporter
import com.swent.roamigo.model.photo.PhotoRepository
import com.swent.roamigo.model.photo.writeCompressedPhoto
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.device_ok
import com.swent.roamigo.shared.resources.photos_import_failed
import com.swent.roamigo.shared.resources.photos_import_too_large
import com.swent.roamigo.shared.resources.photos_no_camera
import com.swent.roamigo.shared.resources.photos_retry_failed
import com.swent.roamigo.ui.trip.TripBackHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/**
 * The trip's photos on iOS: the shared gallery, connected to the system camera, photo picker and
 * settings.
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
) {
  val viewModel =
      viewModel(
          PhotosViewModel::class,
          key = "photos-$tripId-$currentUserId",
          factory =
              viewModelFactory {
                initializer {
                  PhotosViewModel(
                      repository = photoRepository,
                      connectivity = connectivityRepository,
                      tripId = tripId,
                      locator = CorePhotoLocator(locationRepository),
                      importer = FilePhotoImporter,
                      currentUserId = currentUserId,
                      savedStateHandle = createSavedStateHandle(),
                  )
                }
              },
      )
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val scope = rememberCoroutineScope()

  suspend fun tell(message: StringResource) {
    showMessage(getString(message), getString(Res.string.device_ok))
  }

  LaunchedEffect(viewModel) {
    viewModel.effects.collect { effect ->
      when (effect) {
        PhotosEffect.RequestCameraPermission ->
            // iOS asks only once, so a refusal can only be changed in Settings.
            viewModel.onCameraPermissionResult(
                requestCameraPermission(),
                shouldShowRationale = false,
            )
        is PhotosEffect.LaunchCamera -> {
          val opened = openCamera { image ->
            scope.launch {
              val written =
                  image != null &&
                      withContext(Dispatchers.IO) {
                        runCatching { writeCompressedPhoto(image, effect.file.path) }.isSuccess
                      }
              if (image != null && !written) tell(Res.string.photos_import_failed)
              viewModel.onPictureTaken(written)
            }
          }
          if (!opened) {
            viewModel.onCameraUnavailable()
            tell(Res.string.photos_no_camera)
          }
        }
        PhotosEffect.PickPhoto -> openPhotoPicker(viewModel::onPhotoPicked)
        is PhotosEffect.ImportFailed ->
            tell(
                if (effect.tooLarge) Res.string.photos_import_too_large
                else Res.string.photos_import_failed
            )
        PhotosEffect.RetryFailed -> tell(Res.string.photos_retry_failed)
        PhotosEffect.OpenSettings -> openAppSettings()
      }
    }
  }

  LaunchedEffect(viewModel, state.preview) {
    viewModel.onLocationPermissionChecked(locationRepository.hasLocationPermission())
  }
  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    viewModel.onLocationPermissionChecked(locationRepository.hasLocationPermission())
    viewModel.onScreenResumed(hasCameraPermission())
  }
  TripBackHandler(enabled = state.preview != null) { viewModel.onPreviewClosed() }

  PhotosStateContent(
      viewModel = viewModel,
      state = state,
      fileOf = photoRepository::fileOf,
      onTakePhotoClick = { viewModel.onTakePhotoClick(hasCameraPermission()) },
      onAddFromGalleryClick = viewModel::onAddFromGalleryClick,
      onOpenMap = onOpenMap,
      photographerNames = photographerNames,
      photographerNamesState = photographerNamesState,
      memberCount = memberCount,
      readOnly = readOnly,
      modifier = modifier,
  )
}
