// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trip.voting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.time.ZonedClock
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.voting.VoteRepository
import com.swent.roamigo.model.trip.voting.VoteSnapshotSource
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.vote_new
import com.swent.roamigo.shared.resources.vote_not_found
import com.swent.roamigo.shared.resources.vote_tie_action_unavailable
import com.swent.roamigo.shared.resources.vote_write_unavailable
import com.swent.roamigo.shared.resources.votes_empty_description
import com.swent.roamigo.shared.resources.votes_empty_start
import com.swent.roamigo.shared.resources.votes_empty_title
import com.swent.roamigo.shared.resources.votes_load_error
import com.swent.roamigo.shared.resources.votes_loading
import com.swent.roamigo.ui.components.IconTile
import com.swent.roamigo.ui.components.IconTileDefaults
import com.swent.roamigo.ui.map.TripMemberProfiles
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.TripActivityObservation
import com.swent.roamigo.ui.trip.TripActivityState
import com.swent.roamigo.ui.trip.TripIcons
import com.swent.roamigo.ui.trip.rememberLocalDate
import com.swent.roamigo.ui.trip.voting.components.VoteErrorContent
import com.swent.roamigo.ui.trip.voting.components.VotesActions
import com.swent.roamigo.ui.trip.voting.components.VotesHeading
import com.swent.roamigo.ui.trip.voting.components.VotesHintCard
import com.swent.roamigo.ui.trip.voting.components.VotesList
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.stringResource

/**
 * Connects [voteRepository] state and actions to [VotesScreen].
 *
 * @param onOpenVote Opens the selected exact vote ID in read-only detail.
 * @param canWrite Checks the current account and trip eligibility at action and submission time.
 * @param checkAccount Checks whether a UI action still belongs to the trip account.
 * @param interactionHost Renders entry-owned interactions with a function that rechecks current
 *   action eligibility for a vote ID whenever invoked.
 * @param onSuggestPlace opens the form that suggests a place; null hides its button.
 * @param clock tells today's date, which decides whether the trip has ended and ties can still be
 *   resolved.
 */
