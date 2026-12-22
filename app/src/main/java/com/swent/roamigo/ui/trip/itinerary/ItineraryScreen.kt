// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.itinerary

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.swent.roamigo.R
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.place.PlacePhoto
import com.swent.roamigo.model.place.PlacePhotoRepository
import com.swent.roamigo.model.trip.activity.ActivityRepository
import com.swent.roamigo.model.trip.activity.ActivitySyncFailure
import com.swent.roamigo.model.trip.voting.VoteRepository
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.components.TripActionButton
import com.swent.roamigo.ui.components.TripActionButtonPadding
import com.swent.roamigo.ui.components.rememberTimeFormatter
import com.swent.roamigo.ui.map.TripMemberProfiles
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.TripActivityObservation
import com.swent.roamigo.ui.trip.details.ForecastUiState
import com.swent.roamigo.ui.trip.details.TripForecastCard
import com.swent.roamigo.ui.trip.details.TripForecastUi
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.flow.flowOf

/**
 * Shows the live plan of [tripId].
 *
 * @param tripStartDate first day of the trip, or `null` while the trip is loading.
 * @param tripEndDate last day of the trip, or `null` while the trip is loading.
 * @param onAddActivity opens the activity form on the given day (the trip's first day when `null`),
 *   or is `null` when the trip is read-only.
 * @param onOpenVotes opens the trip's votes, where waiting suggestions are decided.
 * @param onOpenActivity opens the activity with the given ID to edit it, or is `null` when the plan
 *   cannot be changed.
 * @param activityRemovals the app's removals with Undo: the plan hides the activities they hold and
 *   offers to undo the latest one, or `null` when nothing can be removed.
 * @param tripError why the trip itself could not be loaded, or `null`; the plan then shows it.
 * @param onRetryTrip reloads the trip itself, whose dates and header failed to load too.
 * @param activityObservation the trip’s shared activity source.
 * @param forecast the weather of the trip's days, shown below the plan, or `null` when there is
 *   none to show.
 * @param isOffline whether the device is offline; the plan then says its edits are kept on the
 *   device.
 * @param activityRepository tells which changes saved offline the server refused, shown in the plan
 *   until dismissed, or `null` when the plan does not show them.
 * @param members the trip's member names, to say who added each activity, or `null` while unknown.
 * @param currentUserId the signed-in user, whose own activities say so, or `null` when unknown.
 * @param waitingActivityIds the activities with a change waiting to be sent, or `null` when only
 *   the number of waiting changes is known.
 * @param onSuggestPlace opens the suggestion form, or `null` when the user cannot suggest.
 * @param onOpenMap opens the trip's map, or `null` when there is none to open.
 */
