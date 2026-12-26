// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.itinerary

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.place.PlacePhotoRepository
import com.swent.roamigo.model.time.DateFormatter
import com.swent.roamigo.model.time.DateStyle
import com.swent.roamigo.model.trip.activity.ActivityRepository
import com.swent.roamigo.model.trip.activity.ActivitySyncFailure
import com.swent.roamigo.model.trip.voting.VoteRepository
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.activity_edit
import com.swent.roamigo.shared.resources.close
import com.swent.roamigo.shared.resources.destination_photo_credits_title
import com.swent.roamigo.shared.resources.itinerary_activity_removed
import com.swent.roamigo.shared.resources.itinerary_add_square
import com.swent.roamigo.shared.resources.itinerary_add_to_day
import com.swent.roamigo.shared.resources.itinerary_empty_day
import com.swent.roamigo.shared.resources.itinerary_empty_read_only
import com.swent.roamigo.shared.resources.itinerary_empty_trip
import com.swent.roamigo.shared.resources.itinerary_load_failed
import com.swent.roamigo.shared.resources.itinerary_loading
import com.swent.roamigo.shared.resources.itinerary_offline_banner
import com.swent.roamigo.shared.resources.itinerary_open_map
import com.swent.roamigo.shared.resources.itinerary_photo_credit
import com.swent.roamigo.shared.resources.itinerary_photo_credits
import com.swent.roamigo.shared.resources.itinerary_refresh_failed
import com.swent.roamigo.shared.resources.itinerary_removal_failed
import com.swent.roamigo.shared.resources.itinerary_retry
import com.swent.roamigo.shared.resources.itinerary_status_refused
import com.swent.roamigo.shared.resources.itinerary_status_waiting
import com.swent.roamigo.shared.resources.itinerary_sync_failure_conflict
import com.swent.roamigo.shared.resources.itinerary_sync_failure_dismiss
import com.swent.roamigo.shared.resources.itinerary_sync_failure_dismiss_failed
import com.swent.roamigo.shared.resources.itinerary_sync_failure_dismiss_label
import com.swent.roamigo.shared.resources.itinerary_sync_failure_dismiss_unplaced
import com.swent.roamigo.shared.resources.itinerary_sync_failure_invalid
import com.swent.roamigo.shared.resources.itinerary_sync_failure_named
import com.swent.roamigo.shared.resources.itinerary_sync_failure_not_found
import com.swent.roamigo.shared.resources.itinerary_sync_failure_permission
import com.swent.roamigo.shared.resources.itinerary_sync_failure_unknown
import com.swent.roamigo.shared.resources.itinerary_sync_failures_unplaced
import com.swent.roamigo.shared.resources.itinerary_trip_not_found
import com.swent.roamigo.shared.resources.itinerary_unavailable_offline
import com.swent.roamigo.shared.resources.itinerary_undo
import com.swent.roamigo.shared.resources.itinerary_undo_failed
import com.swent.roamigo.shared.resources.itinerary_waiting_suggestions
import com.swent.roamigo.shared.resources.sort_day_button
import com.swent.roamigo.shared.resources.trip_add_suggestion
import com.swent.roamigo.shared.resources.trip_unavailable_offline
import com.swent.roamigo.ui.components.TripActionButton
import com.swent.roamigo.ui.components.TripActionButtonPadding
import com.swent.roamigo.ui.components.entrance
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.TripActivityObservation
import com.swent.roamigo.ui.trip.TripIcons
import com.swent.roamigo.ui.trip.TripPlaceSquare
import com.swent.roamigo.ui.trip.currentDateLocale
import com.swent.roamigo.ui.trip.details.ForecastUiState
import com.swent.roamigo.ui.trip.details.TripForecastCard
import com.swent.roamigo.ui.trip.details.TripForecastUi
import com.swent.roamigo.ui.trip.rememberTripTimeFormatter
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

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
    onSuggestPlace: (() -> Unit)? = null,
    onOpenMap: (() -> Unit)? = null,
    onSortDay: ((LocalDate) -> Unit)? = null,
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
  val state by model.uiState.collectAsStateWithLifecycle()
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
      onSuggestPlace = onSuggestPlace,
      onOpenMap = onOpenMap,
      onSortDay = onSortDay,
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
 * Renders every day of the trip with its activities as photo squares and a square that adds to it,
 * above the trip's [forecast] when there is one, so the plan is what the user sees first.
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
 * @param onSuggestPlace opens the suggestion form, or `null` to hide its button.
 * @param onOpenMap opens the trip's map, or `null` to hide its button.
 * @param onSortDay proposes a new order for a day with enough activities, or `null` to offer none.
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
    onSuggestPlace: (() -> Unit)? = null,
    onOpenMap: (() -> Unit)? = null,
    onSortDay: ((LocalDate) -> Unit)? = null,
) {
  val snackbars = remember { SnackbarHostState() }
  val removalText = removalMessage?.let { message ->
    val text =
        if (message is RemovalMessage.Undoable) Res.string.itinerary_activity_removed
        else if ((message as RemovalMessage.Failed).undo) Res.string.itinerary_undo_failed
        else Res.string.itinerary_removal_failed
    stringResource(text, message.removal.name)
  }
  val undoLabel = stringResource(Res.string.itinerary_undo)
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
  val dismissFailedText = stringResource(Res.string.itinerary_sync_failure_dismiss_failed)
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
                Text(stringResource(Res.string.itinerary_loading))
              }
          ItineraryUiState.Unavailable ->
              PlanUnavailable(
                  stringResource(Res.string.itinerary_unavailable_offline),
                  onRetry,
                  Modifier.align(Alignment.Center),
              )
          ItineraryUiState.Error ->
              PlanUnavailable(
                  stringResource(Res.string.itinerary_load_failed),
                  onRetry,
                  Modifier.align(Alignment.Center),
              )
          ItineraryUiState.TripNotFound ->
              PlanUnavailable(
                  stringResource(Res.string.itinerary_trip_not_found),
                  onRetry = null,
                  Modifier.align(Alignment.Center),
              )
          ItineraryUiState.TripUnavailableOffline ->
              PlanUnavailable(
                  stringResource(Res.string.trip_unavailable_offline),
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
                  onSuggestPlace = onSuggestPlace.takeUnless { actionsFixed },
                  onOpenMap = onOpenMap.takeUnless { actionsFixed },
                  bottomInset = overlayHeight,
                  onSortDay = onSortDay,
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
    Icon(TripIcons.FilledAdd, contentDescription = null, Modifier.size(20.dp))
    Spacer(Modifier.width(Spacing.small))
    Text(
        stringResource(Res.string.trip_add_suggestion),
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
    Icon(TripIcons.OutlinedMap, contentDescription = null, Modifier.size(18.dp))
    Spacer(Modifier.width(Spacing.small))
    Text(stringResource(Res.string.itinerary_open_map), style = MaterialTheme.typography.labelLarge)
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
    onSuggestPlace: (() -> Unit)?,
    onOpenMap: (() -> Unit)?,
    bottomInset: Dp,
    onSortDay: ((LocalDate) -> Unit)?,
) {
  val listState = rememberLazyListState()
  // The plan opens on its day once; afterwards the list stays where the user left it. Anything said
  // above the days keeps it at the top instead.
  var opened by rememberSaveable { mutableStateOf(false) }
  val notice =
      isOffline ||
          state.refreshFailed ||
          state.unplacedFailures.isNotEmpty() ||
          state.waitingSuggestions > 0
  val preamble = if (state.hasActivities) 0 else 1
  LaunchedEffect(notice) { if (notice) listState.scrollToItem(0) }
  LaunchedEffect(state.selectedDay) {
    val index = state.days.indexOf(state.selectedDay)
    if (!opened && index >= 0) {
      opened = true
      if (index > 0 && !notice) {
        listState.scrollToItem(preamble + index)
      }
    }
  }
  val photos =
      state.activitiesByDay.values.flatten().filter { it.photo != null }.distinctBy { it.photo }
  var showingCredits by rememberSaveable { mutableStateOf(false) }
  if (showingCredits) PlanPhotoCredits(photos) { showingCredits = false }
  BoxWithConstraints(Modifier.fillMaxSize()) {
    // Three squares a row as designed; two where their text would not fit.
    val available = maxWidth - Spacing.screenPadding * 2
    val columns = if (available / LocalDensity.current.fontScale < MIN_WIDTH_THREE_SQUARES) 2 else 3
    val square = (available - SQUARE_GAP * (columns - 1)) / columns
    // Days share one scrolling list so they stay reachable in landscape.
    LazyColumn(
        Modifier.fillMaxSize().testTag(C.Tag.itinerary_list),
        state = listState,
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
              pluralStringResource(Res.plurals.itinerary_sync_failures_unplaced, count, count),
              stringResource(Res.string.itinerary_sync_failure_dismiss_unplaced),
              onDismissUnplacedFailures,
              Modifier.testTag(C.Tag.itinerary_unplaced_failures),
          )
        }
      }
      if (state.waitingSuggestions > 0) {
        item { WaitingSuggestionsRow(state.waitingSuggestions, onOpenVotes) }
      }
      if (!state.hasActivities) {
        item {
          Text(
              stringResource(
                  if (onAddActivity == null) Res.string.itinerary_empty_read_only
                  else Res.string.itinerary_empty_trip
              ),
              Modifier.fillMaxWidth().padding(horizontal = Spacing.screenPadding),
          )
        }
      }
      itemsIndexed(state.days, key = { _, day -> day.toEpochDays() }) { index, day ->
        DaySection(
            day = day,
            activities = state.activitiesByDay[day].orEmpty(),
            columns = columns,
            square = square,
            onAdd =
                onAddActivity?.let { add ->
                  {
                    onSelectDay(day)
                    add(day)
                  }
                },
            onOpenActivity = onOpenActivity,
            onDismissSyncFailure = onDismissSyncFailure,
            onSort = onSortDay?.let { sort -> { sort(day) } },
            modifier = Modifier.entrance(index),
        )
      }
      if (photos.isNotEmpty()) {
        item {
          TextButton(
              onClick = { showingCredits = true },
              modifier =
                  Modifier.padding(horizontal = Spacing.small)
                      .testTag(C.Tag.itinerary_photo_credits),
          ) {
            Text(stringResource(Res.string.itinerary_photo_credits))
          }
        }
      }
      if (onSuggestPlace != null) {
        item {
          SuggestPlaceButton(
              onSuggestPlace,
              Modifier.padding(horizontal = Spacing.screenPadding),
          )
        }
      }
      if (onOpenMap != null) {
        item {
          Box(Modifier.fillMaxWidth().padding(horizontal = Spacing.screenPadding)) {
            MapButton(onOpenMap, Modifier.align(Alignment.CenterEnd))
          }
        }
      }
      // The list already spaces items by Spacing.medium, so the card needs no top padding here. A
      // hidden forecast has no card to show, so it takes no item either, which would still add a
      // gap.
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
}

