// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.photo.PendingPhoto
import com.swent.roamigo.model.photo.PhotoFile
import com.swent.roamigo.model.photo.PhotoUploadStatus
import com.swent.roamigo.model.photo.TripPhoto
import com.swent.roamigo.model.time.DateFormatter
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.ic_social_add_photo
import com.swent.roamigo.shared.resources.ic_social_photo_camera
import com.swent.roamigo.shared.resources.photo_viewer_you
import com.swent.roamigo.shared.resources.photos_add_from_gallery
import com.swent.roamigo.shared.resources.photos_empty_description
import com.swent.roamigo.shared.resources.photos_empty_title
import com.swent.roamigo.shared.resources.photos_failed_offline_hint
import com.swent.roamigo.shared.resources.photos_failed_summary
import com.swent.roamigo.shared.resources.photos_filter_all
import com.swent.roamigo.shared.resources.photos_gallery_error
import com.swent.roamigo.shared.resources.photos_gallery_loading
import com.swent.roamigo.shared.resources.photos_import_cancel
import com.swent.roamigo.shared.resources.photos_importing
import com.swent.roamigo.shared.resources.photos_item_description
import com.swent.roamigo.shared.resources.photos_offline_empty
import com.swent.roamigo.shared.resources.photos_pending_error
import com.swent.roamigo.shared.resources.photos_retry
import com.swent.roamigo.shared.resources.photos_retry_all
import com.swent.roamigo.shared.resources.photos_status_failed
import com.swent.roamigo.shared.resources.photos_status_uploading
import com.swent.roamigo.shared.resources.photos_status_waiting
import com.swent.roamigo.shared.resources.photos_take_photo
import com.swent.roamigo.shared.resources.photos_title
import com.swent.roamigo.shared.resources.photos_uploaded_description
import com.swent.roamigo.shared.resources.photos_uploaded_on_map
import com.swent.roamigo.shared.resources.photos_uploading
import com.swent.roamigo.shared.resources.photos_waiting_offline
import com.swent.roamigo.shared.resources.photos_waiting_online
import com.swent.roamigo.shared.resources.social_trip_person_count
import com.swent.roamigo.shared.resources.social_trip_photo_count
import com.swent.roamigo.shared.resources.social_trip_photo_summary
import com.swent.roamigo.ui.components.TripActionButton
import com.swent.roamigo.ui.social.currentScreenLocale
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.theme.Success
import com.swent.roamigo.ui.theme.SuccessSurface
import com.swent.roamigo.ui.theme.Warning
import kotlin.time.Duration.Companion.days
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * The photos of a trip: the ones saved on this device and not uploaded yet, then the ones the trip
 * already has, and the ways to add a new one.
 *
 * @param fileOf the file holding a waiting photo, to show its thumbnail.
 * @param onAddFromGalleryClick invoked when the user wants to add a photo they already have.
 * @param onImportCancelClick invoked when the user gives up on the picked photo being read.
 * @param onDaySelect invoked with the day to show the photos of, or null for all of them.
 * @param onPhotoClick invoked with the id of an uploaded photo the user wants to see full screen.
 * @param onRetryAllClick invoked when the user asks to queue every failed photo again.
 * @param onPendingRetryClick invoked when the user asks to read the waiting photos again.
 * @param onGalleryRetryClick invoked when the user asks to read the uploaded photos again.
 * @param memberCount the trip's member count, shown with its photo count once both are known.
 * @param photographerNames the members' display names, keyed by user ID, to caption their photos.
 * @param photographerNamesState how far [photographerNames] has been read.
 * @param readOnly whether the trip has ended: no new photo can be added, but the ones still waiting
 *   on this device stay visible and can be retried, so that none is lost.
 */
