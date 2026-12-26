// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.location.LocationRepository
import com.swent.roamigo.model.notification.NotificationRepository
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.delete_account_title
import com.swent.roamigo.shared.resources.ic_social_arrow_back
import com.swent.roamigo.shared.resources.ic_social_bell
import com.swent.roamigo.shared.resources.ic_social_camera
import com.swent.roamigo.shared.resources.ic_social_keyboard_arrow_right
import com.swent.roamigo.shared.resources.ic_social_map_marker
import com.swent.roamigo.shared.resources.ic_social_user
import com.swent.roamigo.shared.resources.ic_social_users
import com.swent.roamigo.shared.resources.notifications_badge_number
import com.swent.roamigo.shared.resources.notifications_profile_description
import com.swent.roamigo.shared.resources.notifications_title
import com.swent.roamigo.shared.resources.notifications_unread_count
import com.swent.roamigo.shared.resources.profile_action_change
import com.swent.roamigo.shared.resources.profile_action_edit
import com.swent.roamigo.shared.resources.profile_action_view
import com.swent.roamigo.shared.resources.profile_description
import com.swent.roamigo.shared.resources.profile_display_name
import com.swent.roamigo.shared.resources.profile_email
import com.swent.roamigo.shared.resources.profile_location_sharing
import com.swent.roamigo.shared.resources.profile_location_sharing_description
import com.swent.roamigo.shared.resources.profile_log_out
import com.swent.roamigo.shared.resources.profile_log_out_cancel
import com.swent.roamigo.shared.resources.profile_log_out_message
import com.swent.roamigo.shared.resources.profile_log_out_title
import com.swent.roamigo.shared.resources.profile_picture
import com.swent.roamigo.shared.resources.profile_picture_description
import com.swent.roamigo.shared.resources.profile_sign_out_failed
import com.swent.roamigo.shared.resources.profile_signing_out
import com.swent.roamigo.shared.resources.profile_title
import com.swent.roamigo.shared.resources.social_incoming_invites_profile_description
import com.swent.roamigo.shared.resources.social_incoming_invites_title
import com.swent.roamigo.shared.resources.social_trip_details_back
import com.swent.roamigo.ui.components.AppBottomBar
import com.swent.roamigo.ui.components.DestructiveConfirmationDialog
import com.swent.roamigo.ui.components.DestructiveTextButton
import com.swent.roamigo.ui.components.rememberNotImplementedAction
import com.swent.roamigo.ui.image.RemoteImage
import com.swent.roamigo.ui.social.SocialBackHandler
import com.swent.roamigo.ui.theme.Spacing
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Connects [authRepository] to [ProfileScreen] and forwards successful sign-out.
 *
 * @param notificationRepository Supplies the Profile account's unread notification count.
 * @param locationRepository The app-wide instance, whose sharings are stopped before signing out
 *   because a signed-out user can no longer remove their published positions.
 * @param onEditNameClick Opens the display name setting; the card is not tappable while it is null.
 * @param onChangePictureClick Opens the profile picture setting; the card is not tappable while it
 *   is null.
 * @param onDeleteAccountClick Opens the account deletion screen; its button is hidden while it is
 *   null.
 * @param onStillSignedIn Called when Profile is shown with no sign-out in progress or completed: on
 *   first composition, and again when a sign-out fails. A failure can come after the account was
 *   already signed out, so callers must check the current user before acting on it. It is not
 *   called while signing out, nor after a successful sign-out, which calls [onSignedOut] instead.
 * @param endSession Ends the account's session when the user signs out.
 *
 * Navigation away from Profile is blocked while signing out (see [ProfileScreen]), because leaving
 * clears the ViewModel and would cancel the sign-out after sharing had already been stopped.
 */
