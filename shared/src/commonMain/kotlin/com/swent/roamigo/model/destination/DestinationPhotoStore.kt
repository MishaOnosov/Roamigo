// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.model.destination

/** A photo found for a destination and when it was saved, to know when to look it up again. */
data class CachedDestinationPhoto(val photo: DestinationPhoto, val savedAtMillis: Long)

/** A city search result and when it was saved. */
data class CachedSearch(val destinations: List<Destination>, val savedAtMillis: Long)

/** Keeps found photos between runs of the app. Reads and writes must be safe on any thread. */
interface DestinationPhotoStore {
  /** The photo saved for [destinationId], or null when there is none or it cannot be read. */
  suspend fun read(destinationId: String): CachedDestinationPhoto?

  /** Saves [photo] for [destinationId]. Failing to save is not an error: it is only a cache. */
  suspend fun write(destinationId: String, photo: CachedDestinationPhoto)

  /**
   * The search saved for the normalized [query], or null when there is none or it is unreadable.
   */
  suspend fun readSearch(query: String): CachedSearch?

  /** Saves [search] for the normalized [query]. Failing to save is not an error. */
  suspend fun writeSearch(query: String, search: CachedSearch)

  /**
   * Removes the saved searches older than [savedBeforeMillis], so they do not pile up. Failing to
   * remove them is not an error.
   */
  suspend fun deleteSearchesSavedBefore(savedBeforeMillis: Long)
}
