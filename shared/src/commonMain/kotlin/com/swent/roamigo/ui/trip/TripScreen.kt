// Implemented with assistance from OpenAI Codex.
package com.swent.roamigo.ui.trip

import org.jetbrains.compose.resources.StringResource
import com.swent.roamigo.ui.trip.currentDateLocale
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.trip_add_menu
import com.swent.roamigo.shared.resources.trip_day_of
import com.swent.roamigo.shared.resources.trip_details_back
import com.swent.roamigo.shared.resources.trip_details_tab
import com.swent.roamigo.shared.resources.trip_details_votes
import com.swent.roamigo.shared.resources.trip_itinerary_tab
import com.swent.roamigo.shared.resources.trip_map_pause_sharing
import com.swent.roamigo.shared.resources.trip_options
import com.swent.roamigo.shared.resources.trip_ready_photo_credit
import com.swent.roamigo.shared.resources.trip_share
import com.swent.roamigo.shared.resources.trip_sharing_stop_failed
import com.swent.roamigo.shared.resources.trip_sharing_stop_retry
import com.swent.roamigo.shared.resources.trip_sync_sent
import com.swent.roamigo.shared.resources.trip_sync_sent_both
import com.swent.roamigo.shared.resources.trip_sync_sent_changes
import com.swent.roamigo.shared.resources.trip_sync_sent_photos
import com.swent.roamigo.shared.resources.trips_nav_map
import com.swent.roamigo.shared.resources.trips_nav_photos
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabIndicatorScope
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.sync.TripSentWork
import com.swent.roamigo.model.sync.TripSyncState
import com.swent.roamigo.model.time.DateFormatter
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.components.AppBottomBar
import com.swent.roamigo.ui.components.PhotoCreditsDialog
import com.swent.roamigo.ui.map.MemberDisplayInfo
import com.swent.roamigo.ui.theme.LightStatusBarContent
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.components.EndedTripBanner
import com.swent.roamigo.ui.trip.components.TripMemberAvatars
import com.swent.roamigo.ui.trip.components.TripSyncLine
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil

/** What the header of a trip shows. */
data class TripHeaderUiState(
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val memberCount: Int,
    val members: List<MemberDisplayInfo> = emptyList(),
)

/**
 * The sections of the trip screen, with the string resource of each one's title. Sections with
 * [isTab] have a tab; the others are opened from the Details tab and left with Back.
 */
enum class TripSection(val label: StringResource, val isTab: Boolean = true) {
  Detail(Res.string.trip_details_tab),
  Itinerary(Res.string.trip_itinerary_tab),
  Votes(Res.string.trip_details_votes),
  Map(Res.string.trips_nav_map, isTab = false),
  Photos(Res.string.trips_nav_photos, isTab = false),
}

/**
 * Renders the trip header and navigation around the selected section's [content]. The map and the
 * photos have a title of their own, so they get a compact row instead of the header and the tabs.
 *
 * @param onShareClick opens the invitation of the trip; `null` when this user cannot invite.
 * @param onMoreClick opens the options of the trip; `null` until the trip is known.
 * @param onRetryStopSharing tries again to stop sharing the location with an ended trip. When not
 *   null, the last attempt failed and the screen says so.
 * @param sentConfirmation what a sync just sent of the trip, shown once as a snackbar, after which
 *   [onConfirmationShown] is called; `null` when there is nothing to confirm.
 */