@Composable
fun PhotosScreen(
    state: PhotosUiState,
    fileOf: (PendingPhoto) -> PhotoFile,
    onTakePhotoClick: () -> Unit,
    onAddFromGalleryClick: () -> Unit,
    onImportCancelClick: () -> Unit,
    onDaySelect: (LocalDate?) -> Unit,
    onRetryClick: (String) -> Unit,
    onRetryAllClick: () -> Unit,
    onPendingRetryClick: () -> Unit,
    onPhotoClick: (String) -> Unit,
    onGalleryRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
    memberCount: Int? = null,
    photographerNames: Map<String, String> = emptyMap(),
    photographerNamesState: PhotographerNamesState = PhotographerNamesState.LOADED,
    readOnly: Boolean = false,
) {
  Scaffold(
      modifier = modifier.testTag(PhotosTestTags.photos_screen),
      containerColor = MaterialTheme.colorScheme.background,
  ) { padding ->
    BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
      // In a short window, such as a landscape phone or one with large text, the camera moves up
      // beside the title and the
      // messages scroll with the photos, so that the photos keep some room.
      val compact = maxHeight < COMPACT_HEIGHT * LocalDensity.current.fontScale.coerceAtLeast(1f)
      val gridState = rememberLazyGridState()
      val status: @Composable () -> Unit = {
        if (state.days.isNotEmpty()) {
          DayFilters(
              state.days,
              state.selectedDay,
              onSelect = {
                // Another day is another list, so it starts from its top.
                gridState.requestScrollToItem(0)
                onDaySelect(it)
              },
          )
        }
        if (state.importing) ImportingRow(onImportCancelClick)
        PhotosBanner(state, canTakePhotos = !readOnly)
        FailedUploadsBanner(state, onRetryAllClick)
      }
      Column(
          Modifier.fillMaxSize()
              .padding(horizontal = Spacing.screenPadding, vertical = Spacing.medium),
          verticalArrangement = Arrangement.spacedBy(Spacing.medium),
      ) {
        PhotosHeader(
            state,
            memberCount,
            compact,
            onAddFromGalleryClick.takeUnless { readOnly },
            onTakePhotoClick.takeUnless { readOnly || !compact },
        )
        if (!compact) status()
        PhotosContent(
            state,
            fileOf,
            photographerNames,
            photographerNamesState,
            onRetryClick,
            onPendingRetryClick,
            onPhotoClick,
            onGalleryRetryClick,
            gridState,
            Modifier.weight(1f).fillMaxWidth(),
            header = status.takeIf { compact },
        )
        if (!readOnly && !compact) {
          TripActionButton(
              onClick = onTakePhotoClick,
              modifier = Modifier.testTag(PhotosTestTags.photos_take_photo),
              loading = state.importing,
          ) {
            Icon(vectorResource(Res.drawable.ic_social_photo_camera), contentDescription = null)
            Text(
                stringResource(Res.string.photos_take_photo),
                modifier = Modifier.padding(start = Spacing.small),
            )
          }
        }
      }
    }
  }
}

private val COMPACT_HEIGHT = 420.dp

/**
 * The title, the counts once they are known, and the ways to add a photo that fit beside them.
 *
 * @param onAddFromGalleryClick null when photos cannot be added.
 * @param onTakePhotoClick null when the camera is offered elsewhere, or not at all.
 */
