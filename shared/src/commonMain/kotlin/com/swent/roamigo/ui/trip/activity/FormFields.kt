// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.activity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swent.roamigo.ui.theme.Spacing

private val FIELD_MIN_HEIGHT = 48.dp

private val FIELD_HORIZONTAL_PADDING = 14.dp

private val FIELD_ICON_SIZE = 18.dp

private val FIELD_BORDER_WIDTH = 1.dp

private const val DESCRIPTION_MIN_LINES = 3

/** Colours of a filled form field: a subtle fill with the default border, as in Figma. */
@Composable
fun formFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    )

@Composable
fun LabeledField(
    label: String,
    error: String?,
    modifier: Modifier = Modifier,
    announceLabel: Boolean = false,
    field: @Composable () -> Unit,
) {
  Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        fontSize = 13.sp,
        color = MaterialTheme.colorScheme.primary,
        // Unless announced here, the field itself carries the label for accessibility services.
        modifier = if (announceLabel) Modifier else Modifier.clearAndSetSemantics {},
    )
    field()
    error?.let { ErrorText(it) }
  }
}

@Composable
fun ErrorText(text: String, modifier: Modifier = Modifier) {
  Text(
      text,
      color = MaterialTheme.colorScheme.error,
      style = MaterialTheme.typography.bodyMedium,
      modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
  )
}

/** Renders a labeled form input and its optional inline validation message. */
@Composable
fun FormTextField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    error: String?,
    enabled: Boolean,
    tag: String,
    singleLine: Boolean = true,
) {
  // A content description would replace the typed text for TalkBack, so the label is read on its
  // own just before the field.
  LabeledField(label, error, announceLabel = true) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder) },
        isError = error != null,
        enabled = enabled,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else DESCRIPTION_MIN_LINES,
        shape = MaterialTheme.shapes.small,
        colors = formFieldColors(),
        modifier = Modifier.fillMaxWidth().heightIn(min = FIELD_MIN_HEIGHT).testTag(tag),
    )
  }
}

/** Renders a labeled picker launcher, with an optional trailing action such as clearing a value. */
@Composable
fun PickerField(
    label: String,
    value: String,
    icon: ImageVector?,
    onClick: () -> Unit,
    enabled: Boolean,
    tag: String,
    isPlaceholder: Boolean = false,
    error: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
  val colors = MaterialTheme.colorScheme
  LabeledField(label, error) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        color = colors.surfaceVariant,
        border =
            BorderStroke(
                FIELD_BORDER_WIDTH,
                if (error != null) colors.error else colors.outlineVariant,
            ),
        modifier =
            Modifier.fillMaxWidth().heightIn(min = FIELD_MIN_HEIGHT).testTag(tag).semantics {
              contentDescription = label
              // Read after the label, as the card's description replaces the text it shows.
              stateDescription = value
            },
    ) {
      Row(
          Modifier.heightIn(min = FIELD_MIN_HEIGHT)
              .padding(start = FIELD_HORIZONTAL_PADDING, end = FIELD_HORIZONTAL_PADDING),
          horizontalArrangement = Arrangement.spacedBy(Spacing.small),
          verticalAlignment = Alignment.CenterVertically,
      ) {
        icon?.let {
          Icon(
              it,
              contentDescription = null,
              tint = colors.onSurfaceVariant,
              modifier = Modifier.size(FIELD_ICON_SIZE),
          )
        }
        Text(
            value,
            color = if (isPlaceholder) colors.onSurfaceVariant else colors.onSurface,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
      }
    }
  }
}