@Composable
fun VotesRoute(
    voteRepository: VoteRepository,
    tripId: String,
    currentUserId: String,
    onOpenVote: (String) -> Unit,
    onOpenLiveVote: (String) -> Unit,
    onCreateVote: () -> Unit,
    modifier: Modifier = Modifier,
    onCloseVote: ((String) -> Unit)? = null,
    readOnly: Boolean = false,
    hintStore: VotesHintStore = NoVotesHint,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    tripRepository: TripRepository,
    clock: ZonedClock = ZonedClock.systemDefaultZone(),
    activityObservation: TripActivityObservation? = null,
    votesViewModelFactory: ViewModelProvider.Factory =
        VotesViewModel.factory(
            voteRepository,
            tripId,
            currentUserId,
            hintStore,
            activityObservation,
        ),
    resolutionViewModelFactory: ViewModelProvider.Factory =
        TieResolutionViewModel.factory(
            voteRepository,
            tripRepository,
            tripId,
            currentUserId,
            readOnly,
            clock,
        ),
    highlightedVoteId: String? = null,
    onHighlightedVoteVisible: (() -> Unit)? = null,
    members: TripMemberProfiles? = null,
    canWrite: () -> Boolean = { !readOnly },
    checkAccount: () -> Boolean = { true },
    onSuggestPlace: (() -> Unit)? = null,
    interactionHost: @Composable (VotesUiState, (String) -> Boolean) -> Unit = { _, _ -> },
) {
  val scopeKey = "$tripId/$currentUserId"
  val viewModel: VotesViewModel =
      viewModel(
          key = "votes-$scopeKey",
          factory = votesViewModelFactory,
      )
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val hintVisible by viewModel.hintVisible.collectAsStateWithLifecycle()
  val resolution: TieResolutionViewModel =
      viewModel(
          key = "resolution-$scopeKey",
          factory = resolutionViewModelFactory,
      )
  val resolutionState by resolution.state.collectAsStateWithLifecycle()
  val listState = rememberLazyListState()
  if (highlightedVoteId != null && onHighlightedVoteVisible != null) {
    ReportHighlightedVoteVisibility(listState, highlightedVoteId, onHighlightedVoteVisible)
  }
  val today by rememberLocalDate(clock)
  LaunchedEffect(resolution, readOnly) { resolution.updateReadOnly(readOnly) }
  LaunchedEffect(today) { resolution.refreshEligibility() }
  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    resolution.refreshEligibility()
    viewModel.refreshHint()
  }
  val scope = rememberCoroutineScope()
  val unavailableMessage = stringResource(Res.string.vote_tie_action_unavailable)
  val currentCanWrite by rememberUpdatedState(canWrite)
  val writeUnavailableMessage = stringResource(Res.string.vote_write_unavailable)
  fun canWriteNow() =
      currentCanWrite() &&
          activityObservation?.activityState?.value !is TripActivityState.Invalidated
  fun withCurrentTie(action: (VoteUiState.Closed) -> Unit): (VoteUiState.Closed) -> Unit =
      { closed ->
        val current =
            viewModel.stateForVote(closed.vote.uid)?.confirmedTie(closed.vote.uid).takeIf {
              canWriteNow()
            }
        if (current != null) action(current)
        else scope.launch { snackbarHostState.showSnackbar(unavailableMessage) }
      }
  val startRevote =
      remember(viewModel, resolution, snackbarHostState, unavailableMessage) {
        withCurrentTie(resolution::startRevote)
      }
  val startOwnerDecision =
      remember(viewModel, resolution, snackbarHostState, unavailableMessage) {
        withCurrentTie(resolution::startOwnerDecision)
      }
  val confirmOwnerDecision =
      remember(viewModel, resolution, snackbarHostState, unavailableMessage) {
        withCurrentTie { closed ->
          resolution.confirmOwnerDecision(closed) {
            viewModel.stateForVote(closed.vote.uid)?.confirmedTie(closed.vote.uid).takeIf {
              canWriteNow()
            }
          }
        }
      }

  fun VotesUiState.Ready.canOpen(id: String): Boolean =
      canWriteNow() && allowsVoteAction(id, SuggestionOutcome.OPEN)

  fun currentOpenAction(id: String): Boolean {
    val current = viewModel.stateForVote(id) ?: return false
    return current.canOpen(id)
  }
  val ready = state as? VotesUiState.Ready
  val resolutionId = resolutionState.revoteSource?.uid ?: resolutionState.ownerVoteId
  val resolutionAllowed =
      resolutionId == null || !readOnly && ready?.allowsResolutionDraft(resolutionId) != false
  LaunchedEffect(resolutionAllowed) { if (!resolutionAllowed) resolution.invalidateDraft() }
  val voters =
      viewModel(key = "profiles-$scopeKey") {
        VoterProfilesViewModel(voteRepository, tripId, currentUserId, VoterProfileSource.Trip())
      }
  SideEffect { voters.source.updateMembers(members?.resolved) }
  val access by voters.access.collectAsStateWithLifecycle()
  val currentAccess = access?.takeIf {
    ready?.syncState == VotesSyncState.SYNCED &&
        ready.activityState !is TripActivityState.Invalidated
  }
  val profiles = currentAccess?.profiles
  // The forms these open belong to the trip's account and stay closed once it may not write.
  fun whenWritable(action: () -> Unit): () -> Unit = {
    when {
      !checkAccount() -> Unit
      canWriteNow() -> action()
      else -> scope.launch { snackbarHostState.showSnackbar(writeUnavailableMessage) }
    }
  }
  CompositionLocalProvider(LocalVoterProfiles provides profiles) {
    interactionHost(state, ::currentOpenAction)

    val source = resolutionState.revoteSource
    if (source != null && resolutionAllowed) {
      key(source.uid) {
        // A cancelled form releases its draft ViewModel; configuration changes retain it.
        CompositionLocalProvider(LocalViewModelStoreOwner provides rememberViewModelStoreOwner()) {
          CreateVoteRoute(
              voteRepository,
              tripId,
              currentUserId,
              onBack = { resolution.dismiss() },
              onVoteCreated = { id ->
                resolution.dismiss()
                if (canWriteNow()) onOpenLiveVote(id)
              },
              revoteSource = source,
              eligibility = resolutionState.eligibility,
              onRetryEligibility = resolution::refreshEligibility,
              beforeSubmit = { retryVoteId ->
                resolution.checkRevoteBeforeSubmit(retryVoteId, viewModel.uiState, ::canWriteNow)
              },
          )
        }
      }
      return@CompositionLocalProvider
    }
    if (resolutionAllowed)
        OwnerDecisionHost(
            state,
            resolutionState,
            resolution::selectOwnerOption,
            confirmOwnerDecision,
            resolution::dismiss,
            resolution::refreshEligibility,
        )
    val canResolve = resolutionState.canResolve && !resolutionState.submitting
    VotesScreen(
        state = state,
        onOpenVote = { id ->
          viewModel.stateForVote(id)?.let { ready ->
            if (ready.activityState is TripActivityState.Invalidated) return@let
            if (ready.canOpen(id)) onOpenLiveVote(id) else onOpenVote(id)
          }
        },
        onCreateVote = whenWritable(onCreateVote),
        onSuggestPlace = onSuggestPlace?.let(::whenWritable),
        memberIds = currentAccess?.ids,
        onRetry = { viewModel.retry(highlightedVoteId) },
        onRevote = startRevote.takeIf { canResolve },
        onOwnerDecides = startOwnerDecision.takeIf { canResolve && resolutionState.isOwner },
        onCloseVote =
            onCloseVote?.let { close ->
              { id ->
                if (currentOpenAction(id)) close(id)
                else scope.launch { snackbarHostState.showSnackbar(writeUnavailableMessage) }
              }
            },
        readOnly = readOnly || !canWriteNow(),
        showHint = hintVisible,
        onDismissHint = viewModel::dismissHint,
        onShowHint = viewModel::showHint,
        modifier = modifier,
        listState = listState,
        highlightedVoteId = highlightedVoteId,
        eligibility = resolutionState.eligibility,
        onRetryEligibility = resolution::refreshEligibility,
        snackbarHostState = snackbarHostState,
        authorNames = members?.members.orEmpty().mapValues { it.value.displayName },
        zone = clock.zone,
        onRetryActivities = { activityObservation?.retryActivities() },
    )
  }
}

