// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.details

import com.swent.roamigo.model.time.DateLocale
import kotlin.time.Instant

/** [items] joined the way [locale] writes a list, or null where the platform cannot. */
expect fun localizedList(items: List<String>, locale: DateLocale): String?

/** How long before [now] the moment [then] was, such as "5 minutes ago". */
expect fun timeAgo(then: Instant, now: Instant): String

/** This text in capitals, by the rules of [locale]. */
expect fun String.uppercaseIn(locale: DateLocale): String
