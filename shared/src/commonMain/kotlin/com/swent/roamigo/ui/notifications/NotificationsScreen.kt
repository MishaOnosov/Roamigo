// AI assistance was used for implementation support.
package com.swent.roamigo.ui.notifications

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.notification.Notification
import com.swent.roamigo.model.notification.NotificationEvent
import com.swent.roamigo.model.time.DateFormatter
import com.swent.roamigo.model.time.DateStyle
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.ic_social_card_travel
import com.swent.roamigo.shared.resources.ic_social_chevron_left
import com.swent.roamigo.shared.resources.ic_social_chevron_right
import com.swent.roamigo.shared.resources.ic_social_how_to_vote
import com.swent.roamigo.shared.resources.ic_social_mark_read
import com.swent.roamigo.shared.resources.notifications_back
import com.swent.roamigo.shared.resources.notifications_empty
import com.swent.roamigo.shared.resources.notifications_load_failed
import com.swent.roamigo.shared.resources.notifications_loading
import com.swent.roamigo.shared.resources.notifications_mark_read
import com.swent.roamigo.shared.resources.notifications_mark_read_failed
import com.swent.roamigo.shared.resources.notifications_marking_read
import com.swent.roamigo.shared.resources.notifications_open
import com.swent.roamigo.shared.resources.notifications_read
import com.swent.roamigo.shared.resources.notifications_retry
import com.swent.roamigo.shared.resources.notifications_title
import com.swent.roamigo.shared.resources.notifications_trip_invitation
import com.swent.roamigo.shared.resources.notifications_trip_invitation_to
import com.swent.roamigo.shared.resources.notifications_trip_invited_by
import com.swent.roamigo.shared.resources.notifications_trip_inviter_unknown
import com.swent.roamigo.shared.resources.notifications_trip_vote
import com.swent.roamigo.shared.resources.notifications_unread
import com.swent.roamigo.ui.social.currentScreenLocale
import com.swent.roamigo.ui.theme.Spacing
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val backButtonSize = 48.dp
private val backChevronSize = 24.dp
private val headerTitleGap = 4.dp
private val notificationBorderWidth = 1.dp
private val notificationIconSize = 24.dp
private val markReadProgressSize = 20.dp
private val markReadProgressStrokeWidth = 2.dp

