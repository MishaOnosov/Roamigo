// AI assistance was used for implementation support.
package com.swent.roamigo.ui.photos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.photo.PhotoImporter
import com.swent.roamigo.model.photo.PhotoLocationResult
import com.swent.roamigo.model.photo.PhotoLocator
import com.swent.roamigo.model.photo.PhotoRepository
import com.swent.roamigo.ui.components.rememberNotImplementedAction
import kotlin.time.Duration

/**
 * The trip's photos on iOS. The gallery works; taking a photo and picking one from the library are
 * not available yet, and their buttons say so.
 */
@Composable
fun PhotosRoute(
    photoRepository: PhotoRepository,
    connectivityRepository: ConnectivityRepository,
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
                      locator = NoPhotoLocator,
                      importer = NoPhotoImporter,
                      currentUserId = currentUserId,
                      savedStateHandle = createSavedStateHandle(),
                  )
                }
              },
      )
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val notAvailable = rememberNotImplementedAction()
  PhotosStateContent(
      viewModel = viewModel,
      state = state,
      fileOf = photoRepository::fileOf,
      onTakePhotoClick = notAvailable,
      onAddFromGalleryClick = notAvailable,
      onOpenMap = onOpenMap,
      photographerNames = photographerNames,
      photographerNamesState = photographerNamesState,
      memberCount = memberCount,
      readOnly = readOnly,
      modifier = modifier,
  )
}

// Neither is reached while the camera and the picker are not available.
private object NoPhotoLocator : PhotoLocator {
  override suspend fun locate(timeout: Duration): PhotoLocationResult =
      PhotoLocationResult.Unavailable
}

private val NoPhotoImporter = PhotoImporter { _, _ ->
  throw UnsupportedOperationException("Picking photos is not available on iOS yet")
}