@Composable
fun ItineraryRoute(
    tripId: String,
    activityObservation: TripActivityObservation,
    voteRepository: VoteRepository,
    tripStartDate: LocalDate?,
    tripEndDate: LocalDate?,
    onAddActivity: ((LocalDate?) -> Unit)?,
    onOpenVotes: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenActivity: ((String) -> Unit)? = null,
    activityRemovals: ActivityRemovalViewModel? = null,
    tripError: TripLoadError? = null,
    onRetryTrip: () -> Unit = {},
    forecast: TripForecastUi? = null,
    placePhotos: PlacePhotoRepository? = null,
    isOffline: Boolean = false,
    activityRepository: ActivityRepository? = null,
    onSelectedDayChange: (LocalDate?) -> Unit = {},
    members: TripMemberProfiles? = null,
    currentUserId: String? = null,
    waitingActivityIds: Set<String>? = null,
    onSuggestPlace: (() -> Unit)? = null,
    onOpenMap: (() -> Unit)? = null,
) {
  val model: ItineraryViewModel =
      viewModel(
          key = "itinerary_$tripId",
          // The ViewModel follows the removals itself, so a removal made from the edit form is
          // applied with the plan's state rather than by an effect after the first frame.
          factory =
              ItineraryViewModel.factory(
                  tripId,
                  activityObservation,
                  voteRepository,
                  activityRemovals?.hiddenActivityIds(tripId) ?: flowOf(emptySet()),
                  placePhotos,
                  activityRepository,
              ),
      )
  LaunchedEffect(model, tripStartDate, tripEndDate) {
    if (tripStartDate != null && tripEndDate != null) {
      model.setTripDates(tripStartDate, tripEndDate)
    }
  }
  LaunchedEffect(model, waitingActivityIds) { model.setWaitingActivities(waitingActivityIds) }
  val state by model.uiState.collectAsStateWithLifecycle()
  // The "+" menu is outside the plan and must open the form on the day shown here.
  val selectedDay = (state as? ItineraryUiState.Ready)?.selectedDay
  LaunchedEffect(selectedDay) { onSelectedDayChange(selectedDay) }
  val removals = activityRemovals?.uiState?.collectAsStateWithLifecycle()?.value
  val removalMessage = removals?.messageFor(tripId)
  ItineraryScreen(
      when (tripError) {
        TripLoadError.NOT_FOUND -> ItineraryUiState.TripNotFound
        TripLoadError.UNAVAILABLE_OFFLINE -> ItineraryUiState.TripUnavailableOffline
        TripLoadError.FAILED -> ItineraryUiState.Error
        null -> state
      },
      onSelectDay = model::selectDay,
      onRetry = {
        model.retry()
        // Reloading the trip also restarts the map's listeners, so only do it when the trip failed.
        if (tripError == TripLoadError.FAILED || tripError == TripLoadError.UNAVAILABLE_OFFLINE)
            onRetryTrip()
      },
      onAddActivity = onAddActivity,
      onOpenVotes = onOpenVotes,
      modifier = modifier,
      onOpenActivity = onOpenActivity,
      forecast = forecast,
      removalMessage = removalMessage,
      onUndoRemoval = activityRemovals?.let { it::undo } ?: {},
      onRemovalMessageShown = activityRemovals?.let { it::consumeFailure } ?: {},
      isOffline = isOffline,
      onDismissSyncFailure = model::dismissSyncFailure,
      onDismissUnplacedFailures = model::dismissUnplacedSyncFailures,
      onDismissFailureShown = model::onDismissFailureShown,
      members = members,
      currentUserId = currentUserId,
      onSuggestPlace = onSuggestPlace,
      onOpenMap = onOpenMap,
  )
}

/** Why the trip around the plan could not be loaded. */
enum class TripLoadError {
  /** The trip doesn't exist or isn't visible to the user, so retrying cannot help. */
  NOT_FOUND,

  /** Loading failed, for example while offline, so retrying can help. */
  FAILED,

  /** The trip has no locally available copy while offline. */
  UNAVAILABLE_OFFLINE,
}

/**
 * Renders the day chips and the selected day's activities, as in Figma 4, above the trip's
 * [forecast] when there is one, so the plan is what the user sees first.
 *
 * @param removalMessage what to tell about a removed activity, as a snackbar, or `null`.
 * @param onUndoRemoval restores the removal the user undid from the snackbar.
 * @param onRemovalMessageShown called with a failed removal once it was told, so it is not told
 *   again.
 * @param isOffline whether the device is offline, which the plan says in one banner.
 * @param onDismissSyncFailure forgets the refused change shown under the activity with this ID.
 * @param onDismissUnplacedFailures forgets the refused changes of activities not in the plan.
 * @param onDismissFailureShown called once the user was told that a dismissal failed, so it is not
 *   told again.
 * @param members the trip's member names; a name not resolved yet is not shown.
 * @param currentUserId the signed-in user, whose own activities say "you".
 * @param onSuggestPlace opens the suggestion form, or `null` to hide its button.
 * @param onOpenMap opens the trip's map, or `null` to hide its button.
 */