@Composable
private fun PhotosHeader(
    state: PhotosUiState,
    memberCount: Int?,
    compact: Boolean,
    onAddFromGalleryClick: (() -> Unit)?,
    onTakePhotoClick: (() -> Unit)?,
) {
  val photoCount = state.photoCount
  Row(
      Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(Spacing.small),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
      Text(
          stringResource(Res.string.photos_title),
          modifier = Modifier.testTag(PhotosTestTags.photos_title).semantics { heading() },
          style =
              if (compact) MaterialTheme.typography.titleMedium
              else MaterialTheme.typography.titleLarge,
          maxLines = if (compact) 1 else 2,
          overflow = TextOverflow.Ellipsis,
      )
      if (photoCount != null && memberCount != null) {
        Text(
            stringResource(
                Res.string.social_trip_photo_summary,
                pluralStringResource(Res.plurals.social_trip_photo_count, photoCount, photoCount),
                pluralStringResource(
                    Res.plurals.social_trip_person_count,
                    memberCount,
                    memberCount,
                ),
            ),
            modifier = Modifier.testTag(PhotosTestTags.photos_summary),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    onAddFromGalleryClick?.let {
      FilledTonalIconButton(
          onClick = it,
          enabled = !state.importing,
          modifier = Modifier.size(48.dp).testTag(PhotosTestTags.photos_add_from_gallery),
          colors =
              IconButtonDefaults.filledTonalIconButtonColors(
                  containerColor = MaterialTheme.colorScheme.surfaceVariant,
                  contentColor = MaterialTheme.colorScheme.onSurface,
              ),
      ) {
        Icon(
            vectorResource(Res.drawable.ic_social_add_photo),
            contentDescription = stringResource(Res.string.photos_add_from_gallery),
        )
      }
    }
    onTakePhotoClick?.let {
      FilledIconButton(
          onClick = it,
          enabled = !state.importing,
          modifier = Modifier.size(48.dp).testTag(PhotosTestTags.photos_take_photo),
      ) {
        Icon(
            vectorResource(Res.drawable.ic_social_photo_camera),
            contentDescription = stringResource(Res.string.photos_take_photo),
        )
      }
    }
  }
}

/** One chip for all the photos and one per day that has some, of which one is selected. */
@Composable
private fun DayFilters(
    days: List<LocalDate>,
    selected: LocalDate?,
    onSelect: (LocalDate?) -> Unit,
) {
  val locale = currentScreenLocale()
  // Gallery photos may be older than the trip, so the year is told as soon as there are several.
  val severalYears = days.first().year != days.last().year
  val formatter =
      remember(locale, severalYears) {
        val skeleton = if (severalYears) "yMMMd" else "EEEMMMd"
        DateFormatter.ofPattern(
            localizedDatePattern(locale, skeleton),
            locale,
        )
      }
  val listState = rememberLazyListState()
  val selectedIndex = days.indexOf(selected)
  LaunchedEffect(selectedIndex) {
    // The chip before the selected one stays in view, to show that there are others. The index of a
    // day in the row is one more than in the list, because of the first chip.
    listState.animateScrollToItem(selectedIndex.coerceAtLeast(0))
  }
  LazyRow(
      state = listState,
      modifier = Modifier.fillMaxWidth().testTag(PhotosTestTags.photos_filters).selectableGroup(),
      horizontalArrangement = Arrangement.spacedBy(Spacing.small),
  ) {
    item(key = "all") {
      FilterChoice(
          stringResource(Res.string.photos_filter_all),
          selected == null,
          PhotosTestTags.photos_filter_all,
      ) {
        onSelect(null)
      }
    }
    items(days, key = { it.toEpochDays() }) { day ->
      FilterChoice(
          formatter.format(day),
          day == selected,
          PhotosTestTags.photos_filter_day_prefix + day,
      ) {
        onSelect(day)
      }
    }
  }
}

@Composable
private fun FilterChoice(text: String, selected: Boolean, tag: String, onClick: () -> Unit) {
  FilterChip(
      selected = selected,
      onClick = onClick,
      label = { Text(text, style = MaterialTheme.typography.labelMedium) },
      modifier = Modifier.testTag(tag),
      shape = CircleShape,
      border = null,
      colors =
          FilterChipDefaults.filterChipColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant,
              labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
              selectedContainerColor = MaterialTheme.colorScheme.primary,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
          ),
  )
}

/** Shown while the picked photo is read, which takes long when it is only kept in the cloud. */
@Composable
private fun ImportingRow(onCancelClick: () -> Unit) {
  Row(
      Modifier.fillMaxWidth().testTag(PhotosTestTags.photos_importing),
      horizontalArrangement = Arrangement.spacedBy(Spacing.small),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
    Text(
        stringResource(Res.string.photos_importing),
        modifier = Modifier.weight(1f),
        style = MaterialTheme.typography.bodyMedium,
    )
    TextButton(
        onClick = onCancelClick,
        modifier = Modifier.heightIn(min = 48.dp).testTag(PhotosTestTags.photos_import_cancel),
    ) {
      Text(stringResource(Res.string.photos_import_cancel))
    }
  }
}

/** The colour of a photo that is on its way, readable as text on the current background. */
@Composable private fun uploadingColor(): Color = if (isDarkScheme()) SuccessSurface else Success

/** The colour of a photo that is still to be sent, readable as text on the current background. */
@Composable
private fun waitingColor(): Color =
    if (isDarkScheme()) MaterialTheme.colorScheme.secondary else Warning

// Success and Warning have no dark version in the theme, and are too dark on its background.
@Composable private fun isDarkScheme() = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** Summarises the photos that failed to upload, with one action to retry them all. */
@Composable
private fun FailedUploadsBanner(state: PhotosUiState, onRetryAllClick: () -> Unit) {
  val failed = state.photos.filter { it.status == PhotoUploadStatus.FAILED }
  if (failed.isEmpty()) return
  Surface(
      modifier = Modifier.fillMaxWidth().testTag(PhotosTestTags.photos_failed_banner),
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Row(
        Modifier.padding(horizontal = 14.dp, vertical = Spacing.small),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            pluralStringResource(Res.plurals.photos_failed_summary, failed.size, failed.size),
            style = MaterialTheme.typography.titleSmall,
        )
        if (!state.isOnline) {
          Text(
              stringResource(Res.string.photos_failed_offline_hint),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      OutlinedButton(
          onClick = onRetryAllClick,
          modifier = Modifier.heightIn(min = 48.dp).testTag(PhotosTestTags.photos_retry_all),
      ) {
        Text(stringResource(Res.string.photos_retry_all))
      }
    }
  }
}

/**
 * Tells whether the photos are waiting for a connection, being uploaded, or nothing is pending.
 * Failed photos are not counted: the list shows them with their own retry.
 *
 * @param canTakePhotos whether new photos can be taken, the only ones the offline notice is about.
 */
@Composable
private fun PhotosBanner(state: PhotosUiState, canTakePhotos: Boolean) {
  val pending = state.photos.filter { it.status != PhotoUploadStatus.FAILED }
  val count = pending.size
  val uploading = pending.any { it.status == PhotoUploadStatus.UPLOADING }
  val (text, color) =
      when {
        count == 0 && !state.isOnline && canTakePhotos ->
            stringResource(Res.string.photos_offline_empty) to waitingColor()
        count == 0 -> return
        !state.isOnline ->
            pluralStringResource(Res.plurals.photos_waiting_offline, count, count) to waitingColor()
        uploading ->
            pluralStringResource(Res.plurals.photos_uploading, count, count) to uploadingColor()
        else ->
            pluralStringResource(Res.plurals.photos_waiting_online, count, count) to waitingColor()
      }
  Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
      Box(Modifier.size(8.dp).background(color, CircleShape))
      Text(
          text,
          modifier = Modifier.testTag(PhotosTestTags.photos_banner),
          style = MaterialTheme.typography.labelMedium,
          color = color,
      )
    }
    if (uploading && state.isOnline) {
      LinearProgressIndicator(
          Modifier.fillMaxWidth().testTag(PhotosTestTags.photos_progress),
          color = color,
          trackColor = MaterialTheme.colorScheme.surfaceVariant,
      )
    }
  }
}

