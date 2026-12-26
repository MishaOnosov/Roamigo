// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.details

import android.icu.text.ListFormatter
import android.os.Build
import android.text.format.DateUtils
import com.swent.roamigo.model.time.DateLocale
import kotlin.time.Instant

// Older phones have no list formatter.
actual fun localizedList(items: List<String>, locale: DateLocale): String? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      ListFormatter.getInstance(locale).format(items)
    } else null

actual fun timeAgo(then: Instant, now: Instant): String =
    DateUtils.getRelativeTimeSpanString(
            then.toEpochMilliseconds(),
            now.toEpochMilliseconds(),
            DateUtils.MINUTE_IN_MILLIS,
        )
        .toString()

actual fun String.uppercaseIn(locale: DateLocale): String = uppercase(locale)