@Composable
fun ItineraryScreen(
    state: ItineraryUiState,
    onSelectDay: (LocalDate) -> Unit,
    onRetry: () -> Unit,
    onAddActivity: ((LocalDate?) -> Unit)?,
    onOpenVotes: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenActivity: ((String) -> Unit)? = null,
    forecast: TripForecastUi? = null,
    removalMessage: RemovalMessage? = null,
    onUndoRemoval: (PendingActivityRemoval) -> Unit = {},
    onRemovalMessageShown: (PendingActivityRemoval) -> Unit = {},
    isOffline: Boolean = false,
    onDismissSyncFailure: (String) -> Unit = {},
    onDismissUnplacedFailures: () -> Unit = {},
    onDismissFailureShown: () -> Unit = {},
    members: TripMemberProfiles? = null,
    currentUserId: String? = null,
    onSuggestPlace: (() -> Unit)? = null,
    onOpenMap: (() -> Unit)? = null,
) {
  val snackbars = remember { SnackbarHostState() }
  val removalText = removalMessage?.let { message ->
    val text =
        if (message is RemovalMessage.Undoable) R.string.itinerary_activity_removed
        else if ((message as RemovalMessage.Failed).undo) R.string.itinerary_undo_failed
        else R.string.itinerary_removal_failed
    stringResource(text, message.removal.name)
  }
  val undoLabel = stringResource(R.string.itinerary_undo)
  val currentOnUndo by rememberUpdatedState(onUndoRemoval)
  val currentOnShown by rememberUpdatedState(onRemovalMessageShown)
  // The Undo snackbar stays until the removal is stored or undone: the message then changes and
  // this effect is cancelled, which dismisses it.
  LaunchedEffect(removalMessage) {
    val text = removalText ?: return@LaunchedEffect
    if (removalMessage is RemovalMessage.Undoable) {
      val result =
          snackbars.showSnackbar(
              text,
              actionLabel = undoLabel,
              duration = SnackbarDuration.Indefinite,
          )
      if (result == SnackbarResult.ActionPerformed) currentOnUndo(removalMessage.removal)
    } else {
      snackbars.showSnackbar(text, withDismissAction = true)
      currentOnShown(removalMessage.removal)
    }
  }
  // Undo only lasts a few seconds, so a removal message replaces this one instead of queueing
  // behind it. An interrupted message is not consumed: it is shown again afterwards.
  val tellDismissFailed =
      state is ItineraryUiState.Ready && state.dismissFailed && removalMessage == null
  val dismissFailedText = stringResource(R.string.itinerary_sync_failure_dismiss_failed)
  val currentOnDismissFailureShown by rememberUpdatedState(onDismissFailureShown)
  LaunchedEffect(tellDismissFailed) {
    if (!tellDismissFailed) return@LaunchedEffect
    snackbars.showSnackbar(dismissFailedText, withDismissAction = true)
    currentOnDismissFailureShown()
  }
  BoxWithConstraints(modifier.fillMaxSize().testTag(C.Tag.itinerary_screen)) {
    // On a short screen or with large text, fixed buttons would leave no room for the plan, so they
    // scroll with it instead.
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val actionsFixed = state is ItineraryUiState.Ready && maxHeight >= MIN_FIXED_HEIGHT * fontScale
    val density = LocalDensity.current
    var overlayHeight by remember { mutableStateOf(0.dp) }
    Column(Modifier.fillMaxSize()) {
      Box(Modifier.weight(1f).fillMaxWidth()) {
        when (state) {
          ItineraryUiState.Loading ->
              Column(
                  Modifier.align(Alignment.Center),
                  horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                CircularProgressIndicator()
                Text(stringResource(R.string.itinerary_loading))
              }
          ItineraryUiState.Unavailable ->
              PlanUnavailable(
                  stringResource(R.string.itinerary_unavailable_offline),
                  onRetry,
                  Modifier.align(Alignment.Center),
              )
          ItineraryUiState.Error ->
              PlanUnavailable(
                  stringResource(R.string.itinerary_load_failed),
                  onRetry,
                  Modifier.align(Alignment.Center),
              )
          ItineraryUiState.TripNotFound ->
              PlanUnavailable(
                  stringResource(R.string.itinerary_trip_not_found),
                  onRetry = null,
                  Modifier.align(Alignment.Center),
              )
          ItineraryUiState.TripUnavailableOffline ->
              PlanUnavailable(
                  stringResource(R.string.trip_unavailable_offline),
                  onRetry,
                  Modifier.align(Alignment.Center),
              )
          is ItineraryUiState.Ready ->
              ItineraryContent(
                  state,
                  onSelectDay,
                  onRetry,
                  onAddActivity,
                  onOpenVotes,
                  onOpenActivity,
                  forecast,
                  isOffline,
                  onDismissSyncFailure,
                  onDismissUnplacedFailures,
                  authorNames = members?.resolved.orEmpty().mapValues { it.value.displayName },
                  currentUserId = currentUserId,
                  onSuggestPlace = onSuggestPlace.takeUnless { actionsFixed },
                  onOpenMap = onOpenMap.takeUnless { actionsFixed },
                  bottomInset = overlayHeight,
              )
        }
        // Stacked, so a message lifts the Map button instead of covering it. The list ends above
        // both.
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().onSizeChanged {
              overlayHeight = with(density) { it.height.toDp() }
            }
        ) {
          if (actionsFixed && onOpenMap != null) {
            MapButton(
                onOpenMap,
                Modifier.align(Alignment.End)
                    .padding(end = Spacing.screenPadding, bottom = Spacing.medium),
            )
          }
          SnackbarHost(
              snackbars,
              Modifier.align(Alignment.CenterHorizontally)
                  .testTag(C.Tag.itinerary_removal_snackbar),
          )
        }
      }
      if (actionsFixed && onSuggestPlace != null) {
        SuggestPlaceButton(onSuggestPlace, Modifier.padding(TripActionButtonPadding))
      }
    }
  }
}

