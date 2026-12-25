// AI assistance was used for implementation support.
package com.swent.roamigo.shared

import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.city_amsterdam
import com.swent.roamigo.shared.resources.city_barcelona
import com.swent.roamigo.shared.resources.city_porto
import com.swent.roamigo.shared.resources.city_prague
import com.swent.roamigo.shared.resources.city_rome
import org.jetbrains.compose.resources.DrawableResource

/** A sample city, standing in for the live destination search. */
internal data class City(val name: String, val country: String, val photo: DrawableResource)

internal val SampleCities =
    listOf(
        City("Rome", "Italy", Res.drawable.city_rome),
        City("Prague", "Czechia", Res.drawable.city_prague),
        City("Porto", "Portugal", Res.drawable.city_porto),
        City("Barcelona", "Spain", Res.drawable.city_barcelona),
        City("Amsterdam", "Netherlands", Res.drawable.city_amsterdam),
    )

/** The cities whose name or country contains [query]; all of them for a blank query. */
internal fun List<City>.matching(query: String): List<City> {
  val wanted = query.trim()
  return filter {
    it.name.contains(wanted, ignoreCase = true) || it.country.contains(wanted, ignoreCase = true)
  }
}
