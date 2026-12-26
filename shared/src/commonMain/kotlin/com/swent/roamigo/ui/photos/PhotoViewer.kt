// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.photo.TripPhoto
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.ic_social_arrow_back
import com.swent.roamigo.shared.resources.ic_social_arrow_forward
import com.swent.roamigo.shared.resources.ic_social_close
import com.swent.roamigo.shared.resources.photo_viewer_image_description
import com.swent.roamigo.shared.resources.photo_viewer_next
import com.swent.roamigo.shared.resources.photo_viewer_photographer_loading
import com.swent.roamigo.shared.resources.photo_viewer_photographer_unavailable
import com.swent.roamigo.shared.resources.photo_viewer_position
import com.swent.roamigo.shared.resources.photo_viewer_previous
import com.swent.roamigo.shared.resources.photo_viewer_unknown_photographer
import com.swent.roamigo.shared.resources.photo_viewer_you
import com.swent.roamigo.shared.resources.social_close
import com.swent.roamigo.ui.social.SocialBackHandler
import com.swent.roamigo.ui.social.currentScreenLocale
import com.swent.roamigo.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Shows one gallery photo full screen.
 *
 * @param currentUserId the signed-in user, whose own photos are credited to "You".
 * @param photographerName the photographer's display name, if available.
 * @param photographerNamesState how far the names were read, to explain a missing
 *   [photographerName].
 */
@Composable
fun PhotoViewer(
    photo: TripPhoto,
    currentUserId: String?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    photographerName: String? = null,
    photographerNamesState: PhotographerNamesState = PhotographerNamesState.LOADED,
) {
  PhotoViewer(
      photos = listOf(photo),
      photographerNames = photographerName?.let { mapOf(photo.uploadedBy to it) }.orEmpty(),
      currentUserId = currentUserId,
      photographerNamesState = photographerNamesState,
      onClose = onClose,
      modifier = modifier,
  )
}

/**
 * Shows a gallery group in the order provided by its caller. The selected photo is retained when
 * possible if the list changes or the viewer is restored after a configuration change.
 *
 * @param photos the photos to browse, newest first.
 * @param photographerNames available display names, keyed by user ID.
 * @param currentUserId the signed-in user, whose own photos are credited to "You".
 * @param photographerNamesState how far [photographerNames] was read. A missing name shows as an
 *   unknown photographer only once the names were read.
 * @param onClose called by the close control, Back, or when the group becomes empty.
 */
@Composable
fun PhotoViewer(
    photos: List<TripPhoto>,
    photographerNames: Map<String, String>,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    currentUserId: String? = null,
    photographerNamesState: PhotographerNamesState = PhotographerNamesState.LOADED,
) {
  SocialBackHandler(onBack = onClose)
  if (photos.isEmpty()) {
    LaunchedEffect(Unit) { onClose() }
    return
  }

  var selectedId by rememberSaveable { mutableStateOf(photos.first().id) }
  val index = photos.indexOfFirst { it.id == selectedId }.takeIf { it >= 0 } ?: 0
  val photo = photos[index]
  LaunchedEffect(photo.id) { selectedId = photo.id }

  val photographer =
      photographerText(photo.uploadedBy, currentUserId, photographerNames, photographerNamesState)
  val dateTime = photoDateTimeText(photo.takenAtMillis, currentScreenLocale())

  Box(
      modifier
          .fillMaxSize()
          .background(Color.Black)
          // Callers may draw the viewer over a map; without this, gestures on the photo pass
          // through to the map and move it.
          .pointerInput(Unit) { awaitEachGesture { consumeGesture() } }
          .testTag(PhotosTestTags.photo_viewer)
  ) {
    TripPhotoImage(
        photo = photo,
        contentDescription = stringResource(Res.string.photo_viewer_image_description, dateTime),
        modifier = Modifier.fillMaxSize().testTag(PhotosTestTags.photo_viewer_image),
        contentScale = ContentScale.Fit,
    )
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(Spacing.small),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(Modifier.fillMaxWidth()) {
        IconButton(
            onClick = onClose,
            modifier =
                Modifier.align(Alignment.TopEnd)
                    .size(48.dp)
                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    .testTag(PhotosTestTags.photo_viewer_close),
        ) {
          Icon(
              vectorResource(Res.drawable.ic_social_close),
              contentDescription = stringResource(Res.string.social_close),
              tint = Color.White,
          )
        }
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (photos.size > 1) {
          Row(
              modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape),
              verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
                onClick = { selectedId = photos[index - 1].id },
                enabled = index > 0,
                modifier = Modifier.size(48.dp).testTag(PhotosTestTags.photo_viewer_previous),
            ) {
              Icon(
                  vectorResource(Res.drawable.ic_social_arrow_back),
                  contentDescription = stringResource(Res.string.photo_viewer_previous),
                  tint = Color.White.copy(alpha = if (index > 0) 1f else 0.38f),
              )
            }
            Text(
                stringResource(Res.string.photo_viewer_position, index + 1, photos.size),
                modifier = Modifier.testTag(PhotosTestTags.photo_viewer_position),
                color = Color.White,
                style = MaterialTheme.typography.bodySmall,
            )
            IconButton(
                onClick = { selectedId = photos[index + 1].id },
                enabled = index < photos.lastIndex,
                modifier = Modifier.size(48.dp).testTag(PhotosTestTags.photo_viewer_next),
            ) {
              Icon(
                  vectorResource(Res.drawable.ic_social_arrow_forward),
                  contentDescription = stringResource(Res.string.photo_viewer_next),
                  tint = Color.White.copy(alpha = if (index < photos.lastIndex) 1f else 0.38f),
              )
            }
          }
        }
        Column(
            modifier =
                Modifier.widthIn(max = 480.dp)
                    .testTag(PhotosTestTags.photo_viewer_caption)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .padding(horizontal = Spacing.large, vertical = Spacing.small),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
              photographer,
              modifier = Modifier.fillMaxWidth(),
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White,
              textAlign = TextAlign.Center,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
          )
          Text(
              dateTime,
              modifier = Modifier.fillMaxWidth(),
              style = MaterialTheme.typography.bodySmall,
              color = Color.White,
              textAlign = TextAlign.Center,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

/** Consumes every event of the current gesture, until its last pointer is lifted. */
private suspend fun AwaitPointerEventScope.consumeGesture() {
  do {
    val event = awaitPointerEvent()
    event.changes.forEach { it.consume() }
  } while (event.changes.any { it.pressed })
}

/** Who took a photo: "You", the member's name, or why the name is missing. */
@Composable
internal fun photographerText(
    uploadedBy: String,
    currentUserId: String?,
    photographerNames: Map<String, String>,
    photographerNamesState: PhotographerNamesState,
): String =
    // The names include the signed-in user's own, so "You" is checked first.
    if (uploadedBy == currentUserId) stringResource(Res.string.photo_viewer_you)
    else
        photographerNames[uploadedBy]?.trim()?.takeIf { it.isNotEmpty() }
            ?: stringResource(
                when (photographerNamesState) {
                  PhotographerNamesState.LOADING -> Res.string.photo_viewer_photographer_loading
                  PhotographerNamesState.LOADED -> Res.string.photo_viewer_unknown_photographer
                  PhotographerNamesState.UNAVAILABLE ->
                      Res.string.photo_viewer_photographer_unavailable
                }
            )
