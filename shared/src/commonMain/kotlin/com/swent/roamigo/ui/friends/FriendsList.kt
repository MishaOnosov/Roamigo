// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.friends

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.friends_count
import com.swent.roamigo.shared.resources.friends_empty_description
import com.swent.roamigo.shared.resources.friends_empty_title
import com.swent.roamigo.shared.resources.friends_established_title
import com.swent.roamigo.shared.resources.friends_incoming_title
import com.swent.roamigo.shared.resources.friends_load_failed
import com.swent.roamigo.shared.resources.friends_loading
import com.swent.roamigo.shared.resources.friends_no_matches
import com.swent.roamigo.shared.resources.friends_no_matches_loaded
import com.swent.roamigo.shared.resources.friends_outgoing_title
import com.swent.roamigo.shared.resources.friends_profiles_failed
import com.swent.roamigo.shared.resources.friends_retry
import com.swent.roamigo.shared.resources.friends_search
import com.swent.roamigo.shared.resources.friends_search_loaded_only
import com.swent.roamigo.shared.resources.friends_session_ended
import com.swent.roamigo.shared.resources.friends_show_more
import com.swent.roamigo.shared.resources.friends_show_more_loading
import com.swent.roamigo.shared.resources.friends_title
import com.swent.roamigo.shared.resources.friends_total_unavailable
import com.swent.roamigo.shared.resources.ic_social_search
import com.swent.roamigo.ui.components.rememberNotImplementedAction
import com.swent.roamigo.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private val friendCountFontSize = 13.sp
private val friendCountLineHeight = 18.sp
private val searchCornerRadius = 12.dp

private fun FriendsUiState.matching(query: String): FriendsUiState {
  val needle = query.trim()
  if (needle.isEmpty()) return this
  return copy(
      friends = friends.filter { it.displayName.contains(needle, ignoreCase = true) },
      incomingRequests =
          incomingRequests.filter { it.displayName.contains(needle, ignoreCase = true) },
      outgoingRequests =
          outgoingRequests.filter { it.displayName.contains(needle, ignoreCase = true) },
  )
}

