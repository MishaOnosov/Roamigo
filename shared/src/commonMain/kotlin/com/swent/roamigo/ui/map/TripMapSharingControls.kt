// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.ic_map_location_off_outline
import com.swent.roamigo.shared.resources.ic_map_location_on_outline
import com.swent.roamigo.shared.resources.trip_map_my_location
import com.swent.roamigo.shared.resources.trip_map_pause_sharing
import com.swent.roamigo.shared.resources.trip_map_retry_activities
import com.swent.roamigo.shared.resources.trip_map_retry_photos
import com.swent.roamigo.shared.resources.trip_map_sharing_chip_pause
import com.swent.roamigo.shared.resources.trip_map_sharing_chip_turn_on
import com.swent.roamigo.shared.resources.trip_map_sharing_off_description
import com.swent.roamigo.shared.resources.trip_map_sharing_off_title
import com.swent.roamigo.shared.resources.trip_map_sharing_on_title
import com.swent.roamigo.shared.resources.trip_map_sharing_starting_button
import com.swent.roamigo.shared.resources.trip_map_sharing_starting_title
import com.swent.roamigo.shared.resources.trip_map_show_all_locations
import com.swent.roamigo.shared.resources.trip_map_turn_on_sharing
import com.swent.roamigo.ui.components.TripActionButton
import com.swent.roamigo.ui.components.TripActionButtonPadding
import com.swent.roamigo.ui.theme.MyLocationBlue
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.theme.Success
import com.swent.roamigo.ui.theme.Warning
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

val MyLocationDotSize = 18.dp
val MyLocationDotBorderWidth = 3.dp

/**
 * The location error snackbar and the map's actions, stacked so that the snackbar never covers
 * them. An action is shown only when its callback is not null.
 */
@Composable
fun TripMapBottomActions(
    snackbarHostState: SnackbarHostState,
    showAllLocations: (() -> Unit)?,
    onRetryActivities: (() -> Unit)?,
    onRetryPhotos: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.testTag(C.Tag.trip_map_location_error),
    )
    showAllLocations?.let {
      TripMapActionButton(
          text = Res.string.trip_map_show_all_locations,
          tag = C.Tag.trip_map_show_all_locations,
          onClick = it,
      )
    }
    onRetryActivities?.let {
      TripMapActionButton(
          text = Res.string.trip_map_retry_activities,
          tag = C.Tag.trip_map_retry_activities,
          onClick = it,
          colors =
              ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
      )
    }
    onRetryPhotos?.let {
      TripMapActionButton(
          text = Res.string.trip_map_retry_photos,
          tag = C.Tag.trip_map_retry_photos,
          onClick = it,
      )
    }
  }
}

@Composable
fun TripMapActionButton(
    text: StringResource,
    tag: String,
    onClick: () -> Unit,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
) {
  Button(
      onClick = onClick,
      shape = MaterialTheme.shapes.medium,
      colors = colors,
      modifier =
          Modifier.padding(horizontal = Spacing.screenPadding, vertical = Spacing.medium)
              .testTag(tag),
  ) {
    Text(stringResource(text))
  }
}

/** The user's own position: a blue dot, unlike the members' avatar markers. */
@Composable
fun MyLocationDot() {
  val description = stringResource(Res.string.trip_map_my_location)
  Surface(
      modifier =
          Modifier.size(MyLocationDotSize)
              .semantics { contentDescription = description }
              .testTag(C.Tag.trip_map_my_location),
      shape = CircleShape,
      color = MyLocationBlue,
      border = BorderStroke(MyLocationDotBorderWidth, MaterialTheme.colorScheme.surface),
      shadowElevation = Spacing.extraSmall,
  ) {}
}

/**
 * A pill over the map telling whether the user shares their location. Sharing off is tinted, since
 * it is the state the user may want to change.
 *
 * Testers took the chip for a control, so tapping it acts like the bottom button: it calls
 * [onTurnOnSharing] while sharing is off and [onPauseSharing] while it is on. Like the button, it
 * is disabled while sharing is starting.
 *
 * A [compact] chip keeps to one line with a small icon, for maps with little height.
 */
