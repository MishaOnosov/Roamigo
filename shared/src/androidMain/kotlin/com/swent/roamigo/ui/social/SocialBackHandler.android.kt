// AI assistance was used for implementation support.
package com.swent.roamigo.ui.social

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

@Composable
actual fun SocialBackHandler(enabled: Boolean, onBack: () -> Unit) {
  BackHandler(enabled = enabled, onBack = onBack)
}