@Composable
fun TripScreen(
    trip: TripHeaderUiState?,
    selectedTab: TripSection,
    isSharing: Boolean,
    syncState: TripSyncState?,
    lastConfirmedAt: Instant?,
    today: LocalDate,
    zone: TimeZone,
    onBack: () -> Unit,
    onTabSelected: (TripSection) -> Unit,
    onPauseSharing: () -> Unit,
    onMembersClick: () -> Unit,
    onTripsClick: () -> Unit,
    onMapClick: () -> Unit,
    onPhotosClick: () -> Unit,
    onFriendsClick: () -> Unit,
    modifier: Modifier = Modifier,
    tripId: String? = null,
    photo: DestinationPhoto? = null,
    onAddClick: (() -> Unit)? = null,
    onShareClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    showEndedBanner: Boolean = false,
    onRetryStopSharing: (() -> Unit)? = null,
    sentConfirmation: TripSentWork?,
    onConfirmationShown: (TripSentWork) -> Unit,
    content: @Composable () -> Unit,
) {
  val snackbars = remember { SnackbarHostState() }
  val confirmation = sentConfirmation?.let { sentWorkMessage(it) }
  LaunchedEffect(sentConfirmation, confirmation) {
    if (sentConfirmation == null || confirmation == null) return@LaunchedEffect
    snackbars.showSnackbar(confirmation, withDismissAction = true)
    onConfirmationShown(sentConfirmation)
  }
  val compact = !selectedTab.isTab
  val screenSize = currentScreenSize()
  val landscape = screenSize.landscape
  // Large text on a short screen would leave no room for the content under the full header.
  val textHeight = screenSize.heightDp / LocalDensity.current.fontScale
  val textWidth = screenSize.widthDp / LocalDensity.current.fontScale
  val cramped = textHeight < CRAMPED_HEIGHT_DP
  // Beside the name or the dates where there is room, and under the tabs otherwise.
  val syncInHeader = !cramped && (compact || (landscape && trip != null))
  val syncLine: @Composable (Modifier) -> Unit = { syncModifier ->
    TripSyncLine(syncState, lastConfirmedAt, today, zone, syncModifier, singleLine = cramped)
  }
  val pauseSharing = onPauseSharing.takeIf { isSharing && selectedTab != TripSection.Map }
  val short = textHeight < SHORT_HEIGHT_DP
  // Each tab starts with the header open.
  val collapse = remember(selectedTab, landscape, short) { HeaderCollapse() }
  // The details of a trip are drawn over its photo, where the screen leaves room for one.
  val immersive = selectedTab == TripSection.Detail && !cramped
  var backdropLoaded by remember(photo?.imageUrl) { mutableStateOf(false) }
  if (immersive) LightStatusBarContent()
  Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    if (immersive) TripPhotoBackdrop(photo) { backdropLoaded = it }
    Column(Modifier.fillMaxSize().safeDrawingPadding().nestedScroll(collapse.connection)) {
      if (compact || cramped) {
        TripCompactRow(
            trip = trip,
            landscape = landscape,
            onBack = onBack,
            onMembersClick = onMembersClick,
            onAddClick = onAddClick,
            onMoreClick = onMoreClick,
            // The options list the members too, so the name gets the room of their pictures first.
            showMembers = onMoreClick == null || textWidth >= NARROW_WIDTH_DP,
            onPauseSharing = pauseSharing,
            syncLine = syncLine.takeIf { syncInHeader },
        )
      } else {
        TripHeader(
            tripId = tripId,
            trip = trip,
            photo = photo,
            collapse = collapse,
            landscape = landscape,
            short = short,
            narrow = textWidth < NARROW_WIDTH_DP,
            onBack = onBack,
            onMembersClick = onMembersClick,
            onAddClick = onAddClick,
            // The share button only repeats Invite on Details, so the name gets its room first.
            onShareClick =
                onShareClick.takeIf {
                  landscape || (textHeight >= SHORT_HEIGHT_DP && textWidth >= NARROW_WIDTH_DP)
                },
            onMoreClick = onMoreClick,
            onPauseSharing = pauseSharing,
            syncLine = syncLine.takeIf { syncInHeader },
            overBackdrop = immersive,
            backdropLoaded = backdropLoaded,
            today = today,
        )
      }
      if (showEndedBanner) {
        EndedTripBanner(
            Modifier.padding(horizontal = Spacing.screenPadding, vertical = Spacing.small)
        )
      }
      if (onRetryStopSharing != null) {
        // Its error colour needs a plain background.
        Surface(color = MaterialTheme.colorScheme.background) {
          SharingStopError(onRetryStopSharing)
        }
      }
      if (!compact)
          TripTabRow(selectedTab, scrollable = cramped, onTabSelected, onPhoto = immersive)
      if (!syncInHeader) {
        syncLine(
            if (immersive) {
              Modifier.padding(horizontal = Spacing.screenPadding)
                  .padding(top = Spacing.small)
                  .background(MaterialTheme.colorScheme.background, CircleShape)
                  .padding(horizontal = Spacing.medium, vertical = Spacing.extraSmall)
            } else {
              Modifier.fillMaxWidth()
                  .padding(horizontal = Spacing.screenPadding)
                  .padding(top = Spacing.medium, bottom = Spacing.extraSmall)
            }
        )
      }
      Box(Modifier.weight(1f)) {
        CompositionLocalProvider(LocalTripOnPhoto provides immersive) { content() }
        SnackbarHost(
            snackbars,
            Modifier.align(Alignment.BottomCenter).testTag(C.Tag.trip_sync_confirmation),
        )
      }
      // Trips, Map and Friends leave the trip; Photos opens this trip's own. A trip belongs to the
      // Trips destination, so that one stays highlighted on its tabs.
      AppBottomBar(
          onTripsClick = onTripsClick,
          onMapClick = onMapClick,
          onFriendsClick = onFriendsClick,
          tripsSelected = selectedTab.isTab,
          mapSelected = selectedTab == TripSection.Map,
          onPhotosClick = onPhotosClick,
          photosSelected = selectedTab == TripSection.Photos,
      )
    }
  }
}

