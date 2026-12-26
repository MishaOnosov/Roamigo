package com.swent.roamigo.model.place

/**
 * A well-known place of a destination, with the photo that goes with it and, when the source has
 * one, a line saying what it is.
 */
data class PopularPlace(
    val place: Place,
    val photo: PlacePhoto,
    val description: String? = null,
)

/** The best-known places of a city, to suggest before the user has typed anything. */
interface PopularPlaceRepository {
  /**
   * Up to [MAX_POPULAR_PLACES] places of [city], most visited first; empty when none are known or
   * the lookup fails. When [near] is known, places around it complete a list that the city alone
   * leaves short. [countryCode] only tells apart cities of one name (Paris, France and Paris,
   * Texas); the places carry none, since some lie across a border. It never throws, apart from
   * cancellation.
   */
  suspend fun popularPlaces(
      city: String,
      countryCode: String?,
      near: PlaceProximity? = null,
  ): List<PopularPlace>
}

/** The most places suggested for a city. */
const val MAX_POPULAR_PLACES = 10
