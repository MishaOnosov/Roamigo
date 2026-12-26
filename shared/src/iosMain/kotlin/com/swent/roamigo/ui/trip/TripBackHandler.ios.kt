// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler

/** Swiping from the edge is "back" on iOS, and must not skip a discard question. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun TripBackHandler(enabled: Boolean, onBack: () -> Unit) = BackHandler(enabled, onBack)
