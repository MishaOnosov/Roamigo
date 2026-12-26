// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.addplaces

import androidx.compose.foundation.layout.BoxScope
import com.swent.roamigo.ui.image.RemoteImage
import com.swent.roamigo.ui.trip.stringResource
import com.swent.roamigo.ui.trip.rememberTripTimeFormatter
import com.swent.roamigo.ui.trip.rememberTripDayFormatter
import com.swent.roamigo.ui.trip.TripIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.add_places_add
import com.swent.roamigo.shared.resources.add_places_failed
import com.swent.roamigo.shared.resources.add_places_added_at
import com.swent.roamigo.shared.resources.add_places_change_time
import com.swent.roamigo.shared.resources.add_places_none
import com.swent.roamigo.shared.resources.add_places_not_added
import com.swent.roamigo.shared.resources.add_places_offline
import com.swent.roamigo.shared.resources.add_places_one_with_details
import com.swent.roamigo.shared.resources.add_places_picked_at
import com.swent.roamigo.shared.resources.add_places_resolve_failed
import com.swent.roamigo.shared.resources.add_places_search_in
import com.swent.roamigo.shared.resources.add_places_title
import com.swent.roamigo.shared.resources.create_trip_back
import com.swent.roamigo.shared.resources.activity_place_empty
import com.swent.roamigo.shared.resources.activity_place_photo_credit
import com.swent.roamigo.shared.resources.activity_place_popular_loading
import com.swent.roamigo.shared.resources.activity_place_retry
import com.swent.roamigo.shared.resources.activity_place_search
import com.swent.roamigo.shared.resources.activity_place_unavailable
import com.swent.roamigo.model.place.ActivityCategory
import com.swent.roamigo.model.place.categorizeActivity
import com.swent.roamigo.ui.components.PlaceSquare
import com.swent.roamigo.ui.components.PrimaryButton
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.grouping.CategoryFilterChips
import com.swent.roamigo.ui.trip.grouping.label
import kotlin.time.Duration.Companion.days
import kotlinx.datetime.LocalDate

/** Test tags of [AddPlacesScreen]. */
object AddPlacesTestTags {
  const val GRID = "add_places_grid"
  const val QUERY = "add_places_query"
  const val CONFIRM = "add_places_confirm"
  const val BACK = "add_places_back"
  const val DETAILS = "add_places_details"
  const val RETRY_SEARCH = "add_places_retry_search"

  fun day(day: LocalDate) = "add_places_day_$day"

  fun tile(id: String) = "add_places_tile_$id"

  fun time(id: String) = "add_places_time_$id"
}

/**
 * A grid of places to tick, with the day the ticks go to and one button that adds them all.
 *
 * @param onAddOne opens the form for a single activity with all its details.
 */
@Composable
fun AddPlacesScreen(
    state: AddPlacesUiState,
    onDaySelected: (LocalDate) -> Unit,
    onQueryChange: (String) -> Unit,
    onRetrySearch: () -> Unit,
    onToggle: (PlaceTile) -> Unit,
    onEditTime: (PlacePick) -> Unit,
    onAdd: () -> Unit,
    onAddOne: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val dayFormatter = rememberTripDayFormatter()
  val timeFormatter = rememberTripTimeFormatter()
  val categories = state.tiles.associate { it.id to it.category() }
  val present = categories.values.distinct().sorted()
  var chosen by rememberSaveable { mutableStateOf<ActivityCategory?>(null) }
  // A search can leave nothing of the chosen category, which would hide every result.
  val filter = chosen?.takeIf { it in present }
  val groups =
      state.tiles
          .groupBy { categories.getValue(it.id) }
          .entries
          .sortedBy { it.key }
          .associate { it.toPair() }
          .filterKeys { filter == null || it == filter }
  Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    BoxWithConstraints(Modifier.safeDrawingPadding().imePadding()) {
      val width = maxWidth - Spacing.screenPadding * 2
      val tileSize = (width - GAP) / 2
      Column(Modifier.fillMaxSize()) {
        // Everything above the button scrolls, so large text and landscape never hide the grid.
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f).fillMaxWidth().testTag(AddPlacesTestTags.GRID),
            contentPadding = PaddingValues(Spacing.screenPadding),
            horizontalArrangement = Arrangement.spacedBy(GAP),
            verticalArrangement = Arrangement.spacedBy(GAP),
        ) {
          item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onBack, Modifier.testTag(AddPlacesTestTags.BACK)) {
                  Icon(
                      TripIcons.AutoMirroredFilledArrowBack,
                      contentDescription = stringResource(Res.string.create_trip_back),
                  )
                }
                Text(
                    stringResource(
                        Res.string.add_places_title,
                        dayFormatter(state.day),
                    ),
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall,
                )
              }
              LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                items(state.days, key = { it.toEpochDays() }) { day ->
                  FilterChip(
                      selected = day == state.day,
                      onClick = { onDaySelected(day) },
                      label = { Text(dayFormatter(day)) },
                      modifier = Modifier.testTag(AddPlacesTestTags.day(day)),
                  )
                }
              }
              OutlinedTextField(
                  value = state.query,
                  onValueChange = onQueryChange,
                  singleLine = true,
                  label = {
                    Text(
                        state.city?.let { stringResource(Res.string.add_places_search_in, it) }
                            ?: stringResource(Res.string.activity_place_search)
                    )
                  },
                  modifier = Modifier.fillMaxWidth().testTag(AddPlacesTestTags.QUERY),
              )
              if (!state.online) Note(stringResource(Res.string.add_places_offline))
              if (state.resolveFailed) Note(stringResource(Res.string.add_places_resolve_failed))
              SearchStatus(state, onRetrySearch)
              TextButton(onAddOne, Modifier.testTag(AddPlacesTestTags.DETAILS)) {
                Text(stringResource(Res.string.add_places_one_with_details))
              }
            }
          }
          if (present.size > 1) {
            item(key = "categories", span = { GridItemSpan(maxLineSpan) }) {
              CategoryFilterChips(present, filter, onSelect = { chosen = it })
            }
          }
          groups.forEach { (category, tiles) ->
            if (present.size > 1) {
              item(key = "heading-${category.name}", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    stringResource(category.label),
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
              }
            }
            items(tiles, key = { it.id }) { tile ->
              val pick = state.picks.find { it.tileId == tile.id }
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PlaceSquare(
                    size = tileSize,
                    name = tile.name,
                    detail =
                        pick?.let {
                          stringResource(
                              if (it.status == PickStatus.ADDED) Res.string.add_places_added_at
                              else Res.string.add_places_picked_at,
                              dayFormatter(it.day),
                              timeFormatter(it.time),
                          )
                        } ?: tile.detail,
                    photo = tile.photoUrl?.let { url -> { PlacePhoto(url) } },
                    modifier =
                        Modifier.testTag(AddPlacesTestTags.tile(tile.id))
                            .toggleable(
                                value = pick != null,
                                enabled = !state.saving && state.resolvingId == null,
                                role = Role.Checkbox,
                                onValueChange = { onToggle(tile) },
                            ),
                ) {
                  Tick(
                      ticked = pick != null,
                      busy = state.resolvingId == tile.id,
                      modifier = Modifier.align(Alignment.TopEnd),
                  )
                }
                if (pick != null && pick.status != PickStatus.ADDED) {
                  TextButton(
                      onClick = { onEditTime(pick) },
                      enabled = !state.saving,
                      modifier =
                          Modifier.heightIn(min = 48.dp).testTag(AddPlacesTestTags.time(tile.id)),
                  ) {
                    Text(
                        stringResource(
                            if (pick.status == PickStatus.FAILED) Res.string.add_places_not_added
                            else Res.string.add_places_change_time,
                            timeFormatter(pick.time),
                        ),
                        color =
                            if (pick.status == PickStatus.FAILED) MaterialTheme.colorScheme.error
                            else Color.Unspecified,
                    )
                  }
                }
              }
            }
          }
          if (state.tiles.any { it.photoUrl != null }) {
            item(key = "credit", span = { GridItemSpan(maxLineSpan) }) {
              Text(
                  stringResource(Res.string.activity_place_photo_credit),
                  style = MaterialTheme.typography.bodySmall,
              )
            }
          }
        }
        AddBar(state, onAdd)
      }
    }
  }
}

