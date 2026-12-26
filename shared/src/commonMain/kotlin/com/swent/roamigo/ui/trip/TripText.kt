// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.runtime.Composable
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.destination_popular_title
import com.swent.roamigo.shared.resources.destination_search_error
import com.swent.roamigo.shared.resources.destination_search_not_configured
import com.swent.roamigo.shared.resources.destination_search_results
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A string of the shared resources, held by UI state and passed between screens. The resource class
 * is internal to this module, so the Android app and its tests name texts through [TripTexts].
 */
class TripText internal constructor(internal val resource: StringResource) {
  val key: String
    get() = resource.key

  override fun equals(other: Any?): Boolean = other is TripText && other.resource == resource

  override fun hashCode(): Int = resource.hashCode()

  override fun toString(): String = "TripText(${resource.key})"
}

/** The texts that code outside this module passes to shared screens or compares. */
object TripTexts {
  val destinationPopularTitle = TripText(Res.string.destination_popular_title)
  val destinationSearchResults = TripText(Res.string.destination_search_results)
  val destinationSearchError = TripText(Res.string.destination_search_error)
  val destinationSearchNotConfigured = TripText(Res.string.destination_search_not_configured)
}

/** The localised [text]. */
@Composable fun stringResource(text: TripText): String = stringResource(text.resource)