@Composable
private fun EmptyPhotos() {
  Column(
      Modifier.testTag(PhotosTestTags.photos_empty),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(Spacing.small),
  ) {
    Text(
        stringResource(Res.string.photos_empty_title),
        style = MaterialTheme.typography.titleLarge,
    )
    Text(
        stringResource(Res.string.photos_empty_description),
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun GalleryLoading() {
  Column(
      Modifier.testTag(PhotosTestTags.photos_gallery_loading),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(Spacing.small),
  ) {
    CircularProgressIndicator()
    Text(
        stringResource(Res.string.photos_gallery_loading),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun PhotosContent(
    state: PhotosUiState,
    fileOf: (PendingPhoto) -> PhotoFile,
    photographerNames: Map<String, String>,
    photographerNamesState: PhotographerNamesState,
    onRetryClick: (String) -> Unit,
    onPendingRetryClick: () -> Unit,
    onPhotoClick: (String) -> Unit,
    onGalleryRetryClick: () -> Unit,
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
) {
  if (
      state.photos.isEmpty() &&
          state.uploaded.isEmpty() &&
          !state.galleryFailed &&
          !state.pendingFailed
  ) {
    Column(
        modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      header?.invoke()
      if (state.galleryLoading) GalleryLoading() else EmptyPhotos()
    }
    return
  }
  LazyVerticalGrid(
      columns = GridCells.Fixed(2),
      state = gridState,
      modifier = modifier,
      verticalArrangement = Arrangement.spacedBy(Spacing.large),
      horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
  ) {
    if (header != null) {
      item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) { header() }
      }
    }
    if (state.pendingFailed) {
      item(key = "pending-error", span = { GridItemSpan(maxLineSpan) }) {
        ReadError(
            Res.string.photos_pending_error,
            PhotosTestTags.photos_pending_error,
            PhotosTestTags.photos_pending_retry,
            onPendingRetryClick,
        )
      }
    }
    items(state.visiblePhotos, key = { "pending-${it.id}" }) { photo ->
      PendingTile(photo, fileOf(photo), onRetryClick)
    }
    if (state.galleryLoading && state.uploaded.isEmpty()) {
      item(key = "gallery-loading", span = { GridItemSpan(maxLineSpan) }) { GalleryLoading() }
    }
    if (state.galleryFailed) {
      item(key = "gallery-error", span = { GridItemSpan(maxLineSpan) }) {
        ReadError(
            Res.string.photos_gallery_error,
            PhotosTestTags.photos_gallery_error,
            PhotosTestTags.photos_gallery_retry,
            onGalleryRetryClick,
        )
      }
    }
    items(state.visibleUploaded, key = { "uploaded-${it.id}" }) { photo ->
      UploadedTile(
          photo,
          photographerText(
              photo.uploadedBy,
              state.currentUserId,
              photographerNames,
              photographerNamesState,
          ),
          onPhotoClick,
      )
    }
  }
}

/** Says that photos could not be read, with a button to read them again. */
@Composable
private fun ReadError(
    message: StringResource,
    messageTag: String,
    retryTag: String,
    onRetryClick: () -> Unit,
) {
  Row(
      Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
        stringResource(message),
        modifier = Modifier.weight(1f).testTag(messageTag),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
    )
    TextButton(onClick = onRetryClick, modifier = Modifier.testTag(retryTag)) {
      Text(stringResource(Res.string.photos_retry))
    }
  }
}

@Composable
private fun UploadedTile(photo: TripPhoto, photographer: String, onClick: (String) -> Unit) {
  val time = photo.takenAtText()
  Column(
      Modifier.clickable { onClick(photo.id) }
          .testTag(PhotosTestTags.photos_uploaded_prefix + photo.id),
      verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    TripPhotoImage(
        photo = photo,
        contentDescription = stringResource(Res.string.photos_uploaded_description, time),
        modifier = Modifier.photoTile(),
    )
    TileCaption(photographer) {
      Text(
          if (photo.position == null) time
          else stringResource(Res.string.photos_uploaded_on_map, time),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

/** Who took the photo, over [details]. */
@Composable
private fun TileCaption(photographer: String, details: @Composable () -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
    Text(
        photographer,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    details()
  }
}

@Composable
private fun Modifier.photoTile() =
    fillMaxWidth()
        .height(120.dp)
        .clip(MaterialTheme.shapes.small)
        // Seen until the photo is decoded, or when its file cannot be.
        .background(MaterialTheme.colorScheme.surfaceVariant)

/** A photo of the signed-in user that the server does not have yet. */
@Composable
private fun PendingTile(photo: PendingPhoto, file: PhotoFile, onRetryClick: (String) -> Unit) {
  val time = remember(photo.takenAtMillis) { photoTimeText(photo.takenAtMillis) }
  val (statusRes, color) =
      when (photo.status) {
        PhotoUploadStatus.WAITING -> Res.string.photos_status_waiting to waitingColor()
        PhotoUploadStatus.UPLOADING -> Res.string.photos_status_uploading to uploadingColor()
        PhotoUploadStatus.FAILED ->
            Res.string.photos_status_failed to MaterialTheme.colorScheme.error
      }
  Column(
      Modifier.testTag(PhotosTestTags.photos_item_prefix + photo.id),
      verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    PhotoFileImage(
        file = file,
        contentDescription = stringResource(Res.string.photos_item_description, time),
        modifier = Modifier.photoTile(),
        alpha = if (photo.status == PhotoUploadStatus.UPLOADING) 0.75f else 0.55f,
    )
    TileCaption(stringResource(Res.string.photo_viewer_you)) {
      Text(
          stringResource(statusRes, time),
          modifier = Modifier.testTag(PhotosTestTags.photos_status_prefix + photo.id),
          style = MaterialTheme.typography.bodySmall,
          color = color,
      )
    }
    if (photo.status == PhotoUploadStatus.FAILED) {
      TextButton(
          onClick = { onRetryClick(photo.id) },
          modifier =
              Modifier.heightIn(min = 48.dp).testTag(PhotosTestTags.photos_retry_prefix + photo.id),
      ) {
        Text(stringResource(Res.string.photos_retry))
      }
    }
  }
}
