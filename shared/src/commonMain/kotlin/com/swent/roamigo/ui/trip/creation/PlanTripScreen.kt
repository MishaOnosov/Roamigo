// Author : Constantin Dunoyer de Segonzac
// Co-author : ChatGPT-Codex
// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trip.creation

import org.jetbrains.compose.resources.StringResource
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.city_lisbon
import com.swent.roamigo.shared.resources.c2_title
import com.swent.roamigo.shared.resources.c2_trip_days
import com.swent.roamigo.shared.resources.close
import com.swent.roamigo.shared.resources.create_trip_add_stop
import com.swent.roamigo.shared.resources.create_trip_auth_error
import com.swent.roamigo.shared.resources.create_trip_back
import com.swent.roamigo.shared.resources.create_trip_change_dates
import com.swent.roamigo.shared.resources.create_trip_choose_dates
import com.swent.roamigo.shared.resources.create_trip_continue
import com.swent.roamigo.shared.resources.create_trip_dates_description
import com.swent.roamigo.shared.resources.create_trip_dates_incomplete
import com.swent.roamigo.shared.resources.create_trip_draft_restore_error
import com.swent.roamigo.shared.resources.create_trip_going_to
import com.swent.roamigo.shared.resources.create_trip_network_error
import com.swent.roamigo.shared.resources.create_trip_permission_error
import com.swent.roamigo.shared.resources.create_trip_privacy_note
import com.swent.roamigo.shared.resources.create_trip_retry
import com.swent.roamigo.shared.resources.create_trip_search_go
import com.swent.roamigo.shared.resources.create_trip_sign_in
import com.swent.roamigo.shared.resources.create_trip_start_planning
import com.swent.roamigo.shared.resources.create_trip_title
import com.swent.roamigo.shared.resources.create_trip_tripmates_field
import com.swent.roamigo.shared.resources.create_trip_unknown_error
import com.swent.roamigo.shared.resources.create_trip_validation_error
import com.swent.roamigo.shared.resources.create_trip_when
import com.swent.roamigo.shared.resources.create_trip_whos_coming
import com.swent.roamigo.shared.resources.destination_geonames_credit
import com.swent.roamigo.shared.resources.destination_popular_title
import com.swent.roamigo.shared.resources.destination_search_done
import com.swent.roamigo.shared.resources.destination_search_empty
import com.swent.roamigo.shared.resources.destination_search_error
import com.swent.roamigo.shared.resources.destination_search_results
import com.swent.roamigo.shared.resources.destination_search_retry
import com.swent.roamigo.ui.trip.TripIcons
import com.swent.roamigo.ui.trip.TripBackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.swent.roamigo.ui.trip.TripTexts
import com.swent.roamigo.ui.trip.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.destination.Destination
import com.swent.roamigo.model.trip.TripCreationException
import com.swent.roamigo.ui.theme.LightStatusBarContent
import com.swent.roamigo.ui.trip.creation.components.CreateTripScaffoldTestTags
import com.swent.roamigo.ui.trip.creation.components.DestinationCard
import com.swent.roamigo.ui.trip.creation.components.DestinationScreenTestTags
import com.swent.roamigo.ui.trip.creation.components.DestinationSearchBar
import com.swent.roamigo.ui.trip.creation.components.PhotoAction
import com.swent.roamigo.ui.trip.creation.components.SelectedDestinations
import com.swent.roamigo.ui.trip.creation.components.SelectedDestinationsTestTags
import com.swent.roamigo.ui.trip.creation.components.SelectedTripmates
import com.swent.roamigo.ui.trip.creation.components.TripButton
import com.swent.roamigo.ui.trip.creation.components.TripPhoto
import com.swent.roamigo.ui.trip.creation.components.destinationCards
import com.swent.roamigo.ui.trip.creation.components.glass
import com.swent.roamigo.ui.trip.creation.components.photoShade

/** Test tags of [PlanTripScreen]. */
object PlanTripTestTags {
  const val CONTENT = "plan_trip_content"
  const val DATES_FIELD = "plan_trip_dates"
  const val TRIPMATES_FIELD = "plan_trip_tripmates"
  const val PRIVACY_NOTE = "plan_trip_privacy_note"
  const val IDEAS = "plan_trip_ideas"
  const val CITY = "plan_trip_city"
}

private const val GRID_COLUMNS = 2
/** Position of the search field in the list, brought to the top while searching. */
private const val SEARCH_ITEM_INDEX = 1
/** Share of the screen above the search field on the picker, and above the sheet afterwards. */
private const val MIN_TITLE_SHARE = 0.25f
/** Height of what the picker shows below its title: the field, the ideas and the gaps. */
private val BELOW_TITLE = 360.dp
private const val HERO_SHARE = 0.55f