private suspend fun TieResolutionViewModel.checkRevoteBeforeSubmit(
    retryVoteId: String?,
    votes: StateFlow<VotesUiState>,
    canWrite: () -> Boolean,
): RevoteCheck {
  val check = validateRevoteSubmission(retryVoteId, votes, canWrite).await()
  // Observation can change after the refresh completes but before this caller resumes.
  if (check != RevoteCheck.ALLOWED) return check
  return currentRevoteCheck(retryVoteId, votes.value, canWrite)
}

@Composable
private fun ReportHighlightedVoteVisibility(
    listState: LazyListState,
    voteId: String,
    onVisible: () -> Unit,
) {
  val lifecycle = LocalLifecycleOwner.current.lifecycle
  val reportVisible by rememberUpdatedState(onVisible)
  LaunchedEffect(listState, voteId, lifecycle) {
    snapshotFlow { listState.layoutInfo.visibleItemsInfo.any { it.key == voteId } }
        .combine(lifecycle.currentStateFlow) { visible, lifecycleState ->
          visible && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
        }
        .first { it }
    reportVisible()
  }
}

/**
 * Stateless content of the Votes tab.
 *
 * @param onSuggestPlace opens the form that suggests a place; null hides its button.
 * @param memberIds the trip's confirmed members, who a turnout is counted against; null while they
 *   are not known.
 */