@Composable
fun ProfileRoute(
    authRepository: AuthRepository,
    notificationRepository: NotificationRepository,
    locationRepository: LocationRepository,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
    onTripsClick: () -> Unit = rememberNotImplementedAction(),
    onFriendsClick: () -> Unit = rememberNotImplementedAction(),
    onMapClick: () -> Unit = {},
    onEditNameClick: (() -> Unit)? = null,
    onChangePictureClick: (() -> Unit)? = null,
    onNotificationsClick: (() -> Unit)? = null,
    onIncomingInvitationsClick: (() -> Unit)? = null,
    onDeleteAccountClick: (() -> Unit)? = null,
    endSession: suspend () -> Result<Unit> = { authRepository.signOut() },
    onStillSignedIn: () -> Unit = {},
) {
  val viewModel =
      viewModel(
          ProfileViewModel::class,
          key = PROFILE_VIEW_MODEL_KEY,
          factory =
              profileViewModelFactory(
                  authRepository,
                  notificationRepository,
                  locationRepository,
                  endSession,
              ),
      )
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()
  LaunchedEffect(state.signedOut) { if (state.signedOut) onSignedOut() }
  LaunchedEffect(state.signingOut, state.signedOut) {
    if (!state.signingOut && !state.signedOut) onStillSignedIn()
  }
  ProfileScreen(
      state = state,
      modifier = modifier,
      onTripsClick = onTripsClick,
      onFriendsClick = onFriendsClick,
      onSignOutClick = viewModel::signOut,
      onMapClick = onMapClick,
      onEditNameClick = onEditNameClick,
      onChangePictureClick = onChangePictureClick,
      unreadCount = unreadCount,
      onNotificationsClick = onNotificationsClick,
      onIncomingInvitationsClick = onIncomingInvitationsClick,
      onDeleteAccountClick = onDeleteAccountClick,
  )
}

/**
 * Key under which [ProfileRoute] stores its ViewModel, so [isProfileSigningOut] finds the same one.
 */
private const val PROFILE_VIEW_MODEL_KEY = "com.swent.roamigo.ui.profile.ProfileViewModel"

private fun profileViewModelFactory(
    authRepository: AuthRepository,
    notificationRepository: NotificationRepository,
    locationRepository: LocationRepository,
    endSession: suspend () -> Result<Unit>,
) = ProfileViewModel.factory(authRepository, notificationRepository, locationRepository, endSession)

/**
 * Whether the Profile shown by [owner] has a sign-out in progress or just completed.
 *
 * Reads the state held by Profile's own ViewModel, so the sign-out state has a single source of
 * truth. It shares [ProfileRoute]'s key and factory: a lookup that drifted from them would create a
 * second ViewModel that is never signing out. [owner] must be the store Profile's ViewModel lives
 * in, such as its back stack entry. The repositories and [endSession] must be the ones given to
 * [ProfileRoute]; they are only used if no ViewModel exists yet.
 */
fun isProfileSigningOut(
    owner: ViewModelStoreOwner,
    authRepository: AuthRepository,
    notificationRepository: NotificationRepository,
    locationRepository: LocationRepository,
    endSession: suspend () -> Result<Unit>,
): Boolean {
  val factory =
      profileViewModelFactory(
          authRepository,
          notificationRepository,
          locationRepository,
          endSession,
      )
  val state =
      ViewModelProvider.create(owner, factory)[PROFILE_VIEW_MODEL_KEY, ProfileViewModel::class]
          .uiState
          .value
  return state.signingOut || state.signedOut
}

