// AI assistance was used for implementation support.
package com.swent.roamigo.ui.placepicker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.ic_social_arrow_back
import com.swent.roamigo.shared.resources.ic_social_location_on
import com.swent.roamigo.shared.resources.place_picker_attribution
import com.swent.roamigo.shared.resources.place_picker_confirm_named
import com.swent.roamigo.shared.resources.place_picker_view_on_map
import com.swent.roamigo.shared.resources.place_preview_back
import com.swent.roamigo.shared.resources.place_preview_not_shown
import com.swent.roamigo.shared.resources.place_preview_photo
import com.swent.roamigo.shared.resources.place_preview_photo_source
import com.swent.roamigo.ui.components.PrimaryButton
import com.swent.roamigo.ui.image.RemoteImage
import com.swent.roamigo.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * What is known about the chosen place, on one screen with one button to confirm it: its photo, a
 * short description and its address when a source gives them, and the map. Nothing is filled in for
 * what no source says, such as opening hours or prices.
 */
@Composable
fun PlacePreviewScreen(
    state: PlacePickerUiState,
    preview: PlacePreview,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
    onViewOnMap: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val name = state.selectedLocation?.name ?: return
  val uriHandler = LocalUriHandler.current
  Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    BoxWithConstraints(Modifier.safeDrawingPadding()) {
      // On a short screen the photo gives way, so the text under it can still be reached.
      val photoHeight = (maxHeight * PHOTO_SHARE).coerceAtMost(MAX_PHOTO_HEIGHT)
      Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
          Box(
              Modifier.fillMaxWidth()
                  .height(photoHeight)
                  .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant),
              contentAlignment = Alignment.Center,
          ) {
            Icon(
                vectorResource(Res.drawable.ic_social_location_on),
                contentDescription = null,
                Modifier.size(48.dp),
            )
            preview.photo?.let {
              RemoteImage(
                  url = it.imageUrl,
                  contentDescription = stringResource(Res.string.place_preview_photo, name),
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize().testTag(PlacePickerTestTags.PREVIEW_PHOTO),
              )
            }
            FilledTonalIconButton(
                onClick = onBack,
                modifier =
                    Modifier.align(Alignment.TopStart)
                        .padding(Spacing.medium)
                        .testTag(PlacePickerTestTags.CANCEL),
            ) {
              Icon(
                  vectorResource(Res.drawable.ic_social_arrow_back),
                  contentDescription = stringResource(Res.string.place_preview_back),
              )
            }
          }
          Column(
              Modifier.fillMaxWidth().padding(Spacing.screenPadding),
              verticalArrangement = Arrangement.spacedBy(Spacing.medium),
          ) {
            Text(
                name,
                style = MaterialTheme.typography.headlineMedium,
                modifier =
                    Modifier.testTag(PlacePickerTestTags.SELECTED).semantics {
                      heading()
                      liveRegion = LiveRegionMode.Polite
                    },
            )
            preview.description?.let {
              Text(
                  it.replaceFirstChar(Char::uppercase),
                  style = MaterialTheme.typography.bodyLarge,
                  modifier = Modifier.testTag(PlacePickerTestTags.PREVIEW_DESCRIPTION),
              )
            }
            preview.address?.let {
              Text(
                  it,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.testTag(PlacePickerTestTags.PREVIEW_ADDRESS),
              )
            }
            OutlinedButton(
                onClick = onViewOnMap,
                modifier = Modifier.fillMaxWidth().testTag(PlacePickerTestTags.VIEW_ON_MAP),
            ) {
              Text(stringResource(Res.string.place_picker_view_on_map))
            }
            Text(
                stringResource(Res.string.place_preview_not_shown),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            preview.photo?.let { photo ->
              TextButton(onClick = { uriHandler.openUri(photo.sourceUrl) }) {
                Text(stringResource(Res.string.place_preview_photo_source))
              }
            }
            state.attribution?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            if (LocalShowsMapboxAttribution.current) {
              TextButton(
                  onClick = { uriHandler.openUri("https://www.mapbox.com/about/maps/") },
                  modifier = Modifier.testTag(PlacePickerTestTags.ATTRIBUTION),
              ) {
                Text(stringResource(Res.string.place_picker_attribution))
              }
            }
          }
        }
        PrimaryButton(
            onClick = onConfirm,
            enabled = state.canConfirm,
            modifier =
                Modifier.fillMaxWidth()
                    .padding(Spacing.screenPadding)
                    .testTag(PlacePickerTestTags.CONFIRM),
        ) {
          Text(
              stringResource(Res.string.place_picker_confirm_named, name),
              Modifier.weight(1f),
              textAlign = TextAlign.Center,
          )
        }
      }
    }
  }
}

private const val PHOTO_SHARE = 0.45f
private val MAX_PHOTO_HEIGHT = 400.dp