@Composable
private fun SuggestPlaceButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
  TripActionButton(onClick, modifier.testTag(C.Tag.itinerary_suggest_place), outlined = true) {
    Icon(Icons.Filled.Add, contentDescription = null, Modifier.size(20.dp))
    Spacer(Modifier.width(Spacing.small))
    Text(
        stringResource(R.string.trip_add_suggestion),
        style = MaterialTheme.typography.labelLarge,
    )
  }
}

@Composable
private fun MapButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
  Button(
      onClick = onClick,
      modifier = modifier.heightIn(min = 48.dp).testTag(C.Tag.itinerary_open_map),
      shape = CircleShape,
      elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
  ) {
    Icon(Icons.Outlined.Map, contentDescription = null, Modifier.size(18.dp))
    Spacer(Modifier.width(Spacing.small))
    Text(stringResource(R.string.itinerary_open_map), style = MaterialTheme.typography.labelLarge)
  }
}

@Composable
private fun ItineraryContent(
    state: ItineraryUiState.Ready,
    onSelectDay: (LocalDate) -> Unit,
    onRetry: () -> Unit,
    onAddActivity: ((LocalDate?) -> Unit)?,
    onOpenVotes: () -> Unit,
    onOpenActivity: ((String) -> Unit)?,
    forecast: TripForecastUi?,
    isOffline: Boolean,
    onDismissSyncFailure: (String) -> Unit,
    onDismissUnplacedFailures: () -> Unit,
    authorNames: Map<String, String>,
    currentUserId: String?,
    onSuggestPlace: (() -> Unit)?,
    onOpenMap: (() -> Unit)?,
    bottomInset: Dp,
) {
  val timeFormatter = rememberTimeFormatter()
  val startTimes =
      remember(state.activities, timeFormatter) {
        state.activities.map { timeFormatter.format(it.startTime) }
      }
  val timeColumnWidth = widestTextWidth(startTimes, MaterialTheme.typography.labelLarge)
  // Beside the card there is no room left for the text on a narrow screen or with large text, so
  // the time goes above the card and the status under the name.
  val stacked =
      LocalWindowInfo.current.containerDpSize.width / LocalDensity.current.fontScale <
          MIN_WIDTH_SIDE_BY_SIDE
  // Chips and rows share one scrolling list so rows stay reachable in landscape.
  LazyColumn(
      Modifier.fillMaxSize().testTag(C.Tag.itinerary_list),
      contentPadding = PaddingValues(top = Spacing.medium, bottom = Spacing.medium + bottomInset),
      verticalArrangement = Arrangement.spacedBy(Spacing.medium),
  ) {
    // Offline, the plan cannot refresh anyway, so one banner says why and that edits are kept.
    if (isOffline) {
      item { OfflinePlanBanner() }
    } else if (state.refreshFailed) {
      item { RefreshFailedBanner(onRetry) }
    }
    if (state.unplacedFailures.isNotEmpty()) {
      item {
        val count = state.unplacedFailures.size
        SyncFailureNotice(
            pluralStringResource(R.plurals.itinerary_sync_failures_unplaced, count, count),
            stringResource(R.string.itinerary_sync_failure_dismiss_unplaced),
            onDismissUnplacedFailures,
            Modifier.testTag(C.Tag.itinerary_unplaced_failures),
        )
      }
    }
    if (state.days.isNotEmpty()) {
      item { DayChips(state.days, state.selectedDay, onSelectDay) }
    }
    // Adding from an empty day starts on the day the user is looking at.
    val addOnSelectedDay = onAddActivity?.let { add -> { add(state.selectedDay) } }
    when {
      !state.hasActivities ->
          item { EmptyPlan(stringResource(R.string.itinerary_empty_trip), addOnSelectedDay) }
      state.activities.isEmpty() ->
          item { EmptyPlan(stringResource(R.string.itinerary_empty_day), addOnSelectedDay) }
      else ->
          itemsIndexed(state.activities, key = { _, activity -> activity.id }) { index, activity ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
              state.activities.getOrNull(index - 1)?.let { previous ->
                DistanceRow(
                    previous.location,
                    activity,
                    if (stacked) 0.dp else timeColumnWidth + Spacing.medium,
                )
              }
              ActivityRow(
                  activity,
                  startTimes[index],
                  timeColumnWidth,
                  stacked,
                  subtitle = activity.subtitle(authorNames, currentUserId),
                  onClick = onOpenActivity?.let { open -> { open(activity.id) } },
              )
              activity.syncFailure?.let { failure ->
                SyncFailureNotice(
                    stringResource(failure.message()),
                    stringResource(R.string.itinerary_sync_failure_dismiss, activity.name),
                    { onDismissSyncFailure(activity.id) },
                    Modifier.testTag(C.Tag.itinerarySyncFailure(activity.id)),
                )
              }
            }
          }
    }
    if (state.waitingSuggestions > 0) {
      item { WaitingSuggestionsRow(state.waitingSuggestions, onOpenVotes) }
    }
    if (onSuggestPlace != null) {
      item {
        SuggestPlaceButton(onSuggestPlace, Modifier.padding(horizontal = Spacing.screenPadding))
      }
    }
    if (onOpenMap != null) {
      item { MapButton(onOpenMap, Modifier.padding(horizontal = Spacing.screenPadding)) }
    }
    // Last, so the plan is visible first. A hidden card draws nothing, but an empty item would
    // still add a gap.
    if (forecast != null && forecast.state != ForecastUiState.Hidden) {
      item {
        TripForecastCard(
            forecast.state,
            forecast.city,
            forecast.onRetry,
            Modifier.padding(horizontal = Spacing.screenPadding),
        )
      }
    }
  }
}

