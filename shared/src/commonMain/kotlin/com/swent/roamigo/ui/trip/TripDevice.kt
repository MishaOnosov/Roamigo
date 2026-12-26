// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.runtime.Composable
import kotlin.time.Instant

/** The size of the window the screen is drawn in, in dp. */
data class TripScreenSize(val widthDp: Int, val heightDp: Int, val landscape: Boolean)

@Composable expect fun currentScreenSize(): TripScreenSize

/** The time of day of [instant], as the device settings write it. */
@Composable expect fun deviceTimeText(instant: Instant): String

/** The date of [instant], as the device settings write it. */
@Composable expect fun deviceDateText(instant: Instant): String
