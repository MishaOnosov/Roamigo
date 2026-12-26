// AI assistance was used for implementation support.
package com.swent.roamigo.ui.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.swent.roamigo.model.time.DateFormatter
import com.swent.roamigo.model.time.DateStyle
import com.swent.roamigo.ui.social.currentScreenLocale
import com.swent.roamigo.ui.trip.bestDatePattern
import com.swent.roamigo.ui.trip.is24HourClock

@Composable
actual fun rememberStopTimeFormats(): StopTimeFormats {
  val locale = currentScreenLocale()
  val is24Hour = is24HourClock()
  return remember(locale, is24Hour) {
    val day = DateFormatter.ofPattern(bestDatePattern(locale, "EEEdMMM"), locale)
    val time =
        DateFormatter.ofPattern(bestDatePattern(locale, if (is24Hour) "Hm" else "hm"), locale)
    StopTimeFormats(day = { day.format(it) }, time = { time.format(it) })
  }
}