/**
 * The trip's name, dates and members with its actions over the photo of its destination, identical
 * on every tab. On a tall screen the name sits large under the actions and the header collapses to
 * them as the content scrolls; where height is scarce it is a single row.
 *
 * @param short whether height is scarce, so that the members go beside the name and the dates.
 * @param narrow whether width is scarce too, so that members beside the name leave it no room; they
 *   are then left to the trip's options.
 * @param onPauseSharing stops sharing the location; `null` when it is not shared.
 * @param syncLine shows the sync state beside the dates, where there is room for it.
 */
@Composable
private fun TripHeader(
    tripId: String?,
    trip: TripHeaderUiState?,
    photo: DestinationPhoto?,
    collapse: HeaderCollapse,
    landscape: Boolean,
    short: Boolean,
    narrow: Boolean,
    onBack: () -> Unit,
    onMembersClick: () -> Unit,
    onAddClick: (() -> Unit)?,
    onShareClick: (() -> Unit)?,
    onMoreClick: (() -> Unit)?,
    onPauseSharing: (() -> Unit)?,
    syncLine: (@Composable (Modifier) -> Unit)?,
    overBackdrop: Boolean,
    backdropLoaded: Boolean,
    today: LocalDate,
) {
  val membersBeside = landscape || short
  var photoLoaded by remember(photo?.imageUrl) { mutableStateOf(false) }
  var showCredits by remember(photo?.imageUrl) { mutableStateOf(false) }
  // The members and the sync state have their own colours, so they keep the screen's background.
  val pill = Modifier.background(MaterialTheme.colorScheme.background, CircleShape)
  val members: @Composable () -> Unit = {
    if (trip != null) {
      Surface(shape = CircleShape, color = MaterialTheme.colorScheme.background) {
        TripMemberAvatars(
            trip.members,
            trip.memberCount,
            onMembersClick,
            Modifier.padding(horizontal = if (membersBeside) 0.dp else Spacing.extraSmall),
        )
      }
    }
  }
  val credit: @Composable () -> Unit = {
    val shown = if (overBackdrop) backdropLoaded else photoLoaded
    if (photo != null && shown) PhotoCreditButton { showCredits = true }
  }
  val actions: @Composable RowScope.() -> Unit = {
    if (onShareClick != null) ShareButton(onShareClick)
    if (onAddClick != null) AddButton(onAddClick)
    if (onMoreClick != null) MoreButton(onMoreClick)
  }
  TripPhotoHeader(tripId, photo, { photoLoaded = it }, overBackdrop = overBackdrop) {
    // The end padding keeps the members visible when no button follows them.
    Column(Modifier.fillMaxWidth().padding(end = Spacing.small)) {
      if (membersBeside) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          BackButton(onBack)
          Column(Modifier.weight(1f)) {
            if (trip != null) {
              Text(
                  trip.name,
                  style = MaterialTheme.typography.headlineLarge,
                  maxLines = if (landscape) 1 else 2,
                  overflow = TextOverflow.Ellipsis,
              )
              FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                TripDates(trip, Modifier.align(Alignment.CenterVertically))
                syncLine?.invoke(
                    Modifier.align(Alignment.CenterVertically)
                        .then(pill)
                        .padding(horizontal = Spacing.small)
                )
                credit()
              }
            }
          }
          if (!(narrow && onMoreClick != null)) members()
          actions()
          if (landscape && onPauseSharing != null) PauseSharingButton(onPauseSharing)
        }
        if (!landscape && onPauseSharing != null) {
          PauseSharingButton(onPauseSharing, Modifier.align(Alignment.End))
        }
      } else {
        Column(
            collapse.modifier.heightIn(min = TallHeaderHeight),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
              Modifier.padding(vertical = Spacing.extraSmall),
              verticalAlignment = Alignment.CenterVertically,
          ) {
            BackButton(onBack)
            // The name moves up here once the large one is gone, which already names the screen.
            Text(
                trip?.name.orEmpty(),
                modifier =
                    Modifier.weight(1f)
                        .clearAndSetSemantics {}
                        .graphicsLayer { alpha = collapse.fraction },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            actions()
          }
          if (trip != null) {
            Column(
                Modifier.padding(start = Spacing.screenPadding, bottom = Spacing.medium)
                    .graphicsLayer { alpha = 1f - collapse.fraction }
            ) {
              if (overBackdrop && today >= trip.startDate && today <= trip.endDate) {
                Text(
                    stringResource(
                        Res.string.trip_day_of,
                        trip.startDate.daysUntil(today) + 1,
                        trip.startDate.daysUntil(trip.endDate) + 1,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
              }
              Text(
                  trip.name,
                  style =
                      if (overBackdrop) MaterialTheme.typography.displayLarge
                      else MaterialTheme.typography.displayMedium,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
              )
              FlowRow(
                  Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                TripDates(trip, Modifier.align(Alignment.CenterVertically))
                credit()
                members()
              }
            }
          }
        }
        // Outside what collapses, so that sharing can always be seen and paused.
        if (onPauseSharing != null) {
          PauseSharingButton(onPauseSharing, Modifier.align(Alignment.End))
        }
      }
    }
  }
  if (showCredits && photo != null) {
    PhotoCreditsDialog(
        title = photo.title,
        creator = photo.creator,
        credit = photo.credit,
        license = photo.license,
        sourceUrl = photo.sourceUrl,
        licenseUrl = photo.licenseUrl,
        onDismiss = { showCredits = false },
    )
  }
}

