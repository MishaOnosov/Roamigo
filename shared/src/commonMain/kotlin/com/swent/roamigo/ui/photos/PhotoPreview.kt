// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.photo.PhotoFile
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.ic_social_close
import com.swent.roamigo.shared.resources.ic_social_photo_camera
import com.swent.roamigo.shared.resources.ic_social_photo_library
import com.swent.roamigo.shared.resources.photo_preview_cancel
import com.swent.roamigo.shared.resources.photo_preview_choose_another
import com.swent.roamigo.shared.resources.photo_preview_date_unknown
import com.swent.roamigo.shared.resources.photo_preview_description
import com.swent.roamigo.shared.resources.photo_preview_from_gallery
import com.swent.roamigo.shared.resources.photo_preview_gallery_description
import com.swent.roamigo.shared.resources.photo_preview_note_offline
import com.swent.roamigo.shared.resources.photo_preview_note_online
import com.swent.roamigo.shared.resources.photo_preview_offline
import com.swent.roamigo.shared.resources.photo_preview_retake
import com.swent.roamigo.shared.resources.photo_preview_save_failed
import com.swent.roamigo.shared.resources.photo_preview_save_offline
import com.swent.roamigo.shared.resources.photo_preview_save_online
import com.swent.roamigo.shared.resources.photo_preview_share_gallery
import com.swent.roamigo.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * The photo just taken, to keep or retake. Offline, it says the photo will only be saved on this
 * phone for now, so the user is not surprised that nobody sees it yet.
 *
 * @param file the photo taken or picked.
 * @param isOnline whether the device can reach the internet.
 * @param saving whether the photo is being saved; the buttons wait for it.
 * @param saveFailed whether the last attempt to save failed.
 * @param location the photo's location status, or null to show none.
 * @param fromGallery whether [file] was picked from the gallery rather than taken now.
 * @param dateUnknown whether the gallery photo has no readable capture date, which saving replaces
 *   with today's.
 * @param onRetake opens the camera again, or the photo picker for a gallery photo.
 * @param onOpenMap opens the trip's Map tab, where location can be turned on.
 */
@Composable
fun PhotoPreview(
    file: PhotoFile,
    isOnline: Boolean,
    saving: Boolean,
    saveFailed: Boolean,
    location: PhotoLocationStatus?,
    onSave: () -> Unit,
    onRetake: () -> Unit,
    onClose: () -> Unit,
    onOpenMap: () -> Unit,
    modifier: Modifier = Modifier,
    fromGallery: Boolean = false,
    dateUnknown: Boolean = false,
) {
  BoxWithConstraints(
      modifier.fillMaxSize().background(Color.Black).testTag(PhotosTestTags.photo_preview)
  ) {
    PhotoFileImage(
        file = file,
        contentDescription =
            stringResource(
                if (fromGallery) Res.string.photo_preview_gallery_description
                else Res.string.photo_preview_description
            ),
        modifier = Modifier.fillMaxSize().testTag(PhotosTestTags.photo_preview_image),
    )
    if (maxHeight < COMPACT_HEIGHT) {
      CompactOverlay(
          isOnline = isOnline,
          saving = saving,
          saveFailed = saveFailed,
          location = location,
          fromGallery = fromGallery,
          dateUnknown = dateUnknown,
          onSave = onSave,
          onRetake = onRetake,
          onClose = onClose,
          onOpenMap = onOpenMap,
      )
    } else {
      Column(
          Modifier.fillMaxSize().safeDrawingPadding().padding(Spacing.large),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(Spacing.medium),
      ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(Modifier.weight(1f)) {
            if (!isOnline) OfflinePill() else if (fromGallery) GalleryPill()
          }
          CloseButton(saving, onClose)
        }
        // The messages scroll when large text leaves too little room, so that they never cover
        // the actions.
        Box(Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
          Column(
              Modifier.verticalScroll(rememberScrollState()),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(Spacing.medium),
          ) {
            StatusPills(
                isOnline,
                saving,
                saveFailed,
                location,
                fromGallery,
                dateUnknown,
                onOpenMap,
                onRetake,
            )
          }
        }
        SaveButton(
            isOnline,
            saving,
            fromGallery,
            onSave,
            Modifier.fillMaxWidth().heightIn(min = 50.dp),
        )
        RetakeButton(
            saving,
            fromGallery,
            onRetake,
            Modifier.fillMaxWidth().heightIn(min = 52.dp),
        )
      }
    }
  }
}