/** A day: its name, its activities as squares, then a square that adds to it. */
@Composable
private fun DaySection(
    day: LocalDate,
    activities: List<ItineraryActivity>,
    columns: Int,
    square: Dp,
    onAdd: (() -> Unit)?,
    onOpenActivity: ((String) -> Unit)?,
    onDismissSyncFailure: (String) -> Unit,
    onSort: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
  val locale = currentDateLocale()
  val shortDay = remember(locale) { DateFormatter.ofPattern("EEE d", locale) }.format(day)
  val fullDay =
      remember(locale) { DateFormatter.ofLocalizedDate(DateStyle.FULL, locale) }.format(day)
  val timeFormatter = rememberTripTimeFormatter()
  Column(
      modifier.fillMaxWidth().padding(horizontal = Spacing.screenPadding),
      verticalArrangement = Arrangement.spacedBy(Spacing.small),
  ) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
          shortDay,
          Modifier.weight(1f).testTag(C.Tag.itineraryDay(day)).semantics {
            heading()
            contentDescription = fullDay
          },
          style = MaterialTheme.typography.titleMedium,
      )
      // The first stays first, so fewer activities leave nothing to reorder.
      if (onSort != null && activities.size >= MIN_SORTABLE) {
        val description = stringResource(Res.string.sort_day_button) + ", " + fullDay
        FilledTonalButton(
            onClick = onSort,
            modifier =
                Modifier.testTag(C.Tag.itinerarySort(day)).semantics {
                  contentDescription = description
                },
        ) {
          Text(stringResource(Res.string.sort_day_button))
        }
      }
    }
    if (activities.isEmpty()) {
      Text(
          stringResource(Res.string.itinerary_empty_day),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    // `null` stands for the add square, which follows the last activity.
    val cells: List<ItineraryActivity?> = activities + listOfNotNull(onAdd).map { null }
    cells.chunked(columns).forEach { row ->
      Row(horizontalArrangement = Arrangement.spacedBy(SQUARE_GAP)) {
        row.forEach { activity ->
          if (activity == null) {
            AddSquare(square, day, fullDay, requireNotNull(onAdd))
          } else {
            ActivitySquare(
                activity,
                timeFormatter(activity.startTime),
                square,
                onOpenActivity?.let { open -> { open(activity.id) } },
            )
          }
        }
      }
    }
    activities.forEach { activity ->
      activity.syncFailure?.let { failure ->
        SyncFailureNotice(
            stringResource(
                Res.string.itinerary_sync_failure_named,
                activity.name,
                stringResource(failure.message()),
            ),
            stringResource(Res.string.itinerary_sync_failure_dismiss, activity.name),
            { onDismissSyncFailure(activity.id) },
            Modifier.testTag(C.Tag.itinerarySyncFailure(activity.id)),
        )
      }
    }
  }
}

