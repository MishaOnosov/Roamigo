// AI assistance was used for implementation support.
package com.swent.roamigo.ui.heatmap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.heatmap_country_count
import com.swent.roamigo.shared.resources.heatmap_empty
import com.swent.roamigo.shared.resources.heatmap_load_error
import com.swent.roamigo.shared.resources.heatmap_loading
import com.swent.roamigo.shared.resources.heatmap_title
import com.swent.roamigo.shared.resources.heatmap_trip_count
import com.swent.roamigo.shared.resources.ic_social_arrow_back
import com.swent.roamigo.shared.resources.ic_social_place
import com.swent.roamigo.shared.resources.social_trip_history_back
import com.swent.roamigo.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** Shows the countries the user has visited on a world map, with the number of completed trips. */
@Composable
fun ExploredWorldScreen(
    uiState: TravelHeatmapUiState,
    completedTripCount: Int?,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val counts = (uiState as? TravelHeatmapUiState.Success)?.visitCounts.orEmpty()

  val countries =
      counts.entries.sortedWith(
          compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { countryName(it.key) }
      )

  Scaffold(
      modifier = modifier.testTag(HeatmapTestTags.heatmap_screen),
  ) { padding ->
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding =
            PaddingValues(
                horizontal = Spacing.screenPadding,
                vertical = Spacing.large,
            ),
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
    ) {
      item {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
              onClick = onBackClick,
              modifier = Modifier.testTag(HeatmapTestTags.heatmap_back),
          ) {
            Icon(
                vectorResource(Res.drawable.ic_social_arrow_back),
                contentDescription = stringResource(Res.string.social_trip_history_back),
            )
          }

          Column {
            Text(
                text = stringResource(Res.string.heatmap_title),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )

            if (completedTripCount != null && uiState is TravelHeatmapUiState.Success) {
              Text(
                  text =
                      pluralStringResource(
                          Res.plurals.heatmap_country_count,
                          countries.size,
                          countries.size,
                      ) +
                          ", " +
                          pluralStringResource(
                              Res.plurals.heatmap_trip_count,
                              completedTripCount,
                              completedTripCount,
                          ),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
        }
      }

      item {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          DottedWorldMap(visitCounts = counts, modifier = Modifier.padding(Spacing.large))
        }
      }

      when (uiState) {
        TravelHeatmapUiState.Loading -> {
          item {
            Text(
                text = stringResource(Res.string.heatmap_loading),
                modifier = Modifier.testTag(HeatmapTestTags.heatmap_loading),
            )
          }
        }

        TravelHeatmapUiState.Error -> {
          item {
            Text(
                text = stringResource(Res.string.heatmap_load_error),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag(HeatmapTestTags.heatmap_error),
            )
          }
        }

        is TravelHeatmapUiState.Success -> {
          if (countries.isEmpty()) {
            item {
              Text(
                  text = stringResource(Res.string.heatmap_empty),
                  modifier = Modifier.testTag(HeatmapTestTags.heatmap_empty),
              )
            }
          } else {
            items(
                items = countries,
                key = { it.key },
            ) { entry ->
              CountryVisitRow(
                  code = entry.key,
                  visits = entry.value,
              )
            }
          }
        }
      }
    }
  }
}

/**
 * The name of the country with the ISO [code], in the user's language, or the code itself when it
 * is not valid.
 */
fun countryName(code: String): String {
  if (code.length != 2 || !code.all { it in 'A'..'Z' }) return code

  return runCatching { englishCountryName(code)?.takeIf { it.isNotBlank() } ?: code }
      .getOrDefault(code)
}

@Composable
private fun CountryVisitRow(
    code: String,
    visits: Int,
) {
  Surface(
      modifier = Modifier.fillMaxWidth().testTag(HeatmapTestTags.heatmap_country_prefix + code),
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
      Icon(
          imageVector = vectorResource(Res.drawable.ic_social_place),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurface,
      )

      Text(
          text = countryName(code),
          modifier = Modifier.weight(1f),
          style = MaterialTheme.typography.titleSmall,
      )

      Surface(
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.surface,
      ) {
        Text(
            text =
                pluralStringResource(
                    Res.plurals.heatmap_trip_count,
                    visits,
                    visits,
                ),
            modifier =
                Modifier.padding(
                    horizontal = 8.dp,
                    vertical = 3.dp,
                ),
            style = MaterialTheme.typography.labelSmall,
        )
      }
    }
  }
}