/**
 * The new-trip form: a full-screen city picker ("Where to next?"), then the chosen city with when
 * and with whom. Searching replaces the popular cities with the results, around the same field.
 */
@Composable
fun PlanTripScreen(
    uiState: CreateTripUiState,
    onClose: () -> Unit,
    onQueryChange: (String) -> Unit,
    onToggleDestination: (Destination) -> Unit,
    onRemoveDestination: (Destination) -> Unit,
    onRetrySearch: () -> Unit,
    onRequestPhoto: (Destination) -> Unit,
    onOpenDates: () -> Unit,
    onOpenTripmates: () -> Unit,
    onRemoveTripmate: (Tripmate) -> Unit,
    onStartPlanning: () -> Unit,
    onSignIn: () -> Unit,
) {
  // Whether the user went back to the picker from the chosen city, and why.
  var picking by rememberSaveable { mutableStateOf(false) }
  var addingStop by rememberSaveable { mutableStateOf(false) }
  val choosing =
      uiState.selectedDestinations.isEmpty() || picking || uiState.isSearchingDestinations

  if (choosing) {
    // Back from adding a stop returns to the chosen city, not to leaving the whole trip.
    TripBackHandler(
        enabled =
            addingStop &&
                uiState.selectedDestinations.isNotEmpty() &&
                !uiState.isSearchingDestinations &&
                !uiState.isSubmitting
    ) {
      picking = false
      addingStop = false
    }
    CityPicker(
        uiState = uiState,
        focusSearch = addingStop,
        onClose = onClose,
        // Someone who is typing stays here, even after emptying the field to type something else.
        onQueryChange = {
          picking = true
          onQueryChange(it)
        },
        onToggleDestination = onToggleDestination,
        onRemoveDestination = onRemoveDestination,
        onRetrySearch = onRetrySearch,
        onRequestPhoto = onRequestPhoto,
        onPicked = {
          picking = false
          addingStop = false
        },
    )
  } else {
    TripBackHandler(enabled = !uiState.isSubmitting) { picking = true }
    ChosenCity(
        uiState = uiState,
        onBack = { picking = true },
        onClose = onClose,
        onAddStop = {
          picking = true
          addingStop = true
        },
        onRemoveDestination = onRemoveDestination,
        onRequestPhoto = onRequestPhoto,
        onOpenDates = onOpenDates,
        onOpenTripmates = onOpenTripmates,
        onRemoveTripmate = onRemoveTripmate,
        onStartPlanning = onStartPlanning,
        onSignIn = onSignIn,
    )
  }
}

