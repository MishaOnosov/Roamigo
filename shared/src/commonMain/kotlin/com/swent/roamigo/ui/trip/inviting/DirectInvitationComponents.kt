// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trip.inviting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.direct_invite_load_failed
import com.swent.roamigo.shared.resources.direct_invite_loading
import com.swent.roamigo.shared.resources.direct_invite_not_allowed
import com.swent.roamigo.shared.resources.direct_invite_refresh
import com.swent.roamigo.ui.components.TripActionButtonMinHeight
import com.swent.roamigo.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Displays accessible loading feedback for an invitation list. */
@Composable
fun InvitationProgress(modifier: Modifier = Modifier) {
  val label = stringResource(Res.string.direct_invite_loading)

  Box(
      modifier.fillMaxWidth().padding(Spacing.medium),
      contentAlignment = Alignment.Center,
  ) {
    CircularProgressIndicator(
        Modifier.testTag(C.Tag.direct_invite_loading).semantics { contentDescription = label }
    )
  }
}

/** Displays a localized invitation error with its corresponding test tag. */
@Composable
fun InvitationError(
    error: StringResource,
    modifier: Modifier = Modifier,
    tag: String = C.Tag.direct_invite_error,
) {
  Text(
      stringResource(error),
      color = MaterialTheme.colorScheme.error,
      style = MaterialTheme.typography.bodyMedium,
      modifier = modifier.testTag(tag),
  )
}

/**
 * A full-width pill-shaped invitation action with consistent styling and real disabled feedback.
 */
@Composable
fun InvitationButton(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    outlined: Boolean = false,
    minHeight: Dp = TripActionButtonMinHeight,
    content: @Composable RowScope.() -> Unit,
) {
  val buttonModifier = modifier.fillMaxWidth().heightIn(min = minHeight)

  if (outlined) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = buttonModifier,
        shape = CircleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        content = content,
    )
  } else {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = buttonModifier,
        shape = CircleShape,
        content = content,
    )
  }
}

/**
 * Refreshes the invitation list without representing a response action. A [plain] refresh is a text
 * button, used inside the invite sheet; otherwise it is an outlined pill.
 */
@Composable
fun InvitationRefresh(
    enabled: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    plain: Boolean = false,
) {
  if (plain) {
    TextButton(
        onClick = onRefresh,
        enabled = enabled,
        modifier = modifier.testTag(C.Tag.direct_invite_refresh),
    ) {
      Text(
          stringResource(Res.string.direct_invite_refresh),
          style = MaterialTheme.typography.labelLarge,
      )
    }
    return
  }
  InvitationButton(
      onClick = onRefresh,
      enabled = enabled,
      outlined = true,
      modifier = modifier.testTag(C.Tag.direct_invite_refresh),
  ) {
    Text(stringResource(Res.string.direct_invite_refresh))
  }
}

/**
 * Adds the shared loading, error or empty-state items. The caller must hide the entire list when
 * its account session ends.
 */
fun LazyListScope.invitationStateItems(
    loadState: InvitationLoadState,
    isEmpty: Boolean,
    emptyText: StringResource,
) {
  when (loadState) {
    InvitationLoadState.LOADING -> item(key = "loading") { InvitationProgress() }

    InvitationLoadState.FAILED ->
        item(key = "load-error") { InvitationError(Res.string.direct_invite_load_failed) }

    InvitationLoadState.NOT_ALLOWED ->
        item(key = "not-allowed") { InvitationError(Res.string.direct_invite_not_allowed) }

    InvitationLoadState.READY ->
        if (isEmpty) {
          item(key = "empty") { Text(stringResource(emptyText)) }
        }

    InvitationLoadState.SESSION_ENDED -> Unit
  }
}

/** Adds action-specific feedback independently of the list's loading state. */
fun LazyListScope.invitationActionErrorItem(
    actionError: InvitationActionError?,
) {
  actionError?.let { error ->
    item(key = "action-error") {
      InvitationError(error.message, tag = C.Tag.direct_invite_action_error)
    }
  }
}

/** Refresh remains unavailable while loading or processing an invitation. */
fun LazyListScope.invitationRefreshItem(
    loadState: InvitationLoadState,
    isProcessing: Boolean,
    onRefresh: () -> Unit,
    plain: Boolean = false,
) {
  item(key = "refresh") {
    InvitationRefresh(
        enabled = loadState != InvitationLoadState.LOADING && !isProcessing,
        onRefresh = onRefresh,
        plain = plain,
    )
  }
}