/**
 * Shows the signed-in account. A null [onEditNameClick], [onChangePictureClick] or
 * [onDeleteAccountClick] hides its button, so the screen never offers an action that does nothing.
 *
 * While [ProfileUiState.signingOut] is true, which can last several seconds offline while the
 * downloaded data is cleared, the bottom bar, Back and the rows that open other screens do nothing
 * or are hidden. Leaving Profile would either cancel the sign-out, leaving the user signed in with
 * location sharing silently stopped, or let it finish unseen in the background.
 */
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    modifier: Modifier = Modifier,
    onTripsClick: () -> Unit = rememberNotImplementedAction(),
    onFriendsClick: () -> Unit = rememberNotImplementedAction(),
    onSignOutClick: () -> Unit = {},
    onMapClick: () -> Unit = {},
    onEditNameClick: (() -> Unit)? = null,
    onChangePictureClick: (() -> Unit)? = null,
    unreadCount: Int = 0,
    onNotificationsClick: (() -> Unit)? = null,
    onIncomingInvitationsClick: (() -> Unit)? = null,
    onDeleteAccountClick: (() -> Unit)? = null,
) {
  var confirmingLogOut by rememberSaveable { mutableStateOf(false) }
  val canLeave = !state.signingOut
  SocialBackHandler(enabled = state.signingOut) {}
  Scaffold(
      modifier = modifier,
      bottomBar = {
        AppBottomBar(
            onTripsClick = if (canLeave) onTripsClick else ({}),
            onMapClick = if (canLeave) onMapClick else ({}),
            tripsSelected = false,
            onFriendsClick = if (canLeave) onFriendsClick else ({}),
        )
      },
  ) { padding ->
    // Scaffold reports the footer height so the content is not drawn underneath it.
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(Spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
      // Only the content scrolls, so the button stays reachable with large fonts or small screens.
      Column(
          modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(Spacing.medium),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
              onClick = onTripsClick,
              enabled = canLeave,
              modifier = Modifier.testTag(ProfileTestTags.profile_back),
          ) {
            Icon(
                vectorResource(Res.drawable.ic_social_arrow_back),
                contentDescription = stringResource(Res.string.social_trip_details_back),
            )
          }
          Column {
            Text(
                stringResource(Res.string.profile_title),
                modifier = Modifier.testTag(ProfileTestTags.profile_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                stringResource(Res.string.profile_description),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Box(
              modifier =
                  Modifier.size(88.dp).background(MaterialTheme.colorScheme.secondary, CircleShape),
              contentAlignment = Alignment.Center,
          ) {
            Text(
                state.user.displayName.take(1),
                modifier = Modifier.testTag(ProfileTestTags.profile_avatar),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSecondary,
            )
            // Drawn over the initial, which stays visible while loading or if the photo fails.
            state.user.profilePictureUrl?.let { url ->
              RemoteImage(
                  url = url,
                  contentDescription = null,
                  contentScale = ContentScale.Crop,
                  modifier =
                      Modifier.fillMaxSize()
                          .clip(CircleShape)
                          .testTag(ProfileTestTags.profile_photo),
              )
            }
          }
          Text(
              state.user.displayName,
              modifier = Modifier.testTag(ProfileTestTags.profile_name),
              style = MaterialTheme.typography.titleLarge,
          )
          state.email?.let { email ->
            Text(
                stringResource(Res.string.profile_email, email),
                modifier = Modifier.testTag(ProfileTestTags.profile_email),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
          }
        }
        ProfileCardRow(
            Res.drawable.ic_social_user,
            stringResource(Res.string.profile_display_name),
            state.user.displayName,
            onClick = onEditNameClick?.takeIf { canLeave },
            actionLabel = Res.string.profile_action_edit,
        )
        ProfileCardRow(
            Res.drawable.ic_social_camera,
            stringResource(Res.string.profile_picture),
            stringResource(Res.string.profile_picture_description),
            onClick = onChangePictureClick?.takeIf { canLeave },
            actionLabel = Res.string.profile_action_change,
        )
        ProfileCardRow(
            Res.drawable.ic_social_map_marker,
            stringResource(Res.string.profile_location_sharing),
            stringResource(Res.string.profile_location_sharing_description),
            Modifier.testTag(ProfileTestTags.profile_location_sharing_row),
        )
        if (onNotificationsClick != null && !state.signedOut && canLeave) {
          ProfileNotificationsRow(unreadCount, onNotificationsClick)
        }
        if (onIncomingInvitationsClick != null && !state.signedOut && canLeave) {
          ProfileCardRow(
              Res.drawable.ic_social_users,
              stringResource(Res.string.social_incoming_invites_title),
              stringResource(Res.string.social_incoming_invites_profile_description),
              Modifier.testTag(ProfileTestTags.incoming_invites_profile),
              onClick = onIncomingInvitationsClick,
              actionLabel = Res.string.profile_action_view,
          )
        }
      }
      state.error?.let {
        Text(stringResource(it.message()), color = MaterialTheme.colorScheme.error)
      }
      OutlinedButton(
          onClick = { confirmingLogOut = true },
          enabled = !state.signedOut && !state.signingOut,
          modifier = Modifier.fillMaxWidth().testTag(ProfileTestTags.profile_log_out),
      ) {
        if (state.signingOut) {
          CircularProgressIndicator(
              modifier = Modifier.size(18.dp).testTag(ProfileTestTags.profile_signing_out_progress),
              strokeWidth = 2.dp,
          )
          Spacer(Modifier.width(Spacing.small))
          Text(stringResource(Res.string.profile_signing_out))
        } else {
          Text(stringResource(Res.string.profile_log_out))
        }
      }
      if (onDeleteAccountClick != null) {
        DestructiveTextButton(
            label = stringResource(Res.string.delete_account_title),
            onClick = onDeleteAccountClick,
            enabled = !state.signedOut && canLeave,
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(ProfileTestTags.profile_delete_account),
        )
      }
    }
  }

  if (confirmingLogOut) {
    DestructiveConfirmationDialog(
        title = stringResource(Res.string.profile_log_out_title),
        message = stringResource(Res.string.profile_log_out_message),
        confirmLabel = stringResource(Res.string.profile_log_out),
        dismissLabel = stringResource(Res.string.profile_log_out_cancel),
        onConfirm = {
          confirmingLogOut = false
          onSignOutClick()
        },
        onDismiss = { confirmingLogOut = false },
        confirmTestTag = ProfileTestTags.profile_log_out_confirm,
    )
  }
}

@Composable
private fun ProfileNotificationsRow(unreadCount: Int, onClick: () -> Unit) {
  val unreadDescription =
      pluralStringResource(Res.plurals.notifications_unread_count, unreadCount, unreadCount)
  ProfileCardRow(
      Res.drawable.ic_social_bell,
      stringResource(Res.string.notifications_title),
      stringResource(Res.string.notifications_profile_description),
      Modifier.testTag(ProfileTestTags.profile_notifications_row).semantics {
        if (unreadCount > 0) stateDescription = unreadDescription
      },
      onClick = onClick,
      chevronTag = ProfileTestTags.profile_notifications_chevron,
  ) {
    if (unreadCount > 0) {
      Badge(Modifier.clearAndSetSemantics {}) {
        Text(stringResource(Res.string.notifications_badge_number, unreadCount))
      }
    }
  }
}

/**
 * One account setting on an outlined card. With an [onClick] the whole card opens its setting and
 * ends in a chevron; without one it only shows the value, so the screen never offers a tap that
 * does nothing.
 */
@Composable
private fun ProfileCardRow(
    icon: DrawableResource,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    chevronTag: String? = null,
    actionLabel: StringResource? = null,
    trailing: @Composable () -> Unit = {},
) {
  val content: @Composable () -> Unit = {
    Row(
        modifier =
            Modifier.heightIn(min = 64.dp)
                .padding(horizontal = Spacing.cardPadding, vertical = Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
          painterResource(icon),
          contentDescription = null,
          modifier = Modifier.size(22.dp),
          tint = MaterialTheme.colorScheme.onSurface,
      )
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      trailing()
      if (onClick != null && actionLabel != null) {
        Surface(
            modifier = if (chevronTag != null) Modifier.testTag(chevronTag) else Modifier,
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
              stringResource(actionLabel),
              modifier = Modifier.padding(horizontal = Spacing.small, vertical = 3.dp),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
          )
        }
      } else if (onClick != null) {
        Icon(
            vectorResource(Res.drawable.ic_social_keyboard_arrow_right),
            contentDescription = null,
            modifier =
                Modifier.size(18.dp).let { if (chevronTag != null) it.testTag(chevronTag) else it },
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
  val shape = MaterialTheme.shapes.medium
  val color = MaterialTheme.colorScheme.surface
  val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  if (onClick != null) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = color,
        border = border,
        content = content,
    )
  } else {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = color,
        border = border,
        content = content,
    )
  }
}

private fun ProfileError.message(): StringResource =
    when (this) {
      ProfileError.SIGN_OUT_FAILED -> Res.string.profile_sign_out_failed
    }
