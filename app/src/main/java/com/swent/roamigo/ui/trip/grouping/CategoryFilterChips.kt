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
import androidx.compose.ui.res.stringResource
import com.swent.roamigo.R
import com.swent.roamigo.model.place.ActivityCategory
import com.swent.roamigo.ui.theme.Spacing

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
                stringResource(category?.labelRes ?: R.string.category_all),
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
