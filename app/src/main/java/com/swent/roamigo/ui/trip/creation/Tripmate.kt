// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import androidx.lifecycle.SavedStateHandle
import com.swent.roamigo.model.trip.MAX_GROUP_TRAVELER_COUNT

/** A friend the user wants on the trip; [name] is kept so they can be named while offline. */
data class Tripmate(val userId: String, val name: String, val photoUrl: String? = null)

/** The most friends a trip has room for next to its organizer. */
internal const val MAX_TRIPMATES = MAX_GROUP_TRAVELER_COUNT - 1

internal const val TRIPMATE_IDS_KEY = "draft_tripmate_ids"
internal const val TRIPMATE_NAMES_KEY = "draft_tripmate_names"

/** Saves [tripmates] so they survive process death. */
internal fun SavedStateHandle.saveTripmates(tripmates: List<Tripmate>) {
  this[TRIPMATE_IDS_KEY] = ArrayList(tripmates.map { it.userId })
  this[TRIPMATE_NAMES_KEY] = ArrayList(tripmates.map { it.name })
}

/**
 * Reads back the friends saved by [saveTripmates]. Drafts saved before friends could be chosen have
 * none, and unusable values count as none: they must not cost the user the rest of the draft.
 */
internal fun SavedStateHandle.readTripmates(): List<Tripmate> {
  val ids = strings(TRIPMATE_IDS_KEY)
  val names = strings(TRIPMATE_NAMES_KEY)
  if (ids.size != names.size) return emptyList()
  return ids.zip(names) { id, name -> Tripmate(id, name) }
      .filter { it.userId.isNotBlank() && it.name.isNotBlank() }
      .distinctBy { it.userId }
      .take(MAX_TRIPMATES)
}

private fun SavedStateHandle.strings(key: String): List<String> =
    (get<Any?>(key) as? List<*>).orEmpty().map { it as? String ?: "" }
