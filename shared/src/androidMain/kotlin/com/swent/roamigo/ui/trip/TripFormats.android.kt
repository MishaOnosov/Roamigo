// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.swent.roamigo.model.time.DateLocale

actual fun bestDatePattern(locale: DateLocale, skeleton: String): String =
    DateFormat.getBestDateTimePattern(locale, skeleton)

@Composable actual fun is24HourClock(): Boolean = DateFormat.is24HourFormat(LocalContext.current)
