package com.swent.roamigo.model.place

/** A photo of a place, and the page that shows who took it and under which license. */
data class PlacePhoto(val imageUrl: String, val sourceUrl: String)

/** Finds a photo for the place of an activity. */
interface PlacePhotoRepository {
  /**
   * The photo of the place at [latitude], [longitude] called [placeName] (the activity is called
   * [activityName]), or `null` when none matches with confidence or the lookup fails. It never
   * throws, apart from cancellation.
   */
  suspend fun findPhoto(
      placeName: String,
      activityName: String,
      latitude: Double,
      longitude: Double,
  ): PlacePhoto?

  /**
   * The photo of each of [placeNames], in order, which are the results of searching [query] around
   * [latitude], [longitude]; `null` for those without a confident match. It never throws, apart
   * from cancellation.
   */
  suspend fun findPhotos(
      query: String,
      latitude: Double,
      longitude: Double,
      placeNames: List<String>,
  ): List<PlacePhoto?>
}
