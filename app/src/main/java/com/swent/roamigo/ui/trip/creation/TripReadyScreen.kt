// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import android.os.Bundle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.R
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.destination.DestinationRepository
import com.swent.roamigo.model.time.currentDay
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.inviting.TripInvitationService
import com.swent.roamigo.ui.components.PhotoCreditsDialogTestTags
import com.swent.roamigo.ui.components.markNotImplemented
import com.swent.roamigo.ui.theme.LightStatusBarContent
import com.swent.roamigo.ui.trip.creation.components.Confetti
import com.swent.roamigo.ui.trip.creation.components.PhotoAction
import com.swent.roamigo.ui.trip.creation.components.TripButton
import com.swent.roamigo.ui.trip.creation.components.TripPhoto
import com.swent.roamigo.ui.trip.creation.components.TripReadyCard
import com.swent.roamigo.ui.trip.creation.components.TripmateInvitationsCard
import com.swent.roamigo.ui.trip.creation.components.glass
import kotlin.time.Duration.Companion.days
import kotlinx.datetime.daysUntil

/** Test tags of the trip-ready screen. */
internal object TripReadyTestTags {
  const val TITLE = "trip_ready_title"
  const val SUMMARY = "trip_ready_summary_title"
  const val ROUTE = "trip_ready_summary_detail"
  const val LOCATION = "trip_ready_location_title"
  const val RETRY = "trip_ready_retry"
  const val PHOTO_CREDITS = "trip_ready_photo_credits"
  const val PHOTO_TITLE = PhotoCreditsDialogTestTags.TITLE
  const val PHOTO_CREATOR = PhotoCreditsDialogTestTags.CREATOR
  const val PHOTO_CREDIT = PhotoCreditsDialogTestTags.CREDIT
  const val PHOTO_CLOSE = PhotoCreditsDialogTestTags.CLOSE
  const val LOADING = "trip_ready_loading"
  const val ERROR = "trip_ready_error"
  const val ITINERARY = "trip_ready_itinerary"
  const val SHARE = "trip_ready_share"
  const val BACK_TO_TRIPS = "trip_ready_back_to_trips"
  const val INVITE_CARD = "trip_ready_invite"
  const val CLOSE = "trip_ready_close"
  const val COUNTDOWN = "trip_ready_countdown"
  const val SUGGEST_CARD = "trip_ready_suggest"
  const val LOCATION_CARD = "trip_ready_location"
}

/**
 * Connects [tripRepository] to [TripReadyScreen] for the selected [tripId].
 *
 * @param photo The city's photo when the creation flow already had it; otherwise it is looked up in
 *   [destinationRepository].
 * @param onInviteClick Opens the invitation sheet; the action is only shown when the current user
 *   is eligible to invite.
 * @param onSuggestClick Opens place suggestions; the card is hidden while it is null.
 * @param onShareTripClick Shares the trip; the button is hidden while it is null.
 * @param invitationService Invites the friends chosen while planning, whom the caller saved in
 *   [savedStateHandle] with [saveTripmates]. Nobody is invited while either is null.
 * @param onBackToTripsClick Returns to Trips home, where the new trip is listed.
 */
@Composable
fun TripReadyRoute(
    tripRepository: TripRepository,
    tripId: String,
    photo: Bundle?,
    onInviteClick: () -> Unit,
    onShareLocationClick: () -> Unit,
    onOpenItineraryClick: () -> Unit,
    onBackToTripsClick: () -> Unit,
    onSuggestClick: (() -> Unit)? = null,
    onShareTripClick: (() -> Unit)? = null,
    currentUserId: String,
    destinationRepository: DestinationRepository? = null,
    invitationService: TripInvitationService? = null,
    savedStateHandle: SavedStateHandle? = null,
) {
  val viewModel =
      viewModel<TripReadyViewModel>(
          key = "trip_ready_${tripId}_$currentUserId",
      ) {
        TripReadyViewModel(tripRepository, tripId, currentUserId, destinationRepository)
      }
  val state by key(viewModel) { viewModel.state.collectAsStateWithLifecycle() }
  val foundPhoto by key(viewModel) { viewModel.photo.collectAsStateWithLifecycle() }
  val invitationsViewModel =
      if (invitationService == null || savedStateHandle == null) null
      else
          viewModel(key = "trip_ready_invitations_$tripId") {
            TripmateInvitationsViewModel(tripId, invitationService, savedStateHandle)
          }
  val invitations = invitationsViewModel?.uiState?.collectAsStateWithLifecycle()?.value
  TripReadyScreen(
      state = state,
      invitations = invitations ?: TripmateInvitationsUiState(),
      onRetryInvitations = { invitationsViewModel?.send() },
      photo = photo ?: remember(foundPhoto) { foundPhoto?.toBundle() },
      onRetry = viewModel::retry,
      onInviteClick = onInviteClick,
      onSuggestClick = onSuggestClick,
      onShareLocationClick = onShareLocationClick,
      onOpenItineraryClick = onOpenItineraryClick,
      onBackToTripsClick = onBackToTripsClick,
      onShareTripClick = onShareTripClick,
  )
}