/** Only a suggestion's detail describes the place; a search result's is its address. */
private fun PlaceTile.category(): ActivityCategory =
    categorizeActivity(name, detail.takeIf { candidate == null })

@Composable
private fun BoxScope.PlacePhoto(url: String) {
  RemoteImage(url, contentDescription = null, modifier = Modifier.matchParentSize())
}

@Composable
private fun SearchStatus(state: AddPlacesUiState, onRetry: () -> Unit) {
  when (state.searchStatus) {
    AddSearchStatus.LOADING -> CircularProgressIndicator()
    AddSearchStatus.EMPTY -> Note(stringResource(Res.string.activity_place_empty))
    AddSearchStatus.ERROR -> {
      Note(stringResource(Res.string.activity_place_unavailable))
      TextButton(onRetry, Modifier.testTag(AddPlacesTestTags.RETRY_SEARCH)) {
        Text(stringResource(Res.string.activity_place_retry))
      }
    }
    AddSearchStatus.IDLE ->
        if (state.suggestionsLoading) {
          CircularProgressIndicator()
          Note(stringResource(Res.string.activity_place_popular_loading))
        }
    AddSearchStatus.RESULTS -> Unit
  }
}

@Composable
private fun Note(text: String) {
  Text(
      text,
      Modifier.semantics { liveRegion = LiveRegionMode.Polite },
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}

@Composable
private fun Tick(ticked: Boolean, busy: Boolean, modifier: Modifier) {
  Box(
      modifier
          .padding(8.dp)
          .size(28.dp)
          .clip(CircleShape)
          .background(if (ticked) MaterialTheme.colorScheme.primary else Color.White)
          .border(2.dp, Color.White, CircleShape),
      contentAlignment = Alignment.Center,
  ) {
    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
    else if (ticked) {
      // Decorative: the square itself says whether it is ticked.
      Icon(
          TripIcons.FilledCheck,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.size(18.dp),
      )
    }
  }
}

/** The button that adds every ticked place, kept in view under the grid. */
@Composable
private fun AddBar(state: AddPlacesUiState, onAdd: () -> Unit) {
  val count = state.pending.size
  Column(
      Modifier.fillMaxWidth().padding(horizontal = Spacing.screenPadding, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    if (state.addFailed) {
      Text(
          pluralStringResource(Res.plurals.add_places_failed, count, count),
          Modifier.semantics { liveRegion = LiveRegionMode.Polite },
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodyMedium,
      )
    }
    PrimaryButton(
        onClick = onAdd,
        enabled = count > 0 && !state.saving && state.resolvingId == null,
        modifier = Modifier.fillMaxWidth().testTag(AddPlacesTestTags.CONFIRM),
    ) {
      if (state.saving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
      Text(
          if (count == 0) stringResource(Res.string.add_places_none)
          else pluralStringResource(Res.plurals.add_places_add, count, count),
          Modifier.weight(1f),
          textAlign = TextAlign.Center,
      )
    }
  }
}

private val GAP = 10.dp