@Composable
fun SharingChip(
    compact: Boolean,
    isSharing: Boolean,
    isStartingSharing: Boolean,
    onTurnOnSharing: () -> Unit,
    onPauseSharing: () -> Unit,
) {
  val isStarting = isStartingSharing && !isSharing
  // Only "off" is tinted: it is the state the user may want to change.
  val isOff = !isSharing && !isStarting
  val title =
      when {
        isSharing -> Res.string.trip_map_sharing_on_title
        isStarting -> Res.string.trip_map_sharing_starting_title
        else -> Res.string.trip_map_sharing_off_title
      }
  val clickLabel =
      stringResource(
          if (isSharing) Res.string.trip_map_sharing_chip_pause
          else Res.string.trip_map_sharing_chip_turn_on
      )
  Surface(
      modifier =
          Modifier.testTag(C.Tag.trip_map_sharing_banner)
              // Before the clip and the clickable, so the ripple matches the pill while the touch
              // target still reaches 48dp.
              .minimumInteractiveComponentSize()
              .then(
                  if (isStarting) {
                    // A disabled clickable still exposes its click action, so it is left out.
                    // Merged like the clickable states, so TalkBack reads the title with them.
                    Modifier.semantics(mergeDescendants = true) {
                      role = Role.Button
                      disabled()
                    }
                  } else {
                    Modifier.clip(MaterialTheme.shapes.medium)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = clickLabel,
                            onClick = if (isSharing) onPauseSharing else onTurnOnSharing,
                        )
                  }
              ),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
  ) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .padding(
                    horizontal = Spacing.cardPadding,
                    vertical = if (compact) Spacing.small else Spacing.medium,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
      Surface(
          modifier = Modifier.size(if (compact) 20.dp else 36.dp),
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceVariant,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
              imageVector =
                  if (isOff) vectorResource(Res.drawable.ic_map_location_off_outline)
                  else vectorResource(Res.drawable.ic_map_location_on_outline),
              contentDescription = null,
              modifier = Modifier.size(18.dp),
              tint =
                  when {
                    isSharing -> Success
                    isStarting -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> Warning
                  },
          )
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (isOff && !compact) {
          Text(
              text = stringResource(Res.string.trip_map_sharing_off_description),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

/**
 * The actions below the map: the button that turns location sharing on or pauses it, unless the map
 * is [readOnly], and Route next to it when [onRouteClick] is not null.
 */
@Composable
fun TripMapActionBar(
    readOnly: Boolean,
    isSharing: Boolean,
    isStartingSharing: Boolean,
    onTurnOnSharing: () -> Unit,
    onPauseSharing: () -> Unit,
    onRouteClick: (() -> Unit)?,
) {
  if (readOnly && onRouteClick == null) return
  Row(
      modifier =
          Modifier.windowInsetsPadding(
                  WindowInsets.safeDrawing.only(
                      WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                  )
              )
              .padding(TripActionButtonPadding),
      horizontalArrangement = Arrangement.spacedBy(ActionSpacing),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    if (!readOnly) {
      SharingButton(
          isSharing = isSharing,
          isStartingSharing = isStartingSharing,
          onTurnOnSharing = onTurnOnSharing,
          onPauseSharing = onPauseSharing,
          modifier = Modifier.weight(1f),
      )
    }
    onRouteClick?.let { RouteButton(it, if (readOnly) Modifier.weight(1f) else Modifier) }
  }
}

@Composable
private fun SharingButton(
    isSharing: Boolean,
    isStartingSharing: Boolean,
    onTurnOnSharing: () -> Unit,
    onPauseSharing: () -> Unit,
    modifier: Modifier,
) {
  // Pausing stays possible once sharing is on, so only a pending start blocks clicks.
  val isStarting = isStartingSharing && !isSharing
  TripActionButton(
      onClick = if (isSharing) onPauseSharing else onTurnOnSharing,
      loading = isStarting,
      modifier = modifier.testTag(C.Tag.trip_map_sharing_button),
  ) {
    if (isStarting) {
      CircularProgressIndicator(
          modifier = Modifier.size(SharingProgressSize).testTag(C.Tag.trip_map_sharing_loading),
          strokeWidth = SharingProgressStrokeWidth,
          color = LocalContentColor.current,
      )
      Spacer(Modifier.width(Spacing.small))
      // Doubles as the accessible description of the button while it is loading.
      Text(stringResource(Res.string.trip_map_sharing_starting_button))
    } else {
      Text(
          stringResource(
              if (isSharing) Res.string.trip_map_pause_sharing
              else Res.string.trip_map_turn_on_sharing
          )
      )
    }
  }
}

private val ActionSpacing = 10.dp
val SharingProgressSize = 20.dp
val SharingProgressStrokeWidth = 2.dp
