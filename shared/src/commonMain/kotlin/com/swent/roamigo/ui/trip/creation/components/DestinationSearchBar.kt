// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trip.creation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.destination_search_clear
import com.swent.roamigo.shared.resources.destination_search_description
import com.swent.roamigo.shared.resources.destination_search_hint
import com.swent.roamigo.ui.trip.TripIcons
import org.jetbrains.compose.resources.stringResource

/** Test tags of the destination search bar. */
object DestinationSearchBarTestTags {
  const val SEARCH_FIELD = "destination_search_field"
  const val CLEAR = "destination_search_clear"
}

/** The field in which the user types the destination to search, with a button that empties it. */
@Composable
fun DestinationSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    enabled: Boolean = true,
    focusRequester: FocusRequester = remember { FocusRequester() },
    shape: Shape = MaterialTheme.shapes.extraSmall,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    minHeight: Dp = 48.dp,
    trailing: (@Composable () -> Unit)? = null,
) {
  val colors = MaterialTheme.colorScheme
  val keyboard = LocalSoftwareKeyboardController.current
  val searchDescription = stringResource(Res.string.destination_search_description)
  Row(
      modifier =
          Modifier.fillMaxWidth()
              .heightIn(min = minHeight)
              .background(containerColor, shape)
              .padding(start = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
        TripIcons.OutlinedSearch,
        contentDescription = null,
        tint = colors.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
    )
    Spacer(Modifier.width(10.dp))
    Box(Modifier.weight(1f).padding(end = 14.dp)) {
      if (query.isEmpty()) {
        Text(
            stringResource(Res.string.destination_search_hint),
            color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
      }
      BasicTextField(
          value = query,
          onValueChange = onQueryChange,
          enabled = enabled,
          modifier =
              Modifier.fillMaxWidth().focusRequester(focusRequester).semantics {
                contentDescription = searchDescription
                testTag = DestinationSearchBarTestTags.SEARCH_FIELD
              },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          // Results load while typing, so the key only makes room for them.
          keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
          textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onBackground),
          cursorBrush = SolidColor(colors.primary),
      )
    }
    if (query.isNotEmpty()) {
      IconButton(
          onClick = { onQueryChange("") },
          enabled = enabled,
          modifier = Modifier.semantics { testTag = DestinationSearchBarTestTags.CLEAR },
      ) {
        Icon(
            TripIcons.OutlinedClose,
            contentDescription = stringResource(Res.string.destination_search_clear),
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
      }
    }
    trailing?.invoke()
  }
}
