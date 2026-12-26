// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.swent.roamigo.model.time.DateFormatter
import com.swent.roamigo.model.time.DateLocale
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** The pattern [locale] writes the fields of [skeleton] with, such as "EEEdMMM". */
expect fun bestDatePattern(locale: DateLocale, skeleton: String): String

/** Whether the device shows the 24-hour clock, which the locale alone does not decide. */
@Composable expect fun is24HourClock(): Boolean

/** This date in the pattern the [locale] writes the [skeleton] with. */
fun LocalDate.formattedWith(skeleton: String, locale: DateLocale): String =
    DateFormatter.ofPattern(bestDatePattern(locale, skeleton), locale).format(this)

/**
 * Formats a time like the time picker shows it: the system 12/24-hour setting decides the clock, so
 * a time reads the same wherever the app shows it.
 */
@Composable
fun rememberTripTimeFormatter(): (LocalTime) -> String {
  val locale = currentDateLocale()
  val is24Hour = is24HourClock()
  return remember(locale, is24Hour) {
    val formatter =
        DateFormatter.ofPattern(bestDatePattern(locale, if (is24Hour) "Hm" else "hm"), locale)
    ({ time: LocalTime -> formatter.format(time) })
  }
}

/** Formats a short day, such as "Tue, Oct 13", in the order and punctuation of the locale. */
@Composable
fun rememberTripDayFormatter(): (LocalDate) -> String {
  val locale = currentDateLocale()
  return remember(locale) {
    val formatter = DateFormatter.ofPattern(bestDatePattern(locale, "EEEdMMM"), locale)
    ({ date: LocalDate -> formatter.format(date) })
  }
}