/** Renders the inbox and keeps opening an entry separate from marking it as read. */
@Composable
fun NotificationsScreen(
    uiState: NotificationsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenNotification: (Notification) -> Unit,
    onMarkAsRead: (String) -> Unit,
    modifier: Modifier = Modifier,
    zoneId: TimeZone = TimeZone.currentSystemDefault(),
) {
  val locale = currentScreenLocale()
  val timestamps =
      remember(locale, zoneId) {
        DateFormatter.ofLocalizedDateTime(DateStyle.MEDIUM, DateStyle.SHORT, locale)
      }
  val loadingLabel = stringResource(Res.string.notifications_loading)

  Scaffold(
      modifier = modifier.fillMaxSize().testTag(NotificationsTestTags.notifications_screen),
      containerColor = MaterialTheme.colorScheme.background,
      topBar = { NotificationsHeader(onBack) },
  ) { padding ->
    LazyColumn(
        modifier =
            Modifier.fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .testTag(NotificationsTestTags.notifications_list),
        contentPadding =
            PaddingValues(horizontal = Spacing.screenPadding, vertical = Spacing.large),
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
    ) {
      when (uiState.loadState) {
        NotificationsLoadState.LOADING ->
            item(key = "loading") {
              Box(
                  Modifier.fillMaxWidth().padding(Spacing.medium),
                  contentAlignment = Alignment.Center,
              ) {
                CircularProgressIndicator(Modifier.semantics { contentDescription = loadingLabel })
              }
            }
        NotificationsLoadState.FAILED ->
            item(key = "load-error") {
              Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                Text(
                    stringResource(Res.string.notifications_load_failed),
                    color = MaterialTheme.colorScheme.error,
                )
                OutlinedButton(onClick = onRetry) {
                  Text(stringResource(Res.string.notifications_retry))
                }
              }
            }
        NotificationsLoadState.READY ->
            if (uiState.notifications.isEmpty()) {
              item(key = "empty") {
                Text(
                    stringResource(Res.string.notifications_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
        NotificationsLoadState.SESSION_ENDED -> {
          // Hide private entries while the route closes the inbox.
          return@LazyColumn
        }
      }
      items(uiState.notifications, key = { "notification/${it.uid}" }) { entry ->
        NotificationRow(
            entry = entry,
            timestamp = timestamps.format(entry.createdAt.toLocalDateTime(zoneId)),
            markingRead = entry.uid in uiState.markingReadIds,
            readFailed = entry.uid in uiState.failedReadIds,
            onOpen = { onOpenNotification(entry) },
            onMarkAsRead = { onMarkAsRead(entry.uid) },
        )
      }
    }
  }
}

@Composable
private fun NotificationsHeader(onBack: () -> Unit) {
  Row(
      modifier =
          Modifier.fillMaxWidth()
              .windowInsetsPadding(
                  WindowInsets.safeDrawing.only(
                      WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                  )
              )
              .padding(horizontal = Spacing.screenPadding)
              .padding(top = Spacing.medium),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(onClick = onBack, modifier = Modifier.size(backButtonSize)) {
      Icon(
          painterResource(chevronResource(back = true)),
          contentDescription = stringResource(Res.string.notifications_back),
          modifier = Modifier.size(backChevronSize),
      )
    }
    Text(
        stringResource(Res.string.notifications_title),
        modifier = Modifier.padding(start = headerTitleGap).semantics { heading() },
        style = MaterialTheme.typography.headlineMedium,
    )
  }
}

@Composable
private fun NotificationRow(
    entry: Notification,
    timestamp: String,
    markingRead: Boolean,
    readFailed: Boolean,
    onOpen: () -> Unit,
    onMarkAsRead: () -> Unit,
) {
  val presentation = entry.event.presentation(onOpen)
  val openAction =
      presentation.onOpen?.let { open ->
        Modifier.clickable(
            onClickLabel = stringResource(Res.string.notifications_open),
            role = Role.Button,
            onClick = open,
        )
      } ?: Modifier
  val readStatus =
      stringResource(
          if (entry.isRead) Res.string.notifications_read else Res.string.notifications_unread
      )

  Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.small,
      color =
          if (entry.isRead) MaterialTheme.colorScheme.surface
          else MaterialTheme.colorScheme.surfaceVariant,
      border =
          if (entry.isRead) {
            BorderStroke(notificationBorderWidth, MaterialTheme.colorScheme.outlineVariant)
          } else null,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Row(
          modifier =
              Modifier.weight(1f)
                  .testTag(NotificationsTestTags.notifications_row_prefix + entry.uid)
                  .semantics { stateDescription = readStatus }
                  .then(openAction)
                  .padding(horizontal = Spacing.cardPadding, vertical = Spacing.medium),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
      ) {
        Icon(
            painter = presentation.icon,
            contentDescription = null,
            modifier = Modifier.size(notificationIconSize),
            tint = MaterialTheme.colorScheme.onSurface,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
        ) {
          Text(
              presentation.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = if (entry.isRead) FontWeight.Medium else FontWeight.Bold,
          )
          presentation.subtitle?.let { subtitle ->
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
              timestamp,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (readFailed) {
            Text(
                stringResource(Res.string.notifications_mark_read_failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
          }
        }
        if (presentation.onOpen != null) {
          Icon(
              painterResource(chevronResource(back = false)),
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      if (!entry.isRead) {
        MarkReadButton(
            notificationId = entry.uid,
            title = presentation.title,
            markingRead = markingRead,
            onMarkAsRead = onMarkAsRead,
        )
      }
    }
  }
}

private data class NotificationPresentation(
    val title: String,
    val icon: Painter,
    val subtitle: String? = null,
    val onOpen: (() -> Unit)? = null,
)

@Composable
private fun NotificationEvent.presentation(onOpen: () -> Unit): NotificationPresentation =
    when (this) {
      is NotificationEvent.TripVoteCreated ->
          NotificationPresentation(
              title = stringResource(Res.string.notifications_trip_vote),
              icon = painterResource(Res.drawable.ic_social_how_to_vote),
              onOpen = onOpen,
          )
      is NotificationEvent.TripInvitationReceived ->
          NotificationPresentation(
              title =
                  tripName?.let { stringResource(Res.string.notifications_trip_invitation_to, it) }
                      ?: stringResource(Res.string.notifications_trip_invitation),
              icon = painterResource(Res.drawable.ic_social_card_travel),
              subtitle =
                  inviterName?.let { stringResource(Res.string.notifications_trip_invited_by, it) }
                      ?: stringResource(Res.string.notifications_trip_inviter_unknown),
              onOpen = onOpen,
          )
    }

@Composable
private fun MarkReadButton(
    notificationId: String,
    title: String,
    markingRead: Boolean,
    onMarkAsRead: () -> Unit,
) {
  val label =
      stringResource(
          if (markingRead) Res.string.notifications_marking_read
          else Res.string.notifications_mark_read,
          title,
      )
  IconButton(
      onClick = onMarkAsRead,
      enabled = !markingRead,
      modifier =
          Modifier.testTag(NotificationsTestTags.notifications_mark_read_prefix + notificationId)
              .semantics { contentDescription = label },
  ) {
    if (markingRead) {
      CircularProgressIndicator(
          Modifier.size(markReadProgressSize),
          strokeWidth = markReadProgressStrokeWidth,
      )
    } else {
      Icon(painterResource(Res.drawable.ic_social_mark_read), contentDescription = null)
    }
  }
}

@Composable
private fun chevronResource(back: Boolean): DrawableResource =
    if (back == (LocalLayoutDirection.current == LayoutDirection.Ltr))
        Res.drawable.ic_social_chevron_left
    else Res.drawable.ic_social_chevron_right
