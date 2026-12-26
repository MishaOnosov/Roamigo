// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.runtime.Composable
import com.swent.roamigo.model.time.DateLocale
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale

actual fun bestDatePattern(locale: DateLocale, skeleton: String): String =
    NSDateFormatter.dateFormatFromTemplate(skeleton, 0u, locale.platform) ?: skeleton

// The "j" template is the hour as the device settings write it: with "a" only on a 12-hour clock.
@Composable
actual fun is24HourClock(): Boolean =
    NSDateFormatter.dateFormatFromTemplate("j", 0u, NSLocale.currentLocale)?.contains('a') != true