@Composable
private fun ActivitySquare(
    activity: ItineraryActivity,
    startTime: String,
    size: Dp,
    onClick: (() -> Unit)?,
) {
  val editLabel = stringResource(Res.string.activity_edit)
  // A confirmed activity is the normal case, so only the other states are written on the square.
  val status =
      when (activity.status) {
        ItineraryActivityStatus.WAITING -> stringResource(Res.string.itinerary_status_waiting)
        ItineraryActivityStatus.REFUSED -> stringResource(Res.string.itinerary_status_refused)
        ItineraryActivityStatus.CONFIRMED,
        null -> null
      }
  TripPlaceSquare(
      size = size,
      name = activity.name,
      detail = if (status == null) startTime else "$startTime\n$status",
      photoUrl = activity.photo?.imageUrl,
      modifier =
          Modifier.testTag(C.Tag.itineraryActivity(activity.id))
              .then(
                  if (onClick == null) Modifier.semantics(mergeDescendants = true) {}
                  else
                      Modifier.clickable(
                          onClickLabel = editLabel,
                          role = Role.Button,
                          onClick = onClick,
                      )
              ),
  )
}

@Composable
private fun AddSquare(size: Dp, day: LocalDate, fullDay: String, onClick: () -> Unit) {
  val description = stringResource(Res.string.itinerary_add_to_day, fullDay)
  Box(
      Modifier.width(size)
          .heightIn(min = size)
          .clip(RoundedCornerShape(22.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
          .clickable(role = Role.Button, onClick = onClick)
          .testTag(C.Tag.itineraryAdd(day))
          .semantics { contentDescription = description },
      contentAlignment = Alignment.Center,
  ) {
    Text(
        stringResource(Res.string.itinerary_add_square),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
  }
}

/** Who took the photos of the plan, as their licences require: each opens its page. */
@Composable
private fun PlanPhotoCredits(activities: List<ItineraryActivity>, onDismiss: () -> Unit) {
  val uriHandler = LocalUriHandler.current
  AlertDialog(
      onDismissRequest = onDismiss,
      title = { Text(stringResource(Res.string.destination_photo_credits_title)) },
      text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
          activities.forEach { activity ->
            val photo = activity.photo ?: return@forEach
            TextButton(onClick = { uriHandler.openUri(photo.sourceUrl) }) {
              Text(stringResource(Res.string.itinerary_photo_credit, activity.locationName))
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = onDismiss) { Text(stringResource(Res.string.close)) }
      },
  )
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
        Text(stringResource(Res.string.itinerary_retry))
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
          pluralStringResource(Res.plurals.itinerary_waiting_suggestions, count, count),
          Modifier.weight(1f),
          style = MaterialTheme.typography.bodyMedium,
      )
      Icon(TripIcons.AutoMirroredFilledKeyboardArrowRight, contentDescription = null)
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
        stringResource(Res.string.itinerary_offline_banner),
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
      Text(stringResource(Res.string.itinerary_sync_failure_dismiss_label))
    }
  }
}