@Composable
fun VotesScreen(
    state: VotesUiState,
    onOpenVote: (String) -> Unit,
    onCreateVote: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onCloseVote: ((String) -> Unit)? = null,
    readOnly: Boolean = false,
    showHint: Boolean = false,
    onDismissHint: () -> Unit = {},
    onShowHint: () -> Unit = {},
    onRevote: ((VoteUiState.Closed) -> Unit)? = null,
    onOwnerDecides: ((VoteUiState.Closed) -> Unit)? = null,
    listState: LazyListState = rememberLazyListState(),
    eligibility: ResolutionEligibility? = null,
    onRetryEligibility: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    highlightedVoteId: String? = null,
    authorNames: Map<String, String> = emptyMap(),
    zone: TimeZone = TimeZone.currentSystemDefault(),
    onRetryActivities: () -> Unit = {},
    onSuggestPlace: (() -> Unit)? = null,
    memberIds: Set<String>? = null,
) {
  var snackbarHeight by remember { mutableIntStateOf(0) }
  val density = LocalDensity.current
  Scaffold(
      modifier = modifier,
      containerColor = MaterialTheme.colorScheme.background,
  ) { padding ->
    Column(
        Modifier.fillMaxSize()
            .padding(padding)
            .padding(horizontal = Spacing.screenPadding, vertical = Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
    ) {
      if (
          state is VotesUiState.Ready &&
              state.closedVotes.any { vote ->
                state.finalSummaries[vote.uid]?.let {
                  VoteUiState.Closed(vote, it).isUnresolvedTie
                } == true
              }
      ) {
        eligibility?.let { ResolutionEligibilityContent(it, onRetryEligibility) }
      }
      // The hint, and the way to read it again, are kept away while a vote from a notification is
      // highlighted. Decided here once, so the card and the "?" cannot disagree.
      val canEdit = !readOnly && state is VotesUiState.Ready
      val hintAllowed = canEdit && highlightedVoteId == null
      // Scrolls with the votes, so that it never takes their place on a small display.
      val header: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
          VotesHeading(
              openCount = (state as? VotesUiState.Ready)?.openVoteCount,
              onShowHint = onShowHint.takeIf { hintAllowed && !showHint },
          )
          if (hintAllowed && showHint) VotesHintCard(onDismiss = onDismissHint)
        }
      }
      if (state !is VotesUiState.Ready && state != VotesUiState.Empty) header()
      Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        when (state) {
          VotesUiState.Loading ->
              Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(Spacing.medium),
              ) {
                CircularProgressIndicator()
                Text(stringResource(Res.string.votes_loading))
              }
          VotesUiState.Empty ->
              VotesEmptyContent(
                  header = header,
                  voteMissing = highlightedVoteId != null,
                  readOnly = readOnly,
                  onCreateVote = onCreateVote,
                  onSuggestPlace = onSuggestPlace,
              )
          VotesUiState.Error ->
              VoteErrorContent(stringResource(Res.string.votes_load_error), onRetry)
          is VotesUiState.Ready ->
              VotesList(
                  state,
                  onOpenVote,
                  onRetry,
                  onCloseVote = onCloseVote.takeUnless { readOnly },
                  onRevote = onRevote.takeUnless { readOnly },
                  onOwnerDecides = onOwnerDecides.takeUnless { readOnly },
                  listState = listState,
                  extraBottomPadding = with(density) { snackbarHeight.toDp() },
                  highlightedVoteId = highlightedVoteId,
                  authorNames = authorNames,
                  zone = zone,
                  onRetryActivities = onRetryActivities,
                  readOnly = readOnly,
                  memberIds = memberIds,
                  header = header,
              )
        }
        // Floats over the bottom of the list rather than the Scaffold's slot, so that a snackbar
        // never covers New vote below it. Its measured height (0 when nothing is shown) lets the
        // list scroll its last card above it.
        SnackbarHost(
            snackbarHostState,
            Modifier.align(Alignment.BottomCenter)
                .onSizeChanged { snackbarHeight = it.height }
                .testTag(C.Tag.votes_snackbar),
        )
      }
      if (canEdit) {
        // The empty state has its own button under the explanation, so this one only needs the
        // first-vote wording when the list is ready but still has nothing to open.
        val canStartFirstVote =
            (state as? VotesUiState.Ready)?.let {
              it.voteSource == VoteSnapshotSource.SERVER_CONFIRMED &&
                  !it.hasVotes &&
                  it.suggestionVoting.suggestions.isEmpty()
            } == true
        VotesActions(onCreateVote, onSuggestPlace) {
          Icon(TripIcons.FilledAdd, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(Modifier.width(Spacing.small))
          Text(
              stringResource(
                  if (canStartFirstVote) Res.string.votes_empty_start else Res.string.vote_new
              )
          )
        }
      }
    }
  }
}

/** Says that the trip has no votes, or that the vote a notification was about is gone. */
@Composable
private fun VotesEmptyContent(
    header: @Composable () -> Unit,
    voteMissing: Boolean,
    readOnly: Boolean,
    onCreateVote: () -> Unit,
    onSuggestPlace: (() -> Unit)?,
) {
  BoxWithConstraints(Modifier.fillMaxSize()) {
    // Scrolls so the buttons stay reachable on a small display or in landscape.
    Column(
        modifier =
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
      header()
      Spacer(Modifier.weight(1f))
      if (voteMissing) {
        VoteErrorContent(stringResource(Res.string.vote_not_found))
      } else {
        IconTile(TripIcons.OutlinedCheckBox, tileSize = IconTileDefaults.EmptyStateSize)
        Text(
            stringResource(Res.string.votes_empty_title),
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            stringResource(Res.string.votes_empty_description),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!readOnly) {
          // Right under the explanation, so nobody has to look for it.
          Spacer(Modifier.height(Spacing.small))
          VotesActions(onCreateVote, onSuggestPlace) {
            Text(stringResource(Res.string.votes_empty_start))
          }
        }
      }
      Spacer(Modifier.weight(1f))
    }
  }
}
