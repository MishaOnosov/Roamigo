// AI assistance was used for implementation support.
package com.swent.roamigo.ui.map

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalDateTime

/** How a stop's day, such as "Tue, Oct 13", and its time of day are written on this device. */
class StopTimeFormats(
    val day: (LocalDateTime) -> String,
    val time: (LocalDateTime) -> String,
)

/** The day follows the locale, and the time follows the device's 12 or 24 hour clock. */
@Composable expect fun rememberStopTimeFormats(): StopTimeFormats