/**
 * Renders [state] and forwards retry and trip actions to the caller.
 *
 * The invitation card is only shown when [TripReadyState.Ready.canInvite] is true and
 * [onInviteClick] is provided. A null [onSuggestClick] or [onShareTripClick] hides its
 * corresponding action.
 */
@Composable
internal fun TripReadyScreen(
    state: TripReadyState,
    photo: Bundle?,
    onRetry: () -> Unit,
    onInviteClick: (() -> Unit)?,
    onShareLocationClick: () -> Unit,
    onOpenItineraryClick: () -> Unit,
    onBackToTripsClick: () -> Unit,
    onSuggestClick: (() -> Unit)? = null,
    onShareTripClick: (() -> Unit)? = null,
    invitations: TripmateInvitationsUiState = TripmateInvitationsUiState(),
    onRetryInvitations: () -> Unit = {},
) {
  when (state) {
    TripReadyState.Loading ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(Modifier.semantics { testTag = TripReadyTestTags.LOADING })
        }
    TripReadyState.Error ->
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
          Text(
              stringResource(R.string.trip_ready_error),
              Modifier.semantics { testTag = TripReadyTestTags.ERROR },
          )
          Button(
              onClick = onRetry,
              modifier = Modifier.semantics { testTag = TripReadyTestTags.RETRY },
          ) {
            Text(stringResource(R.string.destination_search_retry))
          }
        }
    is TripReadyState.Ready ->
        TripReadySuccessContent(
            state,
            photo,
            onInviteClick = onInviteClick,
            onSuggestClick = onSuggestClick,
            onShareLocationClick = onShareLocationClick,
            onOpenItineraryClick = onOpenItineraryClick,
            onBackToTripsClick = onBackToTripsClick,
            onShareTripClick = onShareTripClick,
            invitations = invitations,
            onRetryInvitations = onRetryInvitations,
        )
  }
}

