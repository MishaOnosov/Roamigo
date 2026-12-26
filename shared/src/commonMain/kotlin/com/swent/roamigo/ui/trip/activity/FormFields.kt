// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
