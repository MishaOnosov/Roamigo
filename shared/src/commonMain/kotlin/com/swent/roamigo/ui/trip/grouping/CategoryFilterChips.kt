// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.grouping

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.swent.roamigo.model.place.ActivityCategory
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.category_all
import com.swent.roamigo.shared.resources.category_food_and_drink
import com.swent.roamigo.shared.resources.category_museums
import com.swent.roamigo.shared.resources.category_nightlife
import com.swent.roamigo.shared.resources.category_other
import com.swent.roamigo.shared.resources.category_parks_and_nature
import com.swent.roamigo.shared.resources.category_shopping
import com.swent.roamigo.shared.resources.category_sights
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.TripText
import com.swent.roamigo.ui.trip.stringResource
import org.jetbrains.compose.resources.stringResource

/**
 * One row of chips, "All" then each of [categories], that scrolls sideways. [selected] is `null`
 * for "All".
 */
@Composable
fun CategoryFilterChips(
    categories: List<ActivityCategory>,
    selected: ActivityCategory?,
    onSelect: (ActivityCategory?) -> Unit,
    modifier: Modifier = Modifier,
) {
  Row(
      modifier
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = Spacing.screenPadding)
          .selectableGroup(),
      horizontalArrangement = Arrangement.spacedBy(Spacing.small),
  ) {
    for (category in listOf(null) + categories) {
      FilterChip(
          selected = category == selected,
          onClick = { onSelect(category) },
          label = {
            Text(
                category?.let { stringResource(it.label) }
                    ?: stringResource(Res.string.category_all),
                style = MaterialTheme.typography.labelLarge,
            )
          },
          shape = CircleShape,
          border = null,
          colors =
              FilterChipDefaults.filterChipColors(
                  containerColor = MaterialTheme.colorScheme.surfaceVariant,
                  labelColor = MaterialTheme.colorScheme.onSurface,
                  selectedContainerColor = MaterialTheme.colorScheme.primary,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
              ),
      )
    }
  }
}

/** The name of this category, for chips and section headings. */
val ActivityCategory.label: TripText
  get() =
      TripText(
          when (this) {
            ActivityCategory.SIGHTS -> Res.string.category_sights
            ActivityCategory.MUSEUMS -> Res.string.category_museums
            ActivityCategory.FOOD_AND_DRINK -> Res.string.category_food_and_drink
            ActivityCategory.NIGHTLIFE -> Res.string.category_nightlife
            ActivityCategory.PARKS_AND_NATURE -> Res.string.category_parks_and_nature
            ActivityCategory.SHOPPING -> Res.string.category_shopping
            ActivityCategory.OTHER -> Res.string.category_other
          }
      )
