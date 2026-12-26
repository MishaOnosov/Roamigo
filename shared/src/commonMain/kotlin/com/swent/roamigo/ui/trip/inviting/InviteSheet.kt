// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.inviting

import com.swent.roamigo.ui.social.currentScreenLocale
import kotlin.random.Random
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.direct_invite_title
import com.swent.roamigo.shared.resources.invite_cancel
import com.swent.roamigo.shared.resources.invite_code_label
import com.swent.roamigo.shared.resources.invite_copied
import com.swent.roamigo.shared.resources.invite_copy_code
import com.swent.roamigo.shared.resources.invite_description
import com.swent.roamigo.shared.resources.invite_description_until
import com.swent.roamigo.shared.resources.invite_failed
import com.swent.roamigo.shared.resources.invite_friends_tab
import com.swent.roamigo.shared.resources.invite_new_link
import com.swent.roamigo.shared.resources.invite_not_allowed
import com.swent.roamigo.shared.resources.invite_retry
import com.swent.roamigo.shared.resources.invite_share
import com.swent.roamigo.shared.resources.invite_share_message
import com.swent.roamigo.shared.resources.invite_stop
import com.swent.roamigo.shared.resources.invite_stop_confirm
import com.swent.roamigo.shared.resources.invite_stop_failed
import com.swent.roamigo.shared.resources.invite_stop_message
import com.swent.roamigo.shared.resources.invite_stop_title
import com.swent.roamigo.shared.resources.invite_stopped
import com.swent.roamigo.shared.resources.invite_title
import org.jetbrains.compose.resources.StringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.time.DateFormatter
import com.swent.roamigo.model.time.DateStyle
import com.swent.roamigo.model.time.toLocalDate
import com.swent.roamigo.model.trip.inviting.TripInvitationService
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.components.DestructiveConfirmationDialog
import com.swent.roamigo.ui.components.DestructiveTextButton
import com.swent.roamigo.ui.theme.Spacing
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

private val sheetCornerRadius = 28.dp
private val codeCornerRadius = 12.dp
private val segmentedTabHeight = 44.dp
private val sheetButtonHeight = 46.dp