/** The first screen: a photo, the search field and popular cities to swipe through. */
@Composable
private fun CityPicker(
    uiState: CreateTripUiState,
    focusSearch: Boolean,
    onClose: () -> Unit,
    onQueryChange: (String) -> Unit,
    onToggleDestination: (Destination) -> Unit,
    onRemoveDestination: (Destination) -> Unit,
    onRetrySearch: () -> Unit,
    onRequestPhoto: (Destination) -> Unit,
    onPicked: () -> Unit,
) {
  val searching = uiState.isSearchingDestinations
  val colors = MaterialTheme.colorScheme
  val focusManager = LocalFocusManager.current
  val keyboard = LocalSoftwareKeyboardController.current
  val searchFocus = remember { FocusRequester() }
  val gridState = rememberLazyGridState()
  LaunchedEffect(searching) { if (searching) gridState.scrollToItem(SEARCH_ITEM_INDEX) }
  if (!searching) LightStatusBarContent()
  val onPhoto = if (searching) colors.onBackground else Color.White

  Box(Modifier.fillMaxSize().background(colors.background)) {
    if (!searching) {
      Image(
          painterResource(Res.drawable.city_lisbon),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
      )
      Box(Modifier.fillMaxSize().background(photoShade))
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
      Row(
          Modifier.fillMaxWidth().padding(horizontal = 14.dp),
          horizontalArrangement = Arrangement.End,
      ) {
        PhotoAction(
            label = stringResource(Res.string.close),
            icon = TripIcons.OutlinedClose,
            tag = CreateTripScaffoldTestTags.CLOSE,
            onClick = onClose,
            tint = onPhoto,
            enabled = !uiState.isSubmitting,
        )
      }
      BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
        // The ideas sit at the bottom, with the title and the field resting on them.
        val titleRoom = (maxHeight - BELOW_TITLE).coerceAtLeast(maxHeight * MIN_TITLE_SHARE)
        LazyVerticalGrid(
            columns = GridCells.Fixed(GRID_COLUMNS),
            state = gridState,
            modifier = Modifier.fillMaxSize().testTag(PlanTripTestTags.CONTENT),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          fullWidthItem("title") {
            Column(
                Modifier.heightIn(min = if (searching) 0.dp else titleRoom),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
            ) {
              if (!searching) {
                Text(
                    stringResource(Res.string.create_trip_title),
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.semantics { heading() },
                )
              }
              if (uiState.draftRestoreFailed) {
                Text(
                    text = stringResource(Res.string.create_trip_draft_restore_error),
                    color = colors.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier =
                        Modifier.background(colors.errorContainer, MaterialTheme.shapes.small)
                            .padding(12.dp)
                            .testTag(DestinationScreenTestTags.DRAFT_RESTORE_ERROR),
                )
              }
            }
          }
          fullWidthItem("search") {
            LaunchedEffect(Unit) { if (focusSearch) searchFocus.requestFocus() }
            DestinationSearchBar(
                query = uiState.destinationQuery,
                onQueryChange = onQueryChange,
                enabled = !uiState.isSubmitting,
                focusRequester = searchFocus,
                shape = CircleShape,
                containerColor = colors.surface,
                minHeight = 60.dp,
                trailing = {
                  val label = stringResource(Res.string.create_trip_search_go)
                  Box(
                      Modifier.padding(end = 8.dp)
                          .size(48.dp)
                          .clip(CircleShape)
                          .background(colors.secondary)
                          .clickable(role = Role.Button) {
                            if (uiState.destinationQuery.isBlank()) searchFocus.requestFocus()
                            else keyboard?.hide()
                          }
                          .semantics { contentDescription = label },
                      contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                        TripIcons.AutoMirroredOutlinedArrowForward,
                        contentDescription = null,
                        tint = colors.onSecondary,
                    )
                  }
                },
            )
          }
          if (uiState.selectedDestinations.isNotEmpty()) {
            fullWidthItem("selected") {
              SelectedDestinations(uiState.selectedDestinations, onRemoveDestination)
            }
          }
          if (searching) {
            searchResults(uiState, onToggleDestination, onRetrySearch, onRequestPhoto)
          } else {
            fullWidthItem("ideas") {
              CityIdeas(uiState, onToggleDestination, onRequestPhoto, onPicked)
            }
          }
        }
      }
      if (searching || uiState.selectedDestinations.isNotEmpty()) {
        TripButton(
            text =
                stringResource(
                    if (searching) Res.string.destination_search_done
                    else Res.string.create_trip_continue
                ),
            onClick = {
              focusManager.clearFocus()
              if (searching) onQueryChange("")
              onPicked()
            },
            modifier =
                Modifier.padding(horizontal = 24.dp, vertical = 12.dp).semantics {
                  testTag = CreateTripScaffoldTestTags.PRIMARY_ACTION
                },
        )
      }
    }
  }
}

@Composable
private fun CityIdeas(
    uiState: CreateTripUiState,
    onToggleDestination: (Destination) -> Unit,
    onRequestPhoto: (Destination) -> Unit,
    onPicked: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text(
        stringResource(Res.string.destination_popular_title),
        style = MaterialTheme.typography.titleSmall,
        color = Color.White,
        modifier = Modifier.semantics { heading() },
    )
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag(PlanTripTestTags.IDEAS),
    ) {
      items(uiState.popularDestinations, key = { it.stableId }) { destination ->
        val selected = uiState.selectedDestinations.any { it.stableId == destination.stableId }
        DestinationCard(
            destination = destination,
            selected = selected,
            photo = uiState.photosByDestinationId[destination.stableId],
            photoUnavailable = destination.stableId in uiState.destinationIdsWithoutPhoto,
            onRequestPhoto = { onRequestPhoto(destination) },
            onClick = {
              onToggleDestination(destination)
              if (!selected) onPicked()
            },
            modifier = Modifier.size(width = 132.dp, height = 200.dp),
        )
      }
    }
  }
}