/** Explains why the plan can't be shown, with Retry when [onRetry] can help. */
@Composable
private fun PlanUnavailable(
    message: String,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
  Column(
      modifier.padding(Spacing.screenPadding),
      horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(message, textAlign = TextAlign.Center)
    if (onRetry != null) {
      Button(onClick = onRetry, modifier = Modifier.testTag(C.Tag.itinerary_retry)) {
        Text(stringResource(R.string.itinerary_retry))
      }
    }
  }
}

@Composable
private fun WaitingSuggestionsRow(count: Int, onOpenVotes: () -> Unit) {
  Surface(
      modifier =
          Modifier.fillMaxWidth()
              .padding(horizontal = Spacing.screenPadding)
              .testTag(C.Tag.itinerary_waiting_suggestions),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Row(
        Modifier.clickable(role = Role.Button, onClick = onOpenVotes).padding(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
          pluralStringResource(R.plurals.itinerary_waiting_suggestions, count, count),
          Modifier.weight(1f),
          style = MaterialTheme.typography.bodyMedium,
      )
      Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
  }
}

@Composable
private fun OfflinePlanBanner() {
  val color = MaterialTheme.colorScheme.onSecondaryContainer
  // Figma S17: a status line with a dot, in the warning colour, instead of a filled card.
  Row(
      Modifier.fillMaxWidth()
          .padding(horizontal = Spacing.screenPadding)
          .testTag(C.Tag.itinerary_offline_banner),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(Modifier.padding(top = 5.dp).size(8.dp).clip(CircleShape).background(color))
    Text(
        stringResource(R.string.itinerary_offline_banner),
        style = MaterialTheme.typography.labelMedium,
        color = color,
    )
  }
}

/** Tells that the server refused a change saved offline, until the user dismisses it. */
@Composable
private fun SyncFailureNotice(
    message: String,
    dismissDescription: String,
    onDismiss: () -> Unit,
    modifier: Modifier,
) {
  Row(
      modifier.fillMaxWidth().padding(horizontal = Spacing.screenPadding),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
        message,
        Modifier.weight(1f),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
    TextButton(
        onClick = onDismiss,
        Modifier.semantics { contentDescription = dismissDescription },
    ) {
      Text(stringResource(R.string.itinerary_sync_failure_dismiss_label))
    }
  }
}

private fun ActivitySyncFailure.message(): Int =
    when (this) {
      ActivitySyncFailure.PermissionDenied -> R.string.itinerary_sync_failure_permission
      ActivitySyncFailure.InvalidDetails -> R.string.itinerary_sync_failure_invalid
      ActivitySyncFailure.NotFound -> R.string.itinerary_sync_failure_not_found
      ActivitySyncFailure.Conflict -> R.string.itinerary_sync_failure_conflict
      ActivitySyncFailure.Unknown -> R.string.itinerary_sync_failure_unknown
    }

@Composable
private fun RefreshFailedBanner(onRetry: () -> Unit) {
  Row(
      Modifier.fillMaxWidth().padding(horizontal = Spacing.screenPadding),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
        stringResource(R.string.itinerary_refresh_failed),
        Modifier.weight(1f),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
    TextButton(onClick = onRetry, modifier = Modifier.testTag(C.Tag.itinerary_retry)) {
      Text(stringResource(R.string.itinerary_retry))
    }
  }
}

@Composable
private fun DayChips(
    days: List<LocalDate>,
    selected: LocalDate?,
    onSelectDay: (LocalDate) -> Unit,
) {
  val locale = LocalConfiguration.current.locales[0]
  val shortFormatter = remember(locale) { DateTimeFormatter.ofPattern("EEE d", locale) }
  val fullFormatter =
      remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale) }
  val listState = rememberLazyListState()
  val selectedIndex = days.indexOf(selected)
  LaunchedEffect(selectedIndex) {
    // Keep the previous day in view so the row shows where the selection sits in the trip.
    if (selectedIndex >= 0) listState.animateScrollToItem((selectedIndex - 1).coerceAtLeast(0))
  }
  LazyRow(
      state = listState,
      contentPadding = PaddingValues(horizontal = Spacing.screenPadding),
      horizontalArrangement = Arrangement.spacedBy(Spacing.small),
  ) {
    items(days, key = { it.toEpochDay() }) { day ->
      val fullDate = fullFormatter.format(day)
      FilterChip(
          selected = day == selected,
          onClick = { onSelectDay(day) },
          label = {
            Text(shortFormatter.format(day), style = MaterialTheme.typography.labelMedium)
          },
          shape = RoundedCornerShape(100.dp),
          border = null,
          colors =
              FilterChipDefaults.filterChipColors(
                  containerColor = MaterialTheme.colorScheme.surfaceVariant,
                  labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  selectedContainerColor = MaterialTheme.colorScheme.primary,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
              ),
          modifier =
              Modifier.testTag(C.Tag.itineraryDay(day)).semantics { contentDescription = fullDate },
      )
    }
  }
}

