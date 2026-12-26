// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.destination_search_retry
import com.swent.roamigo.shared.resources.tripmates_done
import com.swent.roamigo.shared.resources.tripmates_empty
import com.swent.roamigo.shared.resources.tripmates_failed
import com.swent.roamigo.shared.resources.tripmates_label
import com.swent.roamigo.shared.resources.tripmates_limit
import com.swent.roamigo.shared.resources.tripmates_loading
import com.swent.roamigo.shared.resources.tripmates_partial
import com.swent.roamigo.shared.resources.tripmates_subtitle
import com.swent.roamigo.shared.resources.tripmates_title
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.TripInitialAvatar
import com.swent.roamigo.ui.trip.creation.components.CreateTripScaffold
import com.swent.roamigo.ui.trip.creation.components.CreateTripTitle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Test tags of [TripmatesScreen]. */
object TripmatesTestTags {
  const val LIST = "tripmates_list"
  const val LOADING = "tripmates_loading"
  const val MESSAGE = "tripmates_message"
  const val RETRY = "tripmates_retry"
  const val LIMIT = "tripmates_limit"

  /** The tag of the row of the friend [userId]. */
  fun rowFor(userId: String): String = "tripmates_row_$userId"
}

private val avatarSize = 36.dp

/**
 * Lets the user choose among their friends. Nothing here is required to create the trip: without
 * friends, or when they cannot be loaded, the screen says how to invite people afterwards.
 */
@Composable
fun TripmatesScreen(
    uiState: TripmatesUiState,
    selected: List<Tripmate>,
    onToggle: (Tripmate) -> Unit,
    onRetry: () -> Unit,
    onDone: () -> Unit,
    onClose: () -> Unit,
) {
  CreateTripScaffold(
      label = stringResource(Res.string.tripmates_label),
      onBack = onDone,
      onClose = onClose,
      primaryActionLabel = stringResource(Res.string.tripmates_done),
      onPrimaryAction = onDone,
  ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag(TripmatesTestTags.LIST),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
      item {
        CreateTripTitle(
            stringResource(Res.string.tripmates_title),
            stringResource(Res.string.tripmates_subtitle),
        )
      }
      when (uiState) {
        TripmatesUiState.Loading ->
            item {
              val description = stringResource(Res.string.tripmates_loading)
              Box(
                  Modifier.fillMaxWidth().padding(vertical = Spacing.extraLarge),
                  contentAlignment = Alignment.Center,
              ) {
                CircularProgressIndicator(
                    Modifier.testTag(TripmatesTestTags.LOADING).semantics {
                      contentDescription = description
                    }
                )
              }
            }
        TripmatesUiState.Failed -> messageItem(Res.string.tripmates_failed, onRetry)
        is TripmatesUiState.Ready -> friendItems(uiState, selected, onToggle, onRetry)
      }
    }
  }
}

private fun LazyListScope.friendItems(
    uiState: TripmatesUiState.Ready,
    selected: List<Tripmate>,
    onToggle: (Tripmate) -> Unit,
    onRetry: () -> Unit,
) {
  if (uiState.friends.isEmpty()) {
    messageItem(Res.string.tripmates_empty)
    return
  }
  val isFull = selected.size >= MAX_TRIPMATES
  if (isFull) {
    item(key = "limit") {
      Text(
          pluralStringResource(Res.plurals.tripmates_limit, MAX_TRIPMATES, MAX_TRIPMATES),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.testTag(TripmatesTestTags.LIMIT),
      )
    }
  }
  items(uiState.friends, key = { "friend/${it.userId}" }) { friend ->
    val checked = selected.any { it.userId == friend.userId }
    FriendRow(friend, checked, enabled = checked || !isFull, onToggle = { onToggle(friend) })
  }
  if (uiState.someUnavailable) messageItem(Res.string.tripmates_partial, onRetry)
}

private fun LazyListScope.messageItem(text: StringResource, onRetry: (() -> Unit)? = null) {
  item(key = "message") {
    Text(
        stringResource(text),
        color = MaterialTheme.colorScheme.onBackground,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(top = Spacing.small).testTag(TripmatesTestTags.MESSAGE),
    )
  }
  if (onRetry != null) {
    item(key = "retry") {
      OutlinedButton(
          onClick = onRetry,
          shape = MaterialTheme.shapes.extraSmall,
          modifier = Modifier.testTag(TripmatesTestTags.RETRY),
      ) {
        Text(stringResource(Res.string.destination_search_retry))
      }
    }
  }
}

@Composable
private fun FriendRow(
    friend: Tripmate,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
  Row(
      Modifier.fillMaxWidth()
          .heightIn(min = 56.dp)
          .toggleable(
              value = checked,
              enabled = enabled,
              role = Role.Checkbox,
              onValueChange = { onToggle() },
          )
          .testTag(TripmatesTestTags.rowFor(friend.userId)),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
  ) {
    // The name next to it already says who this is.
    Box(Modifier.clearAndSetSemantics {}) {
      TripInitialAvatar(
          friend.name,
          friend.userId,
          friend.photoUrl,
          compact = true,
          size = avatarSize,
      )
    }
    Text(
        friend.name,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.weight(1f),
    )
    // The whole row is the control.
    Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
  }
}