/** The chosen city fills the screen, with the dates and the group on a sheet below it. */
@Composable
private fun ChosenCity(
    uiState: CreateTripUiState,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onAddStop: () -> Unit,
    onRemoveDestination: (Destination) -> Unit,
    onRequestPhoto: (Destination) -> Unit,
    onOpenDates: () -> Unit,
    onOpenTripmates: () -> Unit,
    onRemoveTripmate: (Tripmate) -> Unit,
    onStartPlanning: () -> Unit,
    onSignIn: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val first = uiState.selectedDestinations.first()
  val photo = uiState.photosByDestinationId[first.stableId]
  LaunchedEffect(first.stableId) { onRequestPhoto(first) }
  val error = uiState.creationError
  // The date card can be scrolled out of sight, so the button says what is missing and opens it.
  val needsDates = !uiState.hasValidDates
  val sheetShape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
  LightStatusBarContent()

  TripPhoto(
      photo = photo,
      topBar = { credits ->
        PhotoAction(
            label = stringResource(Res.string.create_trip_back),
            icon = TripIcons.AutoMirroredOutlinedArrowBack,
            tag = CreateTripScaffoldTestTags.BACK,
            onClick = onBack,
            enabled = !uiState.isSubmitting,
        )
        credits()
        PhotoAction(
            label = stringResource(Res.string.close),
            icon = TripIcons.OutlinedClose,
            tag = CreateTripScaffoldTestTags.CLOSE,
            onClick = onClose,
            enabled = !uiState.isSubmitting,
        )
      },
  ) {
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
      val heroHeight = maxHeight * HERO_SHARE
      val sheetHeight = maxHeight - heroHeight
      Column(
          Modifier.fillMaxSize()
              .verticalScroll(rememberScrollState())
              .testTag(PlanTripTestTags.CONTENT)
      ) {
        Column(
            Modifier.fillMaxWidth()
                .heightIn(min = heroHeight)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom),
        ) {
          Text(
              stringResource(Res.string.create_trip_going_to),
              color = Color.White,
              style = MaterialTheme.typography.titleMedium,
          )
          Text(
              first.name,
              color = Color.White,
              style = MaterialTheme.typography.displayLarge,
              fontWeight = FontWeight.ExtraBold,
              modifier =
                  Modifier.semantics {
                    heading()
                    testTag = PlanTripTestTags.CITY
                  },
          )
          // With several stops they are all listed, so each can be taken out.
          if (uiState.selectedDestinations.size > 1) {
            SelectedDestinations(uiState.selectedDestinations, onRemoveDestination)
          }
          Row(
              Modifier.clip(CircleShape)
                  .background(glass)
                  .clickable(
                      enabled = !uiState.isSubmitting,
                      role = Role.Button,
                      onClick = onAddStop,
                  )
                  .semantics { testTag = SelectedDestinationsTestTags.ADD_STOP }
                  .heightIn(min = 48.dp)
                  .padding(horizontal = 18.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(TripIcons.OutlinedAdd, contentDescription = null, tint = Color.White)
            Text(
                stringResource(Res.string.create_trip_add_stop),
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
            )
          }
        }
        Column(
            Modifier.fillMaxWidth()
                .heightIn(min = sheetHeight)
                .background(colors.background, sheetShape)
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          WhenCard(uiState, onOpenDates)
          Text(
              stringResource(Res.string.create_trip_whos_coming),
              style = MaterialTheme.typography.titleSmall,
              color = colors.onBackground,
              modifier = Modifier.semantics { heading() },
          )
          SelectedTripmates(
              tripmates = uiState.selectedTripmates,
              onRemove = onRemoveTripmate,
              onAdd = onOpenTripmates,
              addLabel = stringResource(Res.string.create_trip_tripmates_field),
              enabled = !uiState.isSubmitting,
              addModifier = Modifier.testTag(PlanTripTestTags.TRIPMATES_FIELD),
          )
          Text(
              stringResource(Res.string.create_trip_privacy_note),
              style = MaterialTheme.typography.bodyMedium,
              color = colors.onSurfaceVariant,
              modifier = Modifier.testTag(PlanTripTestTags.PRIVACY_NOTE),
          )
        }
      }
    }
    Column(
        Modifier.fillMaxWidth()
            .background(colors.background)
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (error != null) {
        Text(
            stringResource(creationErrorText(error)),
            color = colors.error,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
      }
      TripButton(
          text =
              stringResource(
                  if (needsDates) Res.string.create_trip_choose_dates else startPlanningLabel(error)
              ),
          onClick = {
            when {
              needsDates -> onOpenDates()
              error is TripCreationException.NotAuthenticated -> onSignIn()
              else -> onStartPlanning()
            }
          },
          enabled = needsDates && !uiState.isSubmitting || uiState.canCreateTrip,
          busy = uiState.isSubmitting,
          modifier = Modifier.semantics { testTag = CreateTripScaffoldTestTags.PRIMARY_ACTION },
      )
    }
  }
}

