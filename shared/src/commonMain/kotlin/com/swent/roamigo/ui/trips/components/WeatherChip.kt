// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.trips.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.time.DateFormatter
import com.swent.roamigo.model.time.DateLocale
import com.swent.roamigo.model.weather.WeatherCondition
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.home_ic_weather_cloudy
import com.swent.roamigo.shared.resources.home_ic_weather_partly_cloudy
import com.swent.roamigo.shared.resources.home_ic_weather_rain
import com.swent.roamigo.shared.resources.home_ic_weather_snow
import com.swent.roamigo.shared.resources.home_ic_weather_sunny
import com.swent.roamigo.shared.resources.home_weather_chip_description
import com.swent.roamigo.shared.resources.home_weather_chip_today
import com.swent.roamigo.shared.resources.home_weather_condition_cloudy
import com.swent.roamigo.shared.resources.home_weather_condition_partly_cloudy
import com.swent.roamigo.shared.resources.home_weather_condition_rain
import com.swent.roamigo.shared.resources.home_weather_condition_snow
import com.swent.roamigo.shared.resources.home_weather_condition_sunny
import com.swent.roamigo.shared.resources.home_weather_degrees
import com.swent.roamigo.ui.trips.WeatherChipUiModel
import com.swent.roamigo.ui.trips.homeDatePattern
import com.swent.roamigo.ui.trips.homeDisplayLocale
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** One day's weather on the main trip card: its icon, the day it is for, and the high. */
@Composable
internal fun WeatherChip(weather: WeatherChipUiModel, modifier: Modifier = Modifier) {
  val locale = homeDisplayLocale()
  val today = stringResource(Res.string.home_weather_chip_today)
  val shortDay = if (weather.isToday) today else weather.date.written("EEE", locale)
  val fullDay = if (weather.isToday) today else weather.date.written("EEEE", locale)
  val description =
      pluralStringResource(
          Res.plurals.home_weather_chip_description,
          weather.highCelsius,
          fullDay,
          stringResource(weather.condition.label),
          weather.highCelsius,
      )
  // Not a Surface: that would swallow the taps meant for the card, which opens the trip.
  Box(
      modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
  ) {
    // One announcement for the whole chip, so a screen reader does not read its parts one by one.
    Row(
        Modifier.padding(start = 8.dp, end = 12.dp, top = 5.dp, bottom = 5.dp)
            .clearAndSetSemantics {
              contentDescription = description
              testTag = C.Tag.weather_chip
            },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
          painterResource(weather.condition.icon),
          contentDescription = null,
          Modifier.size(20.dp),
          tint = Color.Unspecified,
      )
      Text(
          shortDay,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
          stringResource(Res.string.home_weather_degrees, weather.highCelsius),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

private fun LocalDate.written(skeleton: String, locale: DateLocale): String =
    DateFormatter.ofPattern(homeDatePattern(skeleton, locale), locale).format(this)

private val WeatherCondition.icon: DrawableResource
  get() =
      when (this) {
        WeatherCondition.SUNNY -> Res.drawable.home_ic_weather_sunny
        WeatherCondition.PARTLY_CLOUDY -> Res.drawable.home_ic_weather_partly_cloudy
        WeatherCondition.CLOUDY -> Res.drawable.home_ic_weather_cloudy
        WeatherCondition.RAIN -> Res.drawable.home_ic_weather_rain
        WeatherCondition.SNOW -> Res.drawable.home_ic_weather_snow
      }

/** The word for the condition, so that no icon has to be decoded. */
private val WeatherCondition.label: StringResource
  get() =
      when (this) {
        WeatherCondition.SUNNY -> Res.string.home_weather_condition_sunny
        WeatherCondition.PARTLY_CLOUDY -> Res.string.home_weather_condition_partly_cloudy
        WeatherCondition.CLOUDY -> Res.string.home_weather_condition_cloudy
        WeatherCondition.RAIN -> Res.string.home_weather_condition_rain
        WeatherCondition.SNOW -> Res.string.home_weather_condition_snow
      }