@Composable
private fun FriendsHeader(friendCount: Int?, totalUnavailable: Boolean) {
  Column(
      verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
  ) {
    Text(
        text = stringResource(Res.string.friends_title),
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
    )

    if (friendCount != null && friendCount > 0 || totalUnavailable) {
      Text(
          text =
              if (friendCount != null) {
                pluralStringResource(Res.plurals.friends_count, friendCount, friendCount)
              } else {
                stringResource(Res.string.friends_total_unavailable)
              },
          style =
              MaterialTheme.typography.bodySmall.copy(
                  fontSize = friendCountFontSize,
                  lineHeight = friendCountLineHeight,
              ),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
internal fun FriendsList(
    uiState: FriendsUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    onRetry: () -> Unit,
    onViewMapClick: ((String) -> Unit)?,
    onAcceptRequest: ((String) -> Unit)?,
    onDeclineRequest: ((String) -> Unit)?,
    onCancelRequest: ((String) -> Unit)?,
    onRemoveFriend: ((String) -> Unit)?,
    onShowMoreFriends: () -> Unit,
    modifier: Modifier = Modifier,
    showEmptyInline: Boolean = true,
) {
  val filtered = uiState.matching(query)
  LazyColumn(
      modifier = modifier.testTag(FriendsTestTags.friends_list),
      contentPadding =
          PaddingValues(
              top = Spacing.medium,
              bottom = Spacing.large,
          ),
      verticalArrangement = Arrangement.spacedBy(Spacing.large),
  ) {
    item(key = "header") { FriendsHeader(uiState.totalFriends, uiState.totalUnavailable) }
    statusItems(uiState, onRetry, showEmptyInline)
    if (uiState.hasRelationships || query.isNotEmpty()) {
      searchItem(query, onQueryChange)
    }
    // The search only sees the friends that are loaded, so say so instead of implying a full
    // search.
    if (uiState.hasMoreFriends && query.isNotBlank()) {
      item(key = "search_scope") {
        Text(
            pluralStringResource(
                Res.plurals.friends_search_loaded_only,
                uiState.friends.size,
                uiState.friends.size,
            ),
            modifier = Modifier.testTag(FriendsTestTags.friends_search_scope),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    incomingSection(filtered.incomingRequests, onAcceptRequest, onDeclineRequest)
    friendsSection(
        filtered.friends,
        onViewMapClick,
        onRemoveFriend,
        showTitle = uiState.incomingRequests.isNotEmpty() || uiState.outgoingRequests.isNotEmpty(),
    )
    if (uiState.hasMoreFriends) {
      item(key = "show_more_friends") {
        OutlinedButton(
            onClick = onShowMoreFriends,
            enabled = !uiState.isLoadingMoreFriends,
            modifier = Modifier.fillMaxWidth().testTag(FriendsTestTags.friends_show_more),
        ) {
          Text(
              stringResource(
                  if (uiState.isLoadingMoreFriends) Res.string.friends_show_more_loading
                  else Res.string.friends_show_more
              )
          )
        }
      }
    }
    outgoingSection(filtered.outgoingRequests, onCancelRequest)
    if (uiState.hasRelationships && query.isNotBlank() && !filtered.hasRelationships) {
      item(key = "no_matches") {
        Text(
            stringResource(
                if (uiState.hasMoreFriends) Res.string.friends_no_matches_loaded
                else Res.string.friends_no_matches
            )
        )
      }
    }
  }
}

private fun LazyListScope.statusItems(
    uiState: FriendsUiState,
    onRetry: () -> Unit,
    showEmptyInline: Boolean,
) {
  if (uiState.isLoading) {
    item(key = "loading") {
      val loadingDescription = stringResource(Res.string.friends_loading)
      LinearProgressIndicator(
          modifier =
              Modifier.fillMaxWidth().testTag(FriendsTestTags.friends_loading).semantics {
                contentDescription = loadingDescription
              },
      )
    }
  }
  uiState.loadError?.let { error ->
    item(key = "error") {
      Text(
          stringResource(
              when (error) {
                FriendsLoadError.RELATIONSHIPS -> Res.string.friends_load_failed
                FriendsLoadError.PROFILES -> Res.string.friends_profiles_failed
                FriendsLoadError.SESSION -> Res.string.friends_session_ended
              }
          ),
          modifier = Modifier.testTag(FriendsTestTags.friends_load_error),
      )
      if (error != FriendsLoadError.SESSION) {
        TextButton(onClick = onRetry, modifier = Modifier.testTag(FriendsTestTags.friends_retry)) {
          Text(stringResource(Res.string.friends_retry))
        }
      }
    }
  }
  if (
      showEmptyInline &&
          !uiState.hasRelationships &&
          !uiState.isLoading &&
          uiState.loadError == null
  ) {
    item(key = "empty") { EmptyFriendsState() }
  }
}

private fun LazyListScope.searchItem(query: String, onQueryChange: (String) -> Unit) {
  item(key = "search") { FriendsSearch(query, onQueryChange) }
}

private fun LazyListScope.incomingSection(
    requests: List<IncomingFriendRequestUiModel>,
    onAcceptRequest: ((String) -> Unit)?,
    onDeclineRequest: ((String) -> Unit)?,
) {
  if (requests.isNotEmpty()) {
    item(key = "incoming_title") { RelationshipSectionTitle(Res.string.friends_incoming_title) }
  }
  items(items = requests, key = { "incoming:${it.requestId}" }) { request ->
    IncomingRequestRow(
        request,
        onAccept =
            onAcceptRequest?.let { { it(request.requestId) } } ?: rememberNotImplementedAction(),
        onDecline =
            onDeclineRequest?.let { { it(request.requestId) } } ?: rememberNotImplementedAction(),
    )
  }
}

private fun LazyListScope.friendsSection(
    friends: List<FriendUiModel>,
    onViewMapClick: ((String) -> Unit)?,
    onRemoveFriend: ((String) -> Unit)?,
    showTitle: Boolean,
) {
  if (friends.isNotEmpty() && showTitle) {
    item(key = "friends_title") { RelationshipSectionTitle(Res.string.friends_established_title) }
  }
  items(items = friends, key = { friend -> "friend:${friend.userId}" }) { friend ->
    FriendRow(
        friend = friend,
        onViewMapClick =
            onViewMapClick?.let { callback -> { callback(friend.userId) } }
                ?: rememberNotImplementedAction(),
        onRemove =
            onRemoveFriend?.let { callback -> { friend.friendshipId?.let(callback) } }
                ?: rememberNotImplementedAction(),
    )
  }
}

private fun LazyListScope.outgoingSection(
    requests: List<OutgoingFriendRequestUiModel>,
    onCancelRequest: ((String) -> Unit)?,
) {
  if (requests.isNotEmpty()) {
    item(key = "outgoing_title") { RelationshipSectionTitle(Res.string.friends_outgoing_title) }
  }

  items(
      items = requests,
      key = { request -> "request:${request.userId}" },
  ) { request ->
    OutgoingRequestRow(
        request = request,
        onCancel =
            onCancelRequest?.let { callback ->
              {
                request.requestId?.let(callback)
                Unit
              }
            },
    )
  }
}

@Composable
private fun FriendsSearch(query: String, onQueryChange: (String) -> Unit) {
  val label = stringResource(Res.string.friends_search)
  TextField(
      value = query,
      onValueChange = onQueryChange,
      modifier = Modifier.fillMaxWidth().testTag(FriendsTestTags.friends_search),
      singleLine = true,
      textStyle = MaterialTheme.typography.bodyLarge,
      label = { Text(label) },
      leadingIcon = {
        Icon(
            imageVector = vectorResource(Res.drawable.ic_social_search),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(compactIconSize),
        )
      },
      shape = RoundedCornerShape(searchCornerRadius),
      colors =
          TextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
              unfocusedIndicatorColor = Color.Transparent,
          ),
  )
}

@Composable
private fun RelationshipSectionTitle(title: StringResource) {
  Text(
      stringResource(title),
      style = MaterialTheme.typography.titleSmall,
      modifier = Modifier.semantics { heading() },
  )
}

@Composable
internal fun EmptyFriendsState(modifier: Modifier = Modifier) {
  Column(
      modifier = modifier.fillMaxWidth().testTag(FriendsTestTags.friends_empty_state),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
  ) {
    Text(
        text = stringResource(Res.string.friends_empty_title),
        style = MaterialTheme.typography.titleLarge,
    )

    Text(
        text = stringResource(Res.string.friends_empty_description),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