@Composable
private fun WhenCard(uiState: CreateTripUiState, onOpenDates: () -> Unit) {
  val colors = MaterialTheme.colorScheme
  val start = uiState.startDate
  val end = uiState.endDate
  val complete = start != null && end != null && !uiState.isSelectingEndDate
  val value =
      when {
        start == null || end == null -> stringResource(Res.string.c2_title)
        uiState.isSelectingEndDate ->
            stringResource(
                Res.string.create_trip_dates_incomplete,
                tripDay(start, needsYear(start, start)),
            )
        else -> tripDateRange(start, end)
      }
  val length =
      if (complete) {
        val days = uiState.tripDays.toInt()
        pluralStringResource(Res.plurals.c2_trip_days, days, days)
      } else null
  val description =
      stringResource(
          Res.string.create_trip_dates_description,
          listOfNotNull(value, length).joinToString(", "),
      )
  val clickLabel = stringResource(Res.string.create_trip_change_dates)
  Row(
      Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(28.dp))
          .background(colors.surfaceVariant)
          .clickable(
              enabled = !uiState.isSubmitting,
              onClickLabel = clickLabel,
              role = Role.Button,
              onClick = onOpenDates,
          )
          .semantics {
            contentDescription = description
            testTag = PlanTripTestTags.DATES_FIELD
          }
          .padding(20.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(Modifier.weight(1f)) {
      Text(
          stringResource(Res.string.create_trip_when),
          style = MaterialTheme.typography.labelMedium,
          color = colors.onSurfaceVariant,
      )
      Text(
          value,
          style =
              if (complete) MaterialTheme.typography.headlineSmall
              else MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
          color = colors.onSurface,
      )
      if (length != null) {
        Text(
            length,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
      }
    }
    Box(
        Modifier.size(52.dp).clip(CircleShape).background(colors.primary),
        contentAlignment = Alignment.Center,
    ) {
      Icon(TripIcons.OutlinedCalendarMonth, contentDescription = null, tint = colors.onPrimary)
    }
  }
}

private fun LazyGridScope.searchResults(
    uiState: CreateTripUiState,
    onToggleDestination: (Destination) -> Unit,
    onRetry: () -> Unit,
    onRequestPhoto: (Destination) -> Unit,
) {
  when (uiState.destinationSearchStatus) {
    DestinationSearchStatus.INITIAL -> Unit
    DestinationSearchStatus.LOADING ->
        fullWidthItem("loading") {
          Box(
              Modifier.fillMaxWidth()
                  .padding(vertical = 32.dp)
                  .testTag(DestinationScreenTestTags.LOADING),
              contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        }
    DestinationSearchStatus.EMPTY ->
        fullWidthItem("empty") {
          Text(
              stringResource(Res.string.destination_search_empty),
              modifier = Modifier.testTag(DestinationScreenTestTags.EMPTY),
              color = MaterialTheme.colorScheme.onBackground,
              style = MaterialTheme.typography.bodyLarge,
          )
        }
    DestinationSearchStatus.ERROR ->
        fullWidthItem("error") {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(
                    uiState.destinationSearchErrorRes ?: TripTexts.destinationSearchError
                ),
                modifier = Modifier.testTag(DestinationScreenTestTags.ERROR),
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(
                onClick = onRetry,
                modifier = Modifier.testTag(DestinationScreenTestTags.RETRY),
            ) {
              Text(stringResource(Res.string.destination_search_retry))
            }
          }
        }
    DestinationSearchStatus.RESULTS -> {
      destinationCards(
          title = TripTexts.destinationSearchResults,
          destinations = uiState.visibleDestinations,
          uiState = uiState,
          onToggleDestination = onToggleDestination,
          onRequestPhoto = onRequestPhoto,
      )
      fullWidthItem("credit") {
        Text(
            stringResource(Res.string.destination_geonames_credit),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

/** Adds an item that spans every column of the grid. */
fun LazyGridScope.fullWidthItem(
    key: String,
    content: @Composable LazyGridItemScope.() -> Unit,
) = item(key = key, span = { GridItemSpan(maxLineSpan) }, content = content)

private fun startPlanningLabel(error: TripCreationException?): StringResource =
    when (error) {
      is TripCreationException.NotAuthenticated -> Res.string.create_trip_sign_in
      is TripCreationException.Network,
      is TripCreationException.Unknown -> Res.string.create_trip_retry
      else -> Res.string.create_trip_start_planning
    }

private fun creationErrorText(error: TripCreationException): StringResource =
    when (error) {
      is TripCreationException.NotAuthenticated -> Res.string.create_trip_auth_error
      is TripCreationException.PermissionDenied -> Res.string.create_trip_permission_error
      is TripCreationException.Validation -> Res.string.create_trip_validation_error
      is TripCreationException.Network -> Res.string.create_trip_network_error
      is TripCreationException.Unknown -> Res.string.create_trip_unknown_error
    }