/** Who added the activity, or its place while the member's name is unknown. */
@Composable
private fun ItineraryActivity.subtitle(
    authorNames: Map<String, String>,
    currentUserId: String?,
): String {
  val author = createdByUserId ?: return locationName
  if (author == currentUserId) return stringResource(R.string.itinerary_added_by_you)
  val name = authorNames[author] ?: return locationName
  return stringResource(R.string.itinerary_added_by, name)
}

/**
 * How far [activity] is from [previous] in a straight line, level with the cards. The app has no
 * routes, so no travel time is given; nothing is shown when the distance is unknown or zero.
 */
@Composable
private fun DistanceRow(previous: TripLocation, activity: ItineraryActivity, indent: Dp) {
  val locale = LocalConfiguration.current.locales[0]
  val distance =
      remember(previous, activity.location, locale) {
        approximateDistance(previous, activity.location, locale)
      } ?: return
  val text =
      when (distance) {
        is ApproximateDistance.Meters ->
            stringResource(R.string.itinerary_distance_m, distance.value)
        is ApproximateDistance.Kilometers ->
            stringResource(R.string.itinerary_distance_km, distance.value)
      }
  Row(
      Modifier.fillMaxWidth()
          .padding(horizontal = Spacing.screenPadding)
          .padding(start = indent, bottom = Spacing.medium)
          .testTag(C.Tag.itineraryDistance(activity.id)),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Box(Modifier.size(4.dp).clip(CircleShape).background(color))
    Text(text, style = MaterialTheme.typography.labelMedium, color = color)
  }
}

