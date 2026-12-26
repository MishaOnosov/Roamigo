// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.runtime.Composable

/** Handles the system back action on Android. iOS has none: screens offer their own back button. */
@Composable expect fun TripBackHandler(enabled: Boolean = true, onBack: () -> Unit)