/** Opens who took the header's photo, as its licence requires. */
@Composable
private fun PhotoCreditButton(onClick: () -> Unit) {
  Text(
      stringResource(Res.string.trip_ready_photo_credit),
      modifier =
          Modifier.minimumInteractiveComponentSize()
              .clickable(role = Role.Button, onClick = onClick),
      style = MaterialTheme.typography.labelSmall,
      textDecoration = TextDecoration.Underline,
  )
}

/**
 * The way back, which trip this is and its members, for a section with a title of its own, or in
 * place of the header where that would leave no room. Sharing can still be paused from here.
 */
@Composable
private fun TripCompactRow(
    trip: TripHeaderUiState?,
    landscape: Boolean,
    onBack: () -> Unit,
    onMembersClick: () -> Unit,
    onAddClick: (() -> Unit)?,
    onMoreClick: (() -> Unit)?,
    showMembers: Boolean,
    onPauseSharing: (() -> Unit)?,
    syncLine: (@Composable (Modifier) -> Unit)?,
) {
  Column(Modifier.fillMaxWidth().padding(end = Spacing.small)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      BackButton(onBack)
      Column(Modifier.weight(1f)) {
        if (trip != null) {
          Text(
              trip.name,
              style = MaterialTheme.typography.titleSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
          )
        }
        syncLine?.invoke(Modifier)
      }
      if (trip != null && showMembers) {
        TripMemberAvatars(trip.members, trip.memberCount, onMembersClick)
      }
      if (onAddClick != null) AddButton(onAddClick)
      if (onMoreClick != null) MoreButton(onMoreClick)
      if (landscape && onPauseSharing != null) PauseSharingButton(onPauseSharing)
    }
    if (!landscape && onPauseSharing != null) {
      PauseSharingButton(onPauseSharing, Modifier.align(Alignment.End))
    }
  }
}

/** The height of the header on a tall screen, enough to show the photo behind the name. */
private val TallHeaderHeight = 164.dp

/** Below this screen height, divided by the font scale, the header is reduced to one row. */
private const val CRAMPED_HEIGHT_DP = 360

/**
 * Below this one, the header keeps its members beside the name instead of on a row of their own.
 */
private const val SHORT_HEIGHT_DP = 600

/**
 * Below this screen width, divided by the font scale, the header keeps only what is nowhere else.
 */
private const val NARROW_WIDTH_DP = 360

@Composable
private fun TripDates(trip: TripHeaderUiState, modifier: Modifier) {
  val locale = currentDateLocale()
  val formatter = DateFormatter.ofPattern("EEE d MMM", locale)
  Text(
      "${formatter.format(trip.startDate)} – ${formatter.format(trip.endDate)}",
      modifier = modifier,
      style = MaterialTheme.typography.bodyMedium,
  )
}

@Composable
private fun BackButton(onClick: () -> Unit) {
  IconButton(onClick = onClick) {
    Icon(
        TripIcons.AutoMirroredFilledArrowBack,
        contentDescription = stringResource(Res.string.trip_details_back),
    )
  }
}

@Composable
private fun AddButton(onClick: () -> Unit) {
  IconButton(onClick = onClick, modifier = Modifier.testTag(C.Tag.trip_add_button)) {
    Icon(TripIcons.FilledAdd, contentDescription = stringResource(Res.string.trip_add_menu))
  }
}