/** Shows the public invitation link and, when provided, the direct invitation tab. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InviteRoute(
    tripId: String,
    service: TripInvitationService,
    sessionActive: () -> Boolean = { true },
    friendsContent: (@Composable () -> Unit)? = null,
    onDismiss: () -> Unit,
) {
  // Standalone callers use a fresh key for each opening. The production sheet
  // provides its own ViewModelStoreOwner so both tab models are released on close.
  val openingId = rememberSaveable { Random.nextLong().toString() }

  val viewModel: InviteViewModel =
      viewModel(key = "invite_${tripId}_$openingId") { InviteViewModel(tripId, service) }

  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val sharing = rememberInvitationSharing()
  val ready = state as? InviteUiState.Ready
  val message =
      stringResource(
          Res.string.invite_share_message,
          ready?.link.orEmpty(),
          ready?.token.orEmpty(),
      )
  val shareTitle = stringResource(Res.string.invite_share)
  val codeLabel = stringResource(Res.string.invite_code_label)
  val copied = stringResource(Res.string.invite_copied)
  var showFriends by rememberSaveable { mutableStateOf(false) }

  ModalBottomSheet(
      onDismissRequest = onDismiss,
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      shape = RoundedCornerShape(topStart = sheetCornerRadius, topEnd = sheetCornerRadius),
      containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(Modifier.fillMaxWidth()) {
      if (friendsContent != null) {
        Text(
            stringResource(Res.string.direct_invite_title),
            modifier = Modifier.padding(horizontal = Spacing.screenPadding),
            style = MaterialTheme.typography.titleLarge,
        )

        val tabColors =
            SegmentedButtonDefaults.colors(
                activeContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                activeContentColor = MaterialTheme.colorScheme.onSurface,
                activeBorderColor = MaterialTheme.colorScheme.outline,
                inactiveContainerColor = MaterialTheme.colorScheme.surface,
                inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                inactiveBorderColor = MaterialTheme.colorScheme.outline,
            )

        SingleChoiceSegmentedButtonRow(
            Modifier.fillMaxWidth()
                .padding(
                    horizontal = Spacing.screenPadding,
                    vertical = Spacing.small,
                )
        ) {
          SegmentedButton(
              selected = !showFriends,
              onClick = { showFriends = false },
              shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
              colors = tabColors,
              modifier = Modifier.heightIn(min = segmentedTabHeight).testTag(C.Tag.invite_link_tab),
          ) {
            Text(
                stringResource(Res.string.invite_share),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
          }

          SegmentedButton(
              selected = showFriends,
              onClick = { showFriends = true },
              shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
              colors = tabColors,
              modifier =
                  Modifier.heightIn(min = segmentedTabHeight).testTag(C.Tag.invite_friends_tab),
          ) {
            Text(
                stringResource(Res.string.invite_friends_tab),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      if (showFriends && friendsContent != null) {
        friendsContent()
      } else {
        InviteSheetContent(
            state = state,
            onShare = { if (sessionActive()) sharing.share(message, shareTitle) },
            onCopyCode = { ready ->
              if (sessionActive()) sharing.copyCode(ready.token, codeLabel, copied)
            },
            onStopSharing = { if (sessionActive()) viewModel.stopSharing() },
            onCreateLink = { if (sessionActive()) viewModel.load() },
            showTitle = friendsContent == null,
        )
      }
    }
  }
}

/** The sheet's content, separate from the bottom sheet so it can be tested and previewed. */
@Composable
fun InviteSheetContent(
    state: InviteUiState,
    onShare: (InviteUiState.Ready) -> Unit,
    onCopyCode: (InviteUiState.Ready) -> Unit,
    onStopSharing: () -> Unit,
    onCreateLink: () -> Unit,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
) {
  var confirmingStop by rememberSaveable { mutableStateOf(false) }
  Column(
      modifier
          .fillMaxWidth()
          .testTag(C.Tag.invite_sheet)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = Spacing.screenPadding)
          .padding(bottom = Spacing.extraLarge),
      verticalArrangement = Arrangement.spacedBy(Spacing.medium),
  ) {
    if (showTitle) {
      Text(
          stringResource(Res.string.invite_title),
          style = MaterialTheme.typography.titleLarge,
      )
    }
    when (state) {
      InviteUiState.Loading ->
          Box(Modifier.fillMaxWidth().padding(Spacing.large), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
      is InviteUiState.Ready -> {
        if (state.stopFailed) {
          Text(
              stringResource(Res.string.invite_stop_failed),
              modifier = Modifier.testTag(C.Tag.invite_stop_failed),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
          )
        }
        Text(
            expiryText(state.expiresAt),
            modifier = Modifier.testTag(C.Tag.invite_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            shape = RoundedCornerShape(codeCornerRadius),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
              Modifier.padding(Spacing.large),
              verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
          ) {
            Text(
                stringResource(Res.string.invite_code_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                state.token,
                modifier = Modifier.testTag(C.Tag.invite_code),
                style = MaterialTheme.typography.titleSmall,
            )
          }
        }
        ActionButton(Res.string.invite_share, C.Tag.invite_share) { onShare(state) }
        ActionButton(Res.string.invite_copy_code, C.Tag.invite_copy, outlined = true) {
          onCopyCode(state)
        }
        DestructiveTextButton(
            label = stringResource(Res.string.invite_stop),
            modifier = Modifier.fillMaxWidth().testTag(C.Tag.invite_stop),
            onClick = { confirmingStop = true },
        )
      }
      InviteUiState.Stopped -> {
        MutedText(Res.string.invite_stopped)
        ActionButton(Res.string.invite_new_link, C.Tag.invite_new_link, onClick = onCreateLink)
      }
      is InviteUiState.Failed -> {
        MutedText(if (state.notAllowed) Res.string.invite_not_allowed else Res.string.invite_failed)
        if (!state.notAllowed) {
          ActionButton(Res.string.invite_retry, C.Tag.invite_retry, onClick = onCreateLink)
        }
      }
    }
  }
  if (confirmingStop) {
    DestructiveConfirmationDialog(
        title = stringResource(Res.string.invite_stop_title),
        message = stringResource(Res.string.invite_stop_message),
        confirmLabel = stringResource(Res.string.invite_stop_confirm),
        dismissLabel = stringResource(Res.string.invite_cancel),
        onConfirm = {
          confirmingStop = false
          onStopSharing()
        },
        onDismiss = { confirmingStop = false },
        confirmTestTag = C.Tag.invite_stop_confirm,
    )
  }
}

/** The description of a link, with the day it stops working when the backend said. */
@Composable
private fun expiryText(
    expiresAt: Instant?,
    zone: TimeZone = TimeZone.currentSystemDefault(),
): String {
  if (expiresAt == null) return stringResource(Res.string.invite_description)
  val locale = currentScreenLocale()
  val formatter = remember(locale, zone) { DateFormatter.ofLocalizedDate(DateStyle.MEDIUM, locale) }
  return stringResource(
      Res.string.invite_description_until,
      formatter.format(expiresAt.toLocalDate(zone)),
  )
}

@Composable
private fun MutedText(text: StringResource) =
    Text(
        stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

@Composable
private fun ActionButton(
    label: StringResource,
    tag: String,
    outlined: Boolean = false,
    onClick: () -> Unit,
) =
    InvitationButton(
        onClick = onClick,
        enabled = true,
        modifier = Modifier.testTag(tag),
        outlined = outlined,
        minHeight = sheetButtonHeight,
    ) {
      Text(stringResource(label))
    }
