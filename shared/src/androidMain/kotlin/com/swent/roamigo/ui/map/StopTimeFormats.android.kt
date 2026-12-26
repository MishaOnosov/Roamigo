// AI assistance was used for implementation support.
package com.swent.roamigo.ui.map

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.datetime.toJavaLocalDateTime

@Composable
actual fun rememberStopTimeFormats(): StopTimeFormats {
  val locale = LocalConfiguration.current.locales[0]
  val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
  return remember(locale, is24Hour) {
    fun formatter(skeleton: String, locale: Locale) =
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
    val day = formatter("EEEdMMM", locale)
    val time = formatter(if (is24Hour) "Hm" else "hm", locale)
    StopTimeFormats(
        day = { day.format(it.toJavaLocalDateTime()) },
        time = { time.format(it.toJavaLocalDateTime()) },
    )
  }
}