private fun ActivitySyncFailure.message(): StringResource =
    when (this) {
      ActivitySyncFailure.PermissionDenied -> Res.string.itinerary_sync_failure_permission
      ActivitySyncFailure.InvalidDetails -> Res.string.itinerary_sync_failure_invalid
      ActivitySyncFailure.NotFound -> Res.string.itinerary_sync_failure_not_found
      ActivitySyncFailure.Conflict -> Res.string.itinerary_sync_failure_conflict
      ActivitySyncFailure.Unknown -> Res.string.itinerary_sync_failure_unknown
    }

@Composable
private fun RefreshFailedBanner(onRetry: () -> Unit) {
  Row(
      Modifier.fillMaxWidth().padding(horizontal = Spacing.screenPadding),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
        stringResource(Res.string.itinerary_refresh_failed),
        Modifier.weight(1f),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
    TextButton(onClick = onRetry, modifier = Modifier.testTag(C.Tag.itinerary_retry)) {
      Text(stringResource(Res.string.itinerary_retry))
    }
  }
}

private val SQUARE_GAP = 8.dp

private const val MIN_SORTABLE = 3

/** Below this width, divided by the text size, a third of the row is too narrow for a name. */
private val MIN_WIDTH_THREE_SQUARES = 320.dp

/** The least height, at the default text size, that fits fixed buttons and two activities. */
private val MIN_FIXED_HEIGHT = 360.dp
