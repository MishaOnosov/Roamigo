// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trip.inviting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.friends.FriendRepository
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.inviting.DirectInvitationKey
import com.swent.roamigo.model.trip.inviting.TripInvitationService
import com.swent.roamigo.model.users.UserRepository
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.direct_invite_friends_description
import com.swent.roamigo.shared.resources.direct_invite_full
import com.swent.roamigo.shared.resources.direct_invite_member
import com.swent.roamigo.shared.resources.direct_invite_no_friends
import com.swent.roamigo.shared.resources.direct_invite_pending
import com.swent.roamigo.shared.resources.direct_invite_profiles_partial
import com.swent.roamigo.shared.resources.direct_invite_profiles_unavailable
import com.swent.roamigo.shared.resources.direct_invite_revoke
import com.swent.roamigo.shared.resources.direct_invite_revoke_for
import com.swent.roamigo.shared.resources.direct_invite_send_to
import com.swent.roamigo.shared.resources.direct_invite_working
import com.swent.roamigo.shared.resources.friends_unknown_traveler
import com.swent.roamigo.shared.resources.home_trips_invite
import com.swent.roamigo.ui.friends.InitialAvatar
import com.swent.roamigo.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val inviteAvatarSize = 36.dp

/** One sheet owns both tab ViewModels and observes a single account session. */
@Composable
fun DirectInvitationSheetRoute(
    tripId: String,
    service: TripInvitationService,
    friendRepository: FriendRepository,
    tripRepository: TripRepository,
    userRepository: UserRepository,
    authRepository: AuthRepository,
    onDismiss: () -> Unit,
) {
  val userId =
      rememberInvitationAccount(
          authRepository = authRepository,
          currentUserId = authRepository.getCurrentUser()?.uid.orEmpty(),
          onEnded = onDismiss,
          scopeKey = tripId,
      ) ?: return

  CompositionLocalProvider(LocalViewModelStoreOwner provides rememberViewModelStoreOwner()) {
    val model: InviteFriendsViewModel =
        viewModel(
            key = "invite_friends_${tripId}_$userId",
            factory =
                InviteFriendsViewModel.factory(
                    tripId,
                    userId,
                    service,
                    friendRepository,
                    tripRepository,
                    userRepository,
                    authRepository,
                ),
        )

    InvitationSessionEndEffect(
        state = model.uiState,
        onEnded = onDismiss,
    ) {
      it.loadState
    }

    InviteRoute(
        tripId = tripId,
        service = service,
        sessionActive = model::isSessionActive,
        friendsContent = {
          val state by model.uiState.collectAsStateWithLifecycle()

          LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.refreshOnResume() }

          InviteFriendsScreen(
              state,
              model::refresh,
              model::send,
              model::revoke,
          )
        },
        onDismiss = onDismiss,
    )
  }
}

/** Renders only presentation state; rows pass the exact invitation generation back to the model. */
@Composable
fun InviteFriendsScreen(
    state: InviteFriendsUiState,
    onRefresh: () -> Unit,
    onSend: (String) -> Unit,
    onRevoke: (String, DirectInvitationKey) -> Unit,
    modifier: Modifier = Modifier,
) {
  LazyColumn(
      modifier = modifier.fillMaxWidth().testTag(C.Tag.invite_friends_list),
      contentPadding =
          PaddingValues(
              horizontal = Spacing.screenPadding,
              vertical = Spacing.large,
          ),
      verticalArrangement = Arrangement.spacedBy(Spacing.medium),
  ) {
    if (state.loadState == InvitationLoadState.SESSION_ENDED) {
      return@LazyColumn
    }

    item {
      Text(
          stringResource(Res.string.direct_invite_friends_description),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    invitationActionErrorItem(state.actionError)

    invitationStateItems(
        loadState = state.loadState,
        isEmpty = state.friends.isEmpty(),
        emptyText = Res.string.direct_invite_no_friends,
    )

    if (state.loadState == InvitationLoadState.READY) {
      val profileMessage =
          when (state.profileAvailability) {
            ProfileAvailability.COMPLETE -> null
            ProfileAvailability.PARTIAL -> Res.string.direct_invite_profiles_partial
            ProfileAvailability.UNAVAILABLE -> Res.string.direct_invite_profiles_unavailable
          }
      profileMessage?.let { message ->
        item(key = "profile-feedback") {
          InvitationError(message, tag = C.Tag.direct_invite_profile_feedback)
        }
      }
    }

    if (state.isFull) {
      item(key = "full") { Text(stringResource(Res.string.direct_invite_full)) }
    }

    invitationRefreshItem(
        loadState = state.loadState,
        isProcessing = state.processingUserId != null,
        onRefresh = onRefresh,
        plain = true,
    )

    items(state.friends, key = { "friend/${it.userId}" }) { friend ->
      InviteFriendItem(
          friend,
          enabled = state.canAct,
          sendEnabled = state.canSendTo(friend),
          processing = friend.userId == state.processingUserId,
          onSend = { onSend(friend.userId) },
          onRevoke = { friend.pendingKey?.let { onRevoke(friend.userId, it) } },
      )
    }
  }
}

@Composable
private fun InviteFriendItem(
    friend: InviteFriendRow,
    enabled: Boolean,
    sendEnabled: Boolean,
    processing: Boolean,
    onSend: () -> Unit,
    onRevoke: () -> Unit,
) {
  val name = friend.name ?: stringResource(Res.string.friends_unknown_traveler)

  Row(
      Modifier.fillMaxWidth().testTag(C.Tag.invite_friend_row_prefix + friend.userId),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(Spacing.small),
  ) {
    InitialAvatar(
        friend.name.orEmpty(),
        friend.userId,
        friend.photoUrl,
        compact = true,
        size = inviteAvatarSize,
    )

    Column(Modifier.weight(1f)) {
      Text(name, style = MaterialTheme.typography.titleMedium)

      val status =
          when {
            processing -> Res.string.direct_invite_working
            friend.isMember -> Res.string.direct_invite_member
            friend.pendingKey != null -> Res.string.direct_invite_pending
            else -> null
          }

      status?.let {
        Text(
            stringResource(it),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (!friend.isMember) {
      if (friend.pendingKey != null) {
        val label = stringResource(Res.string.direct_invite_revoke_for, name)

        OutlinedButton(
            onClick = onRevoke,
            enabled = enabled,
            shape = CircleShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier =
                Modifier.testTag(C.Tag.invite_friend_revoke_prefix + friend.userId).semantics {
                  contentDescription = label
                },
        ) {
          Text(stringResource(Res.string.direct_invite_revoke))
        }
      } else {
        val label = stringResource(Res.string.direct_invite_send_to, name)

        Button(
            onClick = onSend,
            enabled = sendEnabled,
            shape = CircleShape,
            modifier =
                Modifier.testTag(C.Tag.invite_friend_send_prefix + friend.userId).semantics {
                  contentDescription = label
                },
        ) {
          Text(stringResource(Res.string.home_trips_invite))
        }
      }
    }
  }
}
