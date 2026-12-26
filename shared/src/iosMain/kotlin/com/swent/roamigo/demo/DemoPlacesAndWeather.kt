// AI assistance was used for implementation support.
// Sample data for the iOS app until it talks to Firebase. Nothing is stored or sent, and the
// Android app never uses it.
package com.swent.roamigo.demo

import com.swent.roamigo.model.destination.Destination
import com.swent.roamigo.model.destination.DestinationKind
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.destination.DestinationRepository
import com.swent.roamigo.model.destination.MAX_DESTINATION_RESULTS
import com.swent.roamigo.model.weather.DailyForecast
import com.swent.roamigo.model.weather.Forecast
import com.swent.roamigo.model.weather.WeatherCondition
import com.swent.roamigo.model.weather.WeatherRepository
import com.swent.roamigo.shared.resources.Res
import kotlin.time.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.ExperimentalResourceApi

/** The same made-up sunny forecast anywhere. */
class DemoWeatherRepository : WeatherRepository {
  override suspend fun forecast(
      latitude: Double,
      longitude: Double,
      from: LocalDate,
      to: LocalDate,
  ): Forecast {
    val days =
        (0..from.daysUntil(to)).map {
          DailyForecast(from.plus(it, DateTimeUnit.DAY), WeatherCondition.SUNNY, 21, 13, 10)
        }
    return Forecast(days, Clock.System.now())
  }
}

private class SampleCity(val destination: Destination, val file: String)

private fun city(id: Int, name: String, country: String, code: String, lat: Double, lon: Double) =
    SampleCity(
        Destination("demo:$id", DestinationKind.CITY, name, country, code, lat, lon, id),
        "city_${name.lowercase()}.jpg",
    )

private val SampleDestinations =
    listOf(
        city(1, "Lisbon", "Portugal", "PT", 38.7223, -9.1393),
        city(2, "Porto", "Portugal", "PT", 41.1579, -8.6291),
        city(3, "Barcelona", "Spain", "ES", 41.3874, 2.1686),
        city(4, "Prague", "Czechia", "CZ", 50.0755, 14.4378),
        city(5, "Rome", "Italy", "IT", 41.9028, 12.4964),
        city(6, "Amsterdam", "Netherlands", "NL", 52.3676, 4.9041),
    )

/** The sample cities of the app, with the photos it ships. */
class DemoDestinationRepository : DestinationRepository {
  override suspend fun searchDestinations(query: String): List<Destination> =
      SampleDestinations.map { it.destination }
          .filter { it.name.contains(query.trim(), ignoreCase = true) }
          .take(MAX_DESTINATION_RESULTS)

  @OptIn(ExperimentalResourceApi::class)
  override suspend fun findPhoto(destination: Destination): DestinationPhoto? =
      SampleDestinations.firstOrNull { it.destination.stableId == destination.stableId }
          ?.let {
            DestinationPhoto(
                imageUrl = Res.getUri("drawable/${it.file}"),
                creator = null,
                sourceUrl = "https://example.com/demo",
                license = "Sample photo",
                licenseUrl = null,
            )
          }
}
