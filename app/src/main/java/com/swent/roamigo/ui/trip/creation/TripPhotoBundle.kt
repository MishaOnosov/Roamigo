// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import android.os.Bundle
import com.swent.roamigo.model.destination.DestinationPhoto

/** The photo as the trip-ready screen keeps it in its saved state. */
internal fun DestinationPhoto.toBundle(): Bundle =
    Bundle().apply {
      putString("url", imageUrl)
      putString("creator", creator)
      putString("source", sourceUrl)
      putString("license", license)
      putString("licenseUrl", licenseUrl)
      putString("title", title)
      putString("credit", credit)
    }

/** The photo saved by [toBundle]. */
internal fun Bundle.toDestinationPhoto(): DestinationPhoto =
    DestinationPhoto(
        imageUrl = getString("url").orEmpty(),
        creator = getString("creator"),
        sourceUrl = getString("source").orEmpty(),
        license = getString("license").orEmpty(),
        licenseUrl = getString("licenseUrl"),
        title = getString("title"),
        credit = getString("credit"),
    )