@Composable
private fun StatusTag(status: ItineraryActivityStatus) {
  val scheme = MaterialTheme.colorScheme
  val (label, container, content) =
      when (status) {
        ItineraryActivityStatus.CONFIRMED ->
            Triple(
                R.string.itinerary_status_confirmed,
                scheme.primaryContainer,
                scheme.onPrimaryContainer,
            )
        ItineraryActivityStatus.WAITING ->
            Triple(
                R.string.itinerary_status_waiting,
                scheme.secondaryContainer,
                scheme.onSecondaryContainer,
            )
        ItineraryActivityStatus.REFUSED ->
            Triple(
                R.string.itinerary_status_refused,
                scheme.errorContainer,
                scheme.onErrorContainer,
            )
      }
  Surface(shape = RoundedCornerShape(6.dp), color = container, contentColor = content) {
    Text(
        stringResource(label),
        Modifier.padding(horizontal = Spacing.small, vertical = 3.dp),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
private fun ActivityRow(
    activity: ItineraryActivity,
    startTime: String,
    timeWidth: Dp,
    stacked: Boolean,
    subtitle: String,
    onClick: (() -> Unit)?,
) {
  val editLabel = stringResource(R.string.activity_edit)
  val rowModifier =
      Modifier.fillMaxWidth()
          .padding(horizontal = Spacing.screenPadding)
          .testTag(C.Tag.itineraryActivity(activity.id))
          .semantics(mergeDescendants = true) {}
  val time: @Composable (Modifier) -> Unit = { modifier ->
    Text(
        startTime,
        modifier,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
  val card: @Composable (Modifier) -> Unit = { modifier ->
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(Spacing.cardPadding),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
      Row(
          Modifier.fillMaxWidth()
              .then(
                  if (onClick == null) Modifier
                  else
                      Modifier.clickable(
                          onClickLabel = editLabel,
                          role = Role.Button,
                          onClick = onClick,
                      )
              )
              .padding(horizontal = Spacing.cardPadding, vertical = Spacing.medium),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
      ) {
        PlaceThumbnail(activity.photo, activity.locationName)
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Text(
              activity.name,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
              subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (stacked) activity.status?.let { StatusTag(it) }
        }
        if (!stacked) activity.status?.let { StatusTag(it) }
      }
    }
  }
  if (stacked) {
    Column(rowModifier, verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
      time(Modifier)
      card(Modifier)
    }
  } else {
    // Figma 4: the time sits to the left of the card, level with the card's first line.
    Row(rowModifier, horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
      time(Modifier.width(timeWidth).padding(top = Spacing.cardPadding))
      card(Modifier.weight(1f))
    }
  }
}

/**
 * The photo of the activity's place, which opens the page with its author and license, or a place
 * icon while it loads and when there is none.
 */
@Composable
private fun PlaceThumbnail(photo: PlacePhoto?, placeName: String) {
  val uriHandler = LocalUriHandler.current
  Box(
      Modifier.size(PLACE_THUMBNAIL_SIZE)
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.surfaceContainerHigh),
      contentAlignment = Alignment.Center,
  ) {
    // Always drawn: the photo covers it once loaded, and it stays when the photo is still loading
    // or cannot be loaded, so the box is never blank.
    Icon(
        Icons.Filled.Place,
        contentDescription = null,
        modifier = Modifier.testTag(C.Tag.itinerary_place_icon),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    photo?.let { found ->
      AsyncImage(
          model = found.imageUrl,
          contentDescription = stringResource(R.string.itinerary_photo_credit, placeName),
          contentScale = ContentScale.Crop,
          modifier =
              Modifier.fillMaxSize().clickable(role = Role.Button) {
                uriHandler.openUri(found.sourceUrl)
              },
      )
    }
  }
}

/** Width of the widest of [texts] in [style], so a column of them lines up what follows. */
@Composable
private fun widestTextWidth(texts: List<String>, style: TextStyle): Dp {
  val measurer = rememberTextMeasurer()
  val density = LocalDensity.current
  return remember(texts, style, density) {
    with(density) { (texts.maxOfOrNull { measurer.measure(it, style).size.width } ?: 0).toDp() }
  }
}

@Composable
private fun EmptyPlan(message: String, onAddActivity: (() -> Unit)?) {
  Column(
      Modifier.fillMaxWidth().padding(Spacing.screenPadding),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(Spacing.medium),
  ) {
    Text(message, textAlign = TextAlign.Center)
    if (onAddActivity != null) {
      Button(onClick = onAddActivity, modifier = Modifier.testTag(C.Tag.itinerary_add_activity)) {
        Text(stringResource(R.string.trip_add_activity))
      }
    }
  }
}

private val PLACE_THUMBNAIL_SIZE = 56.dp

/** The least height, at the default text size, that fits fixed buttons and two activities. */
private val MIN_FIXED_HEIGHT = 360.dp
private val MIN_WIDTH_SIDE_BY_SIDE = 360.dp
