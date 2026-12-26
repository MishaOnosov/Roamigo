// AI assistance was used for implementation support.
package com.swent.roamigo.ui.photos

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.swent.roamigo.model.photo.PendingPhoto
import com.swent.roamigo.model.photo.PhotoFile

/**
 * The part of the Photos destination every platform shares: the preview, the viewer or the gallery
 * that [state] asks for, and the camera permission sheet.
 *
 * The platform's route owns the camera, the picker, the permission and the settings, which it
 * reaches through [onTakePhotoClick], [onAddFromGalleryClick] and the ViewModel's effects.
 */
@Composable
fun PhotosStateContent(
    viewModel: PhotosViewModel,
    state: PhotosUiState,
    fileOf: (PendingPhoto) -> PhotoFile,
    onTakePhotoClick: () -> Unit,
    onAddFromGalleryClick: () -> Unit,
    onOpenMap: () -> Unit,
    photographerNames: Map<String, String>,
    photographerNamesState: PhotographerNamesState,
    modifier: Modifier = Modifier,
    memberCount: Int? = null,
    readOnly: Boolean = false,
) {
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
        fileOf = fileOf,
        onTakePhotoClick = onTakePhotoClick,
        onAddFromGalleryClick = onAddFromGalleryClick,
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
