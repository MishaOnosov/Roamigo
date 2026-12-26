// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.friends

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.dp
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.friends_accept_failed
import com.swent.roamigo.shared.resources.friends_add_friend
import com.swent.roamigo.shared.resources.friends_cancel_request_conflict
import com.swent.roamigo.shared.resources.friends_cancel_request_failed
import com.swent.roamigo.shared.resources.friends_cancel_request_network
import com.swent.roamigo.shared.resources.friends_cancel_request_permission
import com.swent.roamigo.shared.resources.friends_decline_failed
import com.swent.roamigo.shared.resources.friends_remove
import com.swent.roamigo.shared.resources.friends_remove_confirm_cancel
import com.swent.roamigo.shared.resources.friends_remove_confirm_message
import com.swent.roamigo.shared.resources.friends_remove_confirm_title
import com.swent.roamigo.shared.resources.friends_remove_failed
import com.swent.roamigo.shared.resources.friends_remove_unknown_message
import com.swent.roamigo.shared.resources.friends_unknown_traveler
import com.swent.roamigo.ui.components.AppBottomBar
import com.swent.roamigo.ui.components.PrimaryButton
import com.swent.roamigo.ui.components.markNotImplemented
import com.swent.roamigo.ui.components.rememberNotImplementedAction
import com.swent.roamigo.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val addFriendMinimumHeight = 50.dp
private val addFriendVerticalPadding = 15.dp

/**
 * Renders the Friends list from presentation-ready state and forwards user actions to the caller.
 *
 * Friendship data, navigation, and persistence are intentionally handled outside this screen.
 *
 * @param uiState the state displayed by the screen.
 * @param modifier the modifier applied to the screen.
 * @param onAddFriendClick invoked when the user selects the add-friend action.
 * @param onViewMapClick invoked with a friend's user ID when the user selects their map action.
 * @param onTripsClick invoked when the Trips destination is selected.
 * @param onMapClick invoked when the Map destination is selected.
 * @param onRetry invoked when a relationship or profile load should be retried.
 * @param onAcceptRequest invoked with the incoming request ID to accept.
 * @param onDeclineRequest invoked with the incoming request ID to decline.
 * @param onRemoveFriend invoked with the friendship ID to remove.
 * @param onShowMoreFriends invoked to load more friends, offered while [FriendsUiState] has more.
 * @param onDismissActionFailure reports the displayed failure when dismissed or the screen leaves.
 */