/**
 * The preview in a window too short for the stacked layout, such as a landscape phone under the
 * trip's bars: the messages wrap in one band beside Cancel, and the actions sit side by side.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompactOverlay(
    isOnline: Boolean,
    saving: Boolean,
    saveFailed: Boolean,
    location: PhotoLocationStatus?,
    fromGallery: Boolean,
    dateUnknown: Boolean,
    onSave: () -> Unit,
    onRetake: () -> Unit,
    onClose: () -> Unit,
    onOpenMap: () -> Unit,
) {
  Column(
      Modifier.fillMaxSize().safeDrawingPadding().padding(Spacing.small),
      verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
      FlowRow(
          Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(Spacing.small),
          verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
      ) {
        if (!isOnline) OfflinePill() else if (fromGallery) GalleryPill()
        StatusPills(
            isOnline,
            saving,
            saveFailed,
            location,
            fromGallery,
            dateUnknown,
            onOpenMap,
            onRetake,
        )
      }
      CloseButton(saving, onClose)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
      SaveButton(
          isOnline,
          saving,
          fromGallery,
          onSave,
          Modifier.weight(1f).heightIn(min = 48.dp),
      )
      RetakeButton(saving, fromGallery, onRetake, Modifier.weight(1f).heightIn(min = 48.dp))
    }
  }
}

@Composable
private fun OfflinePill() {
  Pill(stringResource(Res.string.photo_preview_offline), PhotosTestTags.photo_preview_offline)
}

@Composable
private fun GalleryPill() {
  Pill(
      stringResource(Res.string.photo_preview_from_gallery),
      PhotosTestTags.photo_preview_from_gallery,
  )
}

/** The location status, what saving will do, and the last failure, if any. */
@Composable
private fun StatusPills(
    isOnline: Boolean,
    saving: Boolean,
    saveFailed: Boolean,
    location: PhotoLocationStatus?,
    fromGallery: Boolean,
    dateUnknown: Boolean,
    onOpenMap: () -> Unit,
    onRetake: () -> Unit,
) {
  if (dateUnknown) {
    Pill(
        stringResource(Res.string.photo_preview_date_unknown),
        PhotosTestTags.photo_preview_date_unknown,
    )
  }
  location?.let { PhotoLocationPill(it, onOpenMap, onRetake, enabled = !saving) }
  // The button that shares a gallery photo already says what the online note would.
  if (!fromGallery || !isOnline) {
    Pill(
        stringResource(
            if (isOnline) Res.string.photo_preview_note_online
            else Res.string.photo_preview_note_offline
        ),
        PhotosTestTags.photo_preview_note,
    )
  }
  if (saveFailed) {
    Pill(
        stringResource(Res.string.photo_preview_save_failed),
        PhotosTestTags.photo_preview_error,
        color = MaterialTheme.colorScheme.error,
    )
  }
}

// A labelled button on a dark pill: a bare cross disappears on a bright photo.
@Composable
private fun CloseButton(saving: Boolean, onClose: () -> Unit) {
  TextButton(
      onClick = onClose,
      modifier = Modifier.testTag(PhotosTestTags.photo_preview_close),
      enabled = !saving,
      colors =
          ButtonDefaults.textButtonColors(
              containerColor = Color.Black.copy(alpha = 0.5f),
              contentColor = Color.White,
              disabledContainerColor = Color.Black.copy(alpha = 0.3f),
              disabledContentColor = Color.White.copy(alpha = 0.5f),
          ),
  ) {
    Icon(vectorResource(Res.drawable.ic_social_close), contentDescription = null)
    Text(
        stringResource(Res.string.photo_preview_cancel),
        modifier = Modifier.padding(start = Spacing.small),
    )
  }
}

@Composable
private fun SaveButton(
    isOnline: Boolean,
    saving: Boolean,
    fromGallery: Boolean,
    onSave: () -> Unit,
    modifier: Modifier,
) {
  Button(
      onClick = onSave,
      enabled = !saving,
      modifier = modifier.testTag(PhotosTestTags.photo_preview_save),
      shape = MaterialTheme.shapes.small,
  ) {
    Icon(
        vectorResource(
            if (fromGallery) Res.drawable.ic_social_photo_library
            else Res.drawable.ic_social_photo_camera
        ),
        contentDescription = null,
    )
    Spacer(Modifier.width(Spacing.small))
    Text(
        stringResource(
            when {
              !isOnline -> Res.string.photo_preview_save_offline
              fromGallery -> Res.string.photo_preview_share_gallery
              else -> Res.string.photo_preview_save_online
            }
        )
    )
  }
}

@Composable
private fun RetakeButton(
    saving: Boolean,
    fromGallery: Boolean,
    onRetake: () -> Unit,
    modifier: Modifier,
) {
  Button(
      onClick = onRetake,
      enabled = !saving,
      modifier = modifier.testTag(PhotosTestTags.photo_preview_retake),
      shape = MaterialTheme.shapes.small,
      colors =
          ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.background,
              contentColor = MaterialTheme.colorScheme.onBackground,
          ),
  ) {
    Text(
        stringResource(
            if (fromGallery) Res.string.photo_preview_choose_another
            else Res.string.photo_preview_retake
        )
    )
  }
}

/** Below this height the stacked layout no longer leaves room for the actions. */
private val COMPACT_HEIGHT = 320.dp

/** A short caption over the photo, readable on any picture. */
@Composable
private fun Pill(text: String, tag: String, color: Color = Color.White) {
  Text(
      text,
      modifier =
          Modifier.testTag(tag)
              .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(50))
              .padding(horizontal = Spacing.large, vertical = Spacing.small),
      style = MaterialTheme.typography.bodySmall,
      color = color,
  )
}