@Composable
private fun TripReadySuccessContent(
    state: TripReadyState.Ready,
    photo: Bundle?,
    onInviteClick: (() -> Unit)?,
    onShareLocationClick: () -> Unit,
    onOpenItineraryClick: () -> Unit,
    onBackToTripsClick: () -> Unit,
    onSuggestClick: (() -> Unit)?,
    onShareTripClick: (() -> Unit)?,
    invitations: TripmateInvitationsUiState,
    onRetryInvitations: () -> Unit,
) {
  val trip = state.trip
  val colors = MaterialTheme.colorScheme
  val stopsText =
      pluralStringResource(
          R.plurals.trips_stop_count,
          trip.destinations.size,
          trip.destinations.size,
      )
  val durationText =
      pluralStringResource(R.plurals.trips_duration_days, state.days.toInt(), state.days)
  val dates = tripDateRange(state.startDate, state.endDate, withWeekday = false)
  val daysToGo = currentDay().daysUntil(state.startDate)
  val invite = onInviteClick.takeIf { state.canInvite }
  LightStatusBarContent()

  Box(Modifier.fillMaxSize().semantics { testTag = "trip_ready" }) {
    TripPhoto(
        photo = photo,
        topBar = { credits ->
          credits()
          PhotoAction(
              label = stringResource(R.string.close),
              icon = Icons.Outlined.Close,
              tag = TripReadyTestTags.CLOSE,
              onClick = onBackToTripsClick,
          )
        },
    ) {
      BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
        val screenHeight = maxHeight
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
          Column(
              Modifier.fillMaxWidth()
                  .heightIn(min = screenHeight)
                  .navigationBarsPadding()
                  .padding(horizontal = 24.dp, vertical = 16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
          ) {
            Text(
                stringResource(R.string.trip_ready_title, trip.destinations.first().name),
                color = Color.White,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                modifier =
                    Modifier.semantics {
                      heading()
                      testTag = TripReadyTestTags.TITLE
                    },
            )
            Column(
                Modifier.fillMaxWidth()
                    .background(glass, RoundedCornerShape(32.dp))
                    .padding(24.dp)
                    .semantics(mergeDescendants = true) { testTag = TripReadyTestTags.COUNTDOWN },
            ) {
              Text(
                  when {
                    daysToGo > 0 ->
                        pluralStringResource(R.plurals.trip_ready_days_to_go, daysToGo, daysToGo)
                    daysToGo == 0 -> stringResource(R.string.trip_ready_starts_today)
                    else -> stringResource(R.string.trip_ready_under_way)
                  },
                  color = Color.White,
                  style = MaterialTheme.typography.headlineLarge,
                  fontWeight = FontWeight.ExtraBold,
              )
              Text(
                  stringResource(R.string.trip_ready_dates, trip.name, dates),
                  color = Color.White,
                  style = MaterialTheme.typography.bodyMedium,
              )
            }
            TripmateInvitationsCard(
                state = invitations,
                onRetry = onRetryInvitations,
                onInviteClick = invite,
            )
            if (invite != null) {
              TripButton(
                  text = stringResource(R.string.trip_ready_invite),
                  onClick = invite,
                  container = colors.secondary,
                  content = colors.onSecondary,
                  modifier =
                      Modifier.markNotImplemented(invite).semantics {
                        testTag = TripReadyTestTags.INVITE_CARD
                      },
              )
            }
            TripButton(
                text = stringResource(R.string.trip_ready_itinerary),
                onClick = onOpenItineraryClick,
                container = glass,
                content = Color.White,
                modifier =
                    Modifier.markNotImplemented(onOpenItineraryClick).semantics {
                      testTag = TripReadyTestTags.ITINERARY
                    },
            )
          }
          Column(
              Modifier.fillMaxWidth()
                  .background(
                      colors.background,
                      RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
                  )
                  .navigationBarsPadding()
                  .padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            TripReadyCard(
                title = stringResource(R.string.trip_ready_summary, stopsText, durationText),
                detail = trip.destinations.joinToString(" → ") { it.name },
                tag = "summary",
                icon = Icons.Outlined.Place,
                onClick = null,
            )
            if (onSuggestClick != null) {
              TripReadyCard(
                  title = stringResource(R.string.trip_ready_suggest),
                  detail = stringResource(R.string.trip_ready_suggest_detail),
                  tag = "suggest",
                  icon = Icons.Outlined.Check,
                  onClick = onSuggestClick,
              )
            }
            TripReadyCard(
                title = stringResource(R.string.trip_ready_location),
                detail = stringResource(R.string.trip_ready_location_detail),
                tag = "location",
                icon = Icons.Outlined.Place,
                onClick = onShareLocationClick,
            )
            if (onShareTripClick != null) {
              OutlinedButton(
                  onClick = onShareTripClick,
                  shape = CircleShape,
                  border = BorderStroke(1.5.dp, colors.outlineVariant),
                  contentPadding = PaddingValues(horizontal = 20.dp, vertical = 15.dp),
                  modifier =
                      Modifier.fillMaxWidth().semantics { testTag = TripReadyTestTags.SHARE },
              ) {
                Icon(Icons.Outlined.Share, contentDescription = null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.trip_ready_share))
              }
            }
            TextButton(
                onClick = onBackToTripsClick,
                modifier =
                    Modifier.fillMaxWidth().semantics { testTag = TripReadyTestTags.BACK_TO_TRIPS },
            ) {
              Text(stringResource(R.string.trip_ready_back_to_trips))
            }
          }
        }
      }
    }
    Confetti()
  }
}

/** The photo as the trip-ready screen keeps it in its saved state. */
internal fun DestinationPhoto.toBundle(): Bundle =
    Bundle().apply {
      putString("url", imageUrl)
      putString("creator", creator)
      putString("source", sourceUrl)
      putString("license", license)
      putString("licenseUrl", licenseUrl)
      putString("title", title)
      putString("credit", credit)
    }
