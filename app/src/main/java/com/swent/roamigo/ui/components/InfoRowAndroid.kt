// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource

/** [InfoRow] with its icon taken from Android drawable resources. */
@Composable
fun InfoRow(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    action: (@Composable () -> Unit)? = null,
) {
  InfoRow(painterResource(icon), title, subtitle, modifier, containerColor, action)
}
