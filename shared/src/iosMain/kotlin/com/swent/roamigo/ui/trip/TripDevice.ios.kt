// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import kotlin.time.Instant
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.dateWithTimeIntervalSince1970

@Composable
actual fun currentScreenSize(): TripScreenSize {
  val size = LocalWindowInfo.current.containerDpSize
  return TripScreenSize(
      size.width.value.toInt(),
      size.height.value.toInt(),
      size.width > size.height,
  )
}

private fun Instant.toNSDate(): NSDate =
    NSDate.dateWithTimeIntervalSince1970(toEpochMilliseconds() / 1000.0)

@Composable
actual fun deviceTimeText(instant: Instant): String =
    NSDateFormatter()
        .also {
          it.dateStyle = NSDateFormatterNoStyle
          it.timeStyle = NSDateFormatterShortStyle
        }
        .stringFromDate(instant.toNSDate())

@Composable
actual fun deviceDateText(instant: Instant): String =
    NSDateFormatter()
        .also {
          it.dateStyle = NSDateFormatterMediumStyle
          it.timeStyle = NSDateFormatterNoStyle
        }
        .stringFromDate(instant.toNSDate())
