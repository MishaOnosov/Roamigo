// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.ic_map_cloud_off
import com.swent.roamigo.shared.resources.trip_map_offline
import com.swent.roamigo.shared.resources.trip_map_photos_empty
import com.swent.roamigo.shared.resources.trip_map_photos_error
import com.swent.roamigo.shared.resources.trip_map_photos_loading
import com.swent.roamigo.shared.resources.trip_map_retry
import com.swent.roamigo.shared.resources.trip_map_trip_load_error
import com.swent.roamigo.shared.resources.trip_map_trip_loading
import com.swent.roamigo.shared.resources.trip_unavailable_offline
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.theme.Warning
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * The banners stacked at the top of the map, in their own column placed above the status overlays
 * so that these never cover the sharing chip.
 *
 * [modifier] is applied inside the banners' padding, so a size it measures is the height that
 * [tripMapOrnamentPadding] expects: zero when no banner is shown.
 */
@Composable
fun TripMapStatusBanners(
    compact: Boolean,
    readOnly: Boolean,
    isSharing: Boolean,
    isStartingSharing: Boolean,
    onTurnOnSharing: () -> Unit,
    onPauseSharing: () -> Unit,
    isOffline: Boolean,
    loaded: TripMapUiState.Loaded?,
    modifier: Modifier,
) {
  Column(
      modifier =
          Modifier.padding(
                  start = TripMapBannersPadding,
                  top = TripMapBannersPadding,
                  end = TripMapBannersPadding,
              )
              .then(modifier),
      verticalArrangement = Arrangement.spacedBy(Spacing.small),
  ) {
    if (!readOnly) {
      SharingChip(
          compact = compact,
          isSharing = isSharing,
          isStartingSharing = isStartingSharing,
          onTurnOnSharing = onTurnOnSharing,
          onPauseSharing = onPauseSharing,
      )
    }
    if (isOffline) {
      OfflineBanner()
    }
    // Without photos there is nothing to act on, so that pill is the first to make room on a short
    // map shared with a card.
    val hidesEmptyPhotos =
        compact &&
            loaded?.selectedActivity != null &&
            loaded.photosLoadState == PhotosLoadState.LOADED
    if (loaded != null && !hidesEmptyPhotos) {
      PhotosStatusPill(
          state = loaded.photosLoadState,
          hasMarkers = loaded.photoMarkers.isNotEmpty(),
      )
    }
  }
}

/**
 * Tells whether the trip's photos are loading, missing or failed, without covering the map. Nothing
 * is shown once photo markers are displayed, except a failure, which keeps them visible.
 */
@Composable
fun PhotosStatusPill(state: PhotosLoadState, hasMarkers: Boolean) {
  val (tag, text) =
      when (state) {
        PhotosLoadState.LOADING ->
            C.Tag.trip_map_photos_loading to Res.string.trip_map_photos_loading
        PhotosLoadState.ERROR -> C.Tag.trip_map_photos_error to Res.string.trip_map_photos_error
        PhotosLoadState.LOADED ->
            if (hasMarkers) return
            else C.Tag.trip_map_photos_empty to Res.string.trip_map_photos_empty
      }
  Surface(
      modifier = Modifier.testTag(tag).semantics { liveRegion = LiveRegionMode.Polite },
      shape = CircleShape,
      color = MaterialTheme.colorScheme.surface,
  ) {
    Row(
        modifier = Modifier.padding(horizontal = Spacing.cardPadding, vertical = Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
      if (state == PhotosLoadState.LOADING) {
        CircularProgressIndicator(
            modifier = Modifier.size(SharingProgressSize),
            strokeWidth = SharingProgressStrokeWidth,
        )
      }
      Text(
          text = stringResource(text),
          style = MaterialTheme.typography.labelLarge,
          color =
              if (state == PhotosLoadState.ERROR) MaterialTheme.colorScheme.error
              else MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

/** Tells the user that member locations cannot be refreshed while the device is offline. */
@Composable
fun OfflineBanner() {
  Surface(
      modifier =
          Modifier.fillMaxWidth().testTag(C.Tag.trip_map_offline).semantics {
            liveRegion = LiveRegionMode.Polite
          },
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
  ) {
    Row(
        modifier = Modifier.padding(horizontal = Spacing.medium, vertical = Spacing.small),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
          imageVector = vectorResource(Res.drawable.ic_map_cloud_off),
          contentDescription = null,
          tint = Warning,
      )
      Text(
          text = stringResource(Res.string.trip_map_offline),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
fun TripStatusOverlay(uiState: TripMapUiState, onRetry: () -> Unit) {
  val overlayModifier = Modifier.padding(Spacing.screenPadding)
  when (uiState) {
    TripMapUiState.Loading ->
        TripMapStatusCard(modifier = overlayModifier.testTag(C.Tag.trip_map_loading)) {
          CircularProgressIndicator()
          Text(
              text = stringResource(Res.string.trip_map_trip_loading),
              style = MaterialTheme.typography.bodyMedium,
              textAlign = TextAlign.Center,
          )
        }
    is TripMapUiState.Error ->
        // The ViewModel's message is not localized, so a fixed string resource is shown instead.
        TripMapStatusCard(
            modifier =
                overlayModifier.testTag(C.Tag.trip_map_error).semantics {
                  liveRegion = LiveRegionMode.Polite
                }
        ) {
          Text(
              text =
                  stringResource(
                      if (uiState.unavailableOffline) Res.string.trip_unavailable_offline
                      else Res.string.trip_map_trip_load_error
                  ),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
              textAlign = TextAlign.Center,
          )
          Button(onClick = onRetry, modifier = Modifier.testTag(C.Tag.trip_map_retry)) {
            Text(stringResource(Res.string.trip_map_retry))
          }
        }
    is TripMapUiState.Loaded -> Unit
  }
}

/** Floating card drawn over the map, styled like the map's notification banner. */
@Composable
fun TripMapStatusCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
  Surface(
      modifier = modifier,
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = Spacing.extraSmall,
  ) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.cardPadding, vertical = Spacing.medium),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        content = content,
    )
  }
}
