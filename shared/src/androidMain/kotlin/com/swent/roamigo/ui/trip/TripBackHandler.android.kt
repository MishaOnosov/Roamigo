// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

@Composable
actual fun TripBackHandler(enabled: Boolean, onBack: () -> Unit) {
  BackHandler(enabled, onBack)
}