@Composable
fun FriendsScreen(
    uiState: FriendsUiState,
    modifier: Modifier = Modifier,
    onAddFriendClick: () -> Unit = rememberNotImplementedAction(),
    onViewMapClick: ((String) -> Unit)? = null,
    onTripsClick: () -> Unit = rememberNotImplementedAction(),
    onMapClick: () -> Unit = rememberNotImplementedAction(),
    onRetry: () -> Unit = rememberNotImplementedAction(),
    onAcceptRequest: ((String) -> Unit)? = null,
    onDeclineRequest: ((String) -> Unit)? = null,
    onRemoveFriend: ((String) -> Unit)? = null,
    onShowMoreFriends: () -> Unit = {},
    onDismissActionFailure: (FriendsActionFailure) -> Unit = {},
    onCancelRequest: ((String) -> Unit)? = null,
) {
  var query by rememberSaveable { mutableStateOf("") }
  var pendingRemoval by remember { mutableStateOf<FriendUiModel?>(null) }

  val confirmableFriend = pendingRemoval?.let { selected ->
    uiState.friends.find {
      it.friendshipId == selected.friendshipId &&
          it.userId == selected.userId &&
          it.friendshipId != null &&
          !it.isProcessing
    }
  }
  LaunchedEffect(pendingRemoval, confirmableFriend) {
    if (pendingRemoval != null && confirmableFriend == null) {
      pendingRemoval = null
    }
  }
  val isChangingConfigurations = rememberIsChangingConfigurations()
  val snackbarHostState = remember { SnackbarHostState() }
  val actionFailure = uiState.actionFailure
  val currentOnDismissActionFailure by rememberUpdatedState(onDismissActionFailure)
  if (actionFailure != null) {
    val actionMessage =
        stringResource(
            when (actionFailure.action) {
              FriendsAction.ACCEPT -> Res.string.friends_accept_failed
              FriendsAction.DECLINE -> Res.string.friends_decline_failed
              FriendsAction.CANCEL ->
                  when (actionFailure.reason) {
                    FriendsActionFailureReason.NETWORK -> Res.string.friends_cancel_request_network
                    FriendsActionFailureReason.CONFLICT ->
                        Res.string.friends_cancel_request_conflict
                    FriendsActionFailureReason.PERMISSION ->
                        Res.string.friends_cancel_request_permission
                    FriendsActionFailureReason.OTHER -> Res.string.friends_cancel_request_failed
                  }
              FriendsAction.REMOVE -> Res.string.friends_remove_failed
            }
        )
    LaunchedEffect(actionFailure) {
      try {
        snackbarHostState.showSnackbar(
            message = actionMessage,
            withDismissAction = true,
            duration = SnackbarDuration.Indefinite,
        )
      } finally {
        // Recreation retains the ViewModel, so the next screen must still show this failure.
        if (!isChangingConfigurations()) {
          currentOnDismissActionFailure(actionFailure)
        }
      }
    }
  }
  if (confirmableFriend != null) {
    AlertDialog(
        onDismissRequest = { pendingRemoval = null },
        modifier = Modifier.testTag(FriendsTestTags.friends_remove_confirm_dialog),
        title = { Text(stringResource(Res.string.friends_remove_confirm_title)) },
        text = {
          val unknown = stringResource(Res.string.friends_unknown_traveler)

          Text(
              text =
                  if (confirmableFriend.displayName == unknown) {
                    stringResource(Res.string.friends_remove_unknown_message)
                  } else {
                    stringResource(
                        Res.string.friends_remove_confirm_message,
                        confirmableFriend.displayName,
                    )
                  }
          )
        },
        confirmButton = {
          Button(
              onClick = {
                val target = confirmableFriend.friendshipId
                pendingRemoval = null

                if (target != null) {
                  onRemoveFriend?.invoke(target)
                }
              },
              modifier = Modifier.testTag(FriendsTestTags.friends_remove_confirm_action),
          ) {
            Text(stringResource(Res.string.friends_remove))
          }
        },
        dismissButton = {
          TextButton(
              onClick = { pendingRemoval = null },
              modifier = Modifier.testTag(FriendsTestTags.friends_remove_dismiss_action),
          ) {
            Text(stringResource(Res.string.friends_remove_confirm_cancel))
          }
        },
    )
  }

  Scaffold(
      modifier = modifier.fillMaxSize().testTag(FriendsTestTags.friends_screen),
      snackbarHost = {
        SnackbarHost(snackbarHostState, Modifier.testTag(FriendsTestTags.friends_action_error))
      },
      bottomBar = {
        AppBottomBar(
            onTripsClick = onTripsClick,
            onMapClick = onMapClick,
            tripsSelected = false,
            onFriendsClick = {},
            friendsSelected = true,
        )
      },
      containerColor = MaterialTheme.colorScheme.background,
  ) { innerPadding ->
    Column(
        modifier =
            Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = Spacing.screenPadding)
    ) {
      BoxWithConstraints(
          modifier = Modifier.fillMaxWidth().weight(1f),
      ) {
        // Center the empty state when enough vertical space is available.
        // On shorter screens, keep it inside the scrollable list.
        val centerEmptyState =
            !uiState.hasRelationships &&
                !uiState.isLoading &&
                uiState.loadError == null &&
                query.isBlank() &&
                maxHeight >= 300.dp

        FriendsList(
            uiState = uiState,
            query = query,
            onQueryChange = { query = it },
            onRetry = onRetry,
            onViewMapClick = onViewMapClick,
            onAcceptRequest = onAcceptRequest,
            onDeclineRequest = onDeclineRequest,
            onCancelRequest = onCancelRequest,
            onRemoveFriend =
                onRemoveFriend?.let {
                  { id ->
                    uiState.friends
                        .find { it.friendshipId == id }
                        ?.let { friend -> pendingRemoval = friend }
                    Unit
                  }
                },
            onShowMoreFriends = onShowMoreFriends,
            modifier = Modifier.fillMaxSize(),
            showEmptyInline = !centerEmptyState,
        )

        if (centerEmptyState) {
          EmptyFriendsState(
              modifier = Modifier.align(Alignment.Center),
          )
        }
      }

      PrimaryButton(
          onClick = onAddFriendClick,
          modifier =
              Modifier.fillMaxWidth()
                  .padding(bottom = Spacing.large)
                  .heightIn(min = addFriendMinimumHeight)
                  .testTag(FriendsTestTags.friends_add_friend)
                  .markNotImplemented(onAddFriendClick),
          shape = MaterialTheme.shapes.small,
          contentPadding =
              PaddingValues(
                  horizontal = Spacing.screenPadding,
                  vertical = addFriendVerticalPadding,
              ),
      ) {
        Text(stringResource(Res.string.friends_add_friend))
      }
    }
  }
}