@Composable
private fun MoreButton(onClick: () -> Unit) {
  IconButton(onClick = onClick, modifier = Modifier.testTag(C.Tag.trip_more_button)) {
    Icon(TripIcons.FilledMoreVert, contentDescription = stringResource(Res.string.trip_options))
  }
}

@Composable
private fun ShareButton(onClick: () -> Unit) {
  FilledIconButton(
      onClick = onClick,
      modifier = Modifier.testTag(C.Tag.trip_share_button),
      colors =
          IconButtonDefaults.filledIconButtonColors(
              containerColor = PhotoTextColor.copy(alpha = 0.22f),
              contentColor = PhotoTextColor,
          ),
  ) {
    Icon(
        TripIcons.OutlinedShare,
        contentDescription = stringResource(Res.string.trip_share),
        modifier = Modifier.size(20.dp),
    )
  }
}

@Composable
private fun PauseSharingButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
  // The colour of what is around it: white over the header's photo, plain in the compact row.
  TextButton(
      onClick = onClick,
      modifier = modifier,
      colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current),
  ) {
    Text(stringResource(Res.string.trip_map_pause_sharing))
  }
}

/**
 * The tabs of the trip, on the same background as the header above it. When [scrollable], each tab
 * is as wide as its label, so that large text stays on one line.
 */
@Composable
private fun TripTabRow(
    selectedTab: TripSection,
    scrollable: Boolean,
    onTabSelected: (TripSection) -> Unit,
    onPhoto: Boolean,
) {
  val background = if (onPhoto) Color.Transparent else MaterialTheme.colorScheme.background
  val content = if (onPhoto) PhotoTextColor else MaterialTheme.colorScheme.onSurface
  val tabs: @Composable () -> Unit = {
    TripSection.entries
        .filter { it.isTab }
        .forEach { section ->
          Tab(
              selected = section == selectedTab,
              onClick = { onTabSelected(section) },
              text = { Text(stringResource(section.label)) },
          )
        }
  }
  if (scrollable) {
    SecondaryScrollableTabRow(
        selectedTabIndex = selectedTab.ordinal,
        containerColor = background,
        contentColor = content,
        indicator = { SelectedTabMark(selectedTab, content, onPhoto) },
        edgePadding = 0.dp,
        tabs = tabs,
    )
  } else {
    SecondaryTabRow(
        selectedTabIndex = selectedTab.ordinal,
        containerColor = background,
        contentColor = content,
        indicator = { SelectedTabMark(selectedTab, content, onPhoto) },
        tabs = tabs,
    )
  }
}

/** The line under the selected tab: white on the photo, where the brand colour would be lost. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TabIndicatorScope.SelectedTabMark(
    selectedTab: TripSection,
    content: Color,
    onPhoto: Boolean,
) {
  TabRowDefaults.SecondaryIndicator(
      Modifier.tabIndicatorOffset(selectedTab.ordinal, matchContentSize = false),
      color = if (onPhoto) content else MaterialTheme.colorScheme.primary,
  )
}

/** Says what a sync sent of the trip, for example "Sent 2 plan changes and 1 photo". */
@Composable
private fun sentWorkMessage(sent: TripSentWork): String? {
  val changes = sent.activityChanges
  val photos = sent.photos
  val changesText = pluralStringResource(Res.plurals.trip_sync_sent_changes, changes, changes)
  val photosText = pluralStringResource(Res.plurals.trip_sync_sent_photos, photos, photos)
  return when {
    changes > 0 && photos > 0 ->
        stringResource(Res.string.trip_sync_sent_both, changesText, photosText)
    changes > 0 -> stringResource(Res.string.trip_sync_sent, changesText)
    photos > 0 -> stringResource(Res.string.trip_sync_sent, photosText)
    else -> null
  }
}

/** Says that stopping the location sharing with the ended trip was not confirmed, with a retry. */
@Composable
private fun SharingStopError(onRetry: () -> Unit) {
  Row(
      Modifier.fillMaxWidth().padding(horizontal = Spacing.screenPadding),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
        stringResource(Res.string.trip_sharing_stop_failed),
        modifier = Modifier.weight(1f).testTag(C.Tag.trip_sharing_stop_error),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
    )
    TextButton(onClick = onRetry, modifier = Modifier.testTag(C.Tag.trip_sharing_stop_retry)) {
      Text(stringResource(Res.string.trip_sharing_stop_retry))
    }
  }
}
