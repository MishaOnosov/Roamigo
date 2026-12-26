// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Date
import kotlin.time.Instant

@Composable
actual fun currentScreenSize(): TripScreenSize {
  val configuration = LocalConfiguration.current
  return TripScreenSize(
      configuration.screenWidthDp,
      configuration.screenHeightDp,
      configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
  )
}

@Composable
actual fun deviceTimeText(instant: Instant): String =
    DateFormat.getTimeFormat(LocalContext.current).format(Date(instant.toEpochMilliseconds()))

@Composable
actual fun deviceDateText(instant: Instant): String =
    DateFormat.getMediumDateFormat(LocalContext.current).format(Date(instant.toEpochMilliseconds()))
