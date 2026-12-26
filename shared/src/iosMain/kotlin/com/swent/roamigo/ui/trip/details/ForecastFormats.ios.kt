// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.details

import com.swent.roamigo.model.time.DateLocale
import kotlin.time.Instant
import platform.Foundation.NSListFormatter
import platform.Foundation.NSRelativeDateTimeFormatter
import platform.Foundation.NSString
import platform.Foundation.uppercaseStringWithLocale

actual fun localizedList(items: List<String>, locale: DateLocale): String? =
    NSListFormatter().also { it.locale = locale.platform }.stringFromItems(items)

actual fun timeAgo(then: Instant, now: Instant): String =
    NSRelativeDateTimeFormatter()
        .localizedStringFromTimeInterval(-(now - then).inWholeSeconds.toDouble())

@Suppress("CAST_NEVER_SUCCEEDS")
actual fun String.uppercaseIn(locale: DateLocale): String =
    (this as NSString).uppercaseStringWithLocale(locale.platform)
