// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.trip.details

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.time.DateLocale
import com.swent.roamigo.model.weather.DailyForecast
import com.swent.roamigo.model.weather.ForecastWindow
import com.swent.roamigo.model.weather.WeatherCondition
import com.swent.roamigo.model.weather.WeatherRepository
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.ic_trip_weather_cloudy
import com.swent.roamigo.shared.resources.ic_trip_weather_drop
import com.swent.roamigo.shared.resources.ic_trip_weather_partly_cloudy
import com.swent.roamigo.shared.resources.ic_trip_weather_rain
import com.swent.roamigo.shared.resources.ic_trip_weather_snow
import com.swent.roamigo.shared.resources.ic_trip_weather_sunny
import com.swent.roamigo.shared.resources.weather_busy_body
import com.swent.roamigo.shared.resources.weather_busy_title
import com.swent.roamigo.shared.resources.weather_condition_cloudy
import com.swent.roamigo.shared.resources.weather_condition_partly_cloudy
import com.swent.roamigo.shared.resources.weather_condition_rain
import com.swent.roamigo.shared.resources.weather_condition_snow
import com.swent.roamigo.shared.resources.weather_condition_sunny
import com.swent.roamigo.shared.resources.weather_degrees
import com.swent.roamigo.shared.resources.weather_failed_body
import com.swent.roamigo.shared.resources.weather_failed_title
import com.swent.roamigo.shared.resources.weather_high_low_description
import com.swent.roamigo.shared.resources.weather_just_now
import com.swent.roamigo.shared.resources.weather_list_and
import com.swent.roamigo.shared.resources.weather_loading
import com.swent.roamigo.shared.resources.weather_rain_chance
import com.swent.roamigo.shared.resources.weather_rain_chance_description
import com.swent.roamigo.shared.resources.weather_retry
import com.swent.roamigo.shared.resources.weather_source_saved
import com.swent.roamigo.shared.resources.weather_source_updated
import com.swent.roamigo.shared.resources.weather_stale_notice
import com.swent.roamigo.shared.resources.weather_summary_dry
import com.swent.roamigo.shared.resources.weather_summary_wet
import com.swent.roamigo.shared.resources.weather_title
import com.swent.roamigo.shared.resources.weather_too_far_body
import com.swent.roamigo.shared.resources.weather_too_far_title
import com.swent.roamigo.ui.components.TripActionButton
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.theme.Warning
import com.swent.roamigo.ui.trip.TripIcons
import com.swent.roamigo.ui.trip.currentDateLocale
import com.swent.roamigo.ui.trip.currentFontScale
import com.swent.roamigo.ui.trip.formattedWith
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What the trip screen needs to draw the forecast card. */
@Immutable
class TripForecastUi(
    val state: ForecastUiState,
    val city: String,
    val onRetry: () -> Unit,
)

/**
 * The forecast card state at [destination] from [startDate] to [endDate], or null when there is
 * nothing to look up yet. It lives in the Route, so the Screen only renders it, and it is refreshed
 * whenever the screen comes back.
 */
@Composable
fun rememberTripForecast(
    destination: TripLocation?,
    startDate: LocalDate?,
    endDate: LocalDate?,
    repository: WeatherRepository?,
): TripForecastUi? {
  if (destination == null || startDate == null || endDate == null || repository == null) {
    return null
  }
  val model =
      viewModel(
          key = "forecast-${destination.latitude},${destination.longitude}" + "-$startDate-$endDate"
      ) {
        TripForecastViewModel(destination, startDate, endDate, repository)
      }
  LifecycleResumeEffect(model) {
    model.refresh()
    onPauseOrDispose {}
  }
  val state by model.state.collectAsStateWithLifecycle()
  return TripForecastUi(state, destination.name, model::retry)
}

/** The current time, renewed every minute so an "updated … ago" line never goes stale. */
@Composable
fun rememberNow(): Instant {
  val now by
      produceState(Clock.System.now()) {
        while (true) {
          delay(NOW_REFRESH_MILLIS)
          value = Clock.System.now()
        }
      }
  return now
}

/** The weather of each trip day, or why there is none yet. [now] dates the "updated" line. */
@Composable
fun TripForecastCard(
    state: ForecastUiState,
    city: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    // Read here, not by the screen, so the minute tick redraws the card and not the whole screen.
    now: Instant = rememberNow(),
) {
  if (state == ForecastUiState.Hidden) return
  Surface(
      modifier.fillMaxWidth().testTag(C.Tag.weather_card),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
        Modifier.padding(Spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
          stringResource(Res.string.weather_title, city),
          style = MaterialTheme.typography.titleMedium,
      )
      when (state) {
        ForecastUiState.Loading -> LoadingBody()
        is ForecastUiState.TooFar -> TooFarBody(state.availableFrom)
        ForecastUiState.Failed -> FailedBody(onRetry)
        ForecastUiState.Busy -> FailedBody(onRetry, busy = true)
        is ForecastUiState.Ready -> ReadyBody(state, now)
        ForecastUiState.Hidden -> Unit
      }
    }
  }
}

@Composable
private fun ReadyBody(state: ForecastUiState.Ready, now: Instant) {
  val age = ageOf(state.fetchedAt, now)
  if (state.fromCache) StaleNotice(age)
  Text(summaryOf(state.days), style = MaterialTheme.typography.bodyMedium)
  val windowWidth = LocalWindowInfo.current.containerDpSize.width
  val fontScale = currentFontScale()
  // Tiles of five days do not fit a narrow screen, nor a large font, so they scroll instead.
  val scrolls =
      state.days.size > MAX_FITTING_DAYS ||
          windowWidth < NARROW_SCREEN_DP.dp ||
          fontScale > MAX_FONT_SCALE_THAT_FITS
  val scroll = rememberScrollState()
  Row(
      Modifier.fillMaxWidth().then(if (scrolls) Modifier.horizontalScroll(scroll) else Modifier),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    state.days.forEach { day ->
      DayTile(
          day,
          if (scrolls) Modifier.width(DAY_TILE_WIDTH * fontScale.coerceIn(1f, 2f))
          else Modifier.weight(1f),
      )
    }
  }
  Text(
      stringResource(
          if (state.fromCache) Res.string.weather_source_saved
          else Res.string.weather_source_updated,
          age,
      ),
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}

@Composable
private fun StaleNotice(age: String) {
  Surface(
      Modifier.fillMaxWidth().testTag(C.Tag.weather_stale_notice),
      shape = MaterialTheme.shapes.small,
      color = MaterialTheme.colorScheme.secondaryContainer,
      contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
  ) {
    Row(
        Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(TripIcons.FilledWarning, contentDescription = null, Modifier.size(16.dp))
      Text(
          stringResource(Res.string.weather_stale_notice, age),
          style = MaterialTheme.typography.bodySmall,
      )
    }
  }
}

@Composable
private fun DayTile(day: DailyForecast, modifier: Modifier) {
  val locale = currentDateLocale()
  val weekday = day.date.formattedWith("EEE", locale).uppercaseIn(locale)
  val highLow =
      stringResource(Res.string.weather_high_low_description, day.highCelsius, day.lowCelsius)
  Surface(
      // One item per day, so a screen reader reads the whole day in one go.
      modifier.testTag(C.Tag.weather_day_prefix + day.date).semantics(mergeDescendants = true) {},
      shape = MaterialTheme.shapes.small,
      color =
          if (day.isWet) MaterialTheme.colorScheme.primaryContainer
          else MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Column(
        Modifier.padding(top = 10.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
          weekday,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
          day.date.formattedWith("dMMM", locale),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Icon(
          painterResource(day.condition.tripIcon()),
          contentDescription = null,
          Modifier.padding(top = 4.dp).size(28.dp),
          tint = Color.Unspecified,
      )
      Text(
          stringResource(day.condition.tripLabel()),
          Modifier.padding(horizontal = 2.dp),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          textAlign = TextAlign.Center,
          minLines = 2,
          maxLines = 2,
      )
      // The two numbers alone do not say which is the high, so one description names both.
      Text(
          stringResource(Res.string.weather_degrees, day.highCelsius),
          Modifier.semantics { contentDescription = highLow },
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
      )
      Text(
          stringResource(Res.string.weather_degrees, day.lowCelsius),
          Modifier.clearAndSetSemantics {},
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      day.rainChancePercent?.let { chance ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
              painterResource(Res.drawable.ic_trip_weather_drop),
              contentDescription = stringResource(Res.string.weather_rain_chance_description),
              tint =
                  if (day.isWet) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
              stringResource(Res.string.weather_rain_chance, chance),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color =
                  if (day.isWet) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun LoadingBody() {
  val fontScale = currentFontScale().coerceIn(1f, 2f)
  Column(
      Modifier.testTag(C.Tag.weather_loading).semantics { liveRegion = LiveRegionMode.Polite },
      verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      repeat(MAX_FITTING_DAYS) {
        Surface(
            Modifier.weight(1f).height(LOADING_TILE_HEIGHT * fontScale),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {}
      }
    }
    Text(
        stringResource(Res.string.weather_loading),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun TooFarBody(availableFrom: LocalDate) {
  val locale = currentDateLocale()
  Message(
      icon = { Icon(TripIcons.FilledDateRange, contentDescription = null, Modifier.size(20.dp)) },
      title =
          pluralStringResource(
              Res.plurals.weather_too_far_title,
              ForecastWindow.DAYS_AHEAD.toInt(),
              ForecastWindow.DAYS_AHEAD,
          ),
      body =
          stringResource(
              Res.string.weather_too_far_body,
              availableFrom.formattedWith("dMMMM", locale),
          ),
  )
}

@Composable
private fun FailedBody(onRetry: () -> Unit, busy: Boolean = false) {
  Message(
      icon = {
        Icon(
            TripIcons.FilledWarning,
            contentDescription = null,
            Modifier.size(20.dp),
            tint = Warning,
        )
      },
      title =
          stringResource(
              if (busy) Res.string.weather_busy_title else Res.string.weather_failed_title
          ),
      body =
          stringResource(
              if (busy) Res.string.weather_busy_body else Res.string.weather_failed_body
          ),
  ) {
    TripActionButton(
        onClick = onRetry,
        modifier = Modifier.testTag(C.Tag.weather_retry),
        outlined = true,
    ) {
      Text(stringResource(Res.string.weather_retry), style = MaterialTheme.typography.labelLarge)
    }
  }
}

/** What happened, why, and what to do, in the same order on every message. */
@Composable
private fun Message(
    icon: @Composable () -> Unit,
    title: String,
    body: String,
    action: @Composable () -> Unit = {},
) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Surface(
        Modifier.size(36.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
      Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
      ) {
        icon()
      }
    }
    Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    Text(
        body,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        lineHeight = 16.sp,
    )
    action()
  }
}

/** "Rain likely on Monday and Tuesday.", or that none is expected. Snow is not rain. */
@Composable
private fun summaryOf(days: List<DailyForecast>): String {
  val locale = currentDateLocale()
  val rainy = days.filter { it.isRainLikely }
  if (rainy.isEmpty()) return stringResource(Res.string.weather_summary_dry)
  // A week's names repeat on a longer trip, so the date says which Monday.
  val skeleton = if (days.size > DAYS_IN_A_WEEK) "EEEdMMM" else "EEEE"
  val list = joinedForLocale(rainy.map { it.date.formattedWith(skeleton, locale) }, locale)
  return pluralStringResource(Res.plurals.weather_summary_wet, rainy.size, list)
}

/** "A", "A and B" or "A, B and C", the way the [locale] writes a list. */
@Composable
private fun joinedForLocale(items: List<String>, locale: DateLocale): String {
  if (items.size == 1) return items.single()
  localizedList(items, locale)?.let {
    return it
  }
  // Older phones have no list formatter, so the English shape is used.
  return stringResource(
      Res.string.weather_list_and,
      items.dropLast(1).joinToString(", "),
      items.last(),
  )
}

@Composable
private fun ageOf(fetchedAt: Instant, now: Instant): String =
    if (now - fetchedAt < 1.minutes) {
      stringResource(Res.string.weather_just_now)
    } else {
      timeAgo(fetchedAt, now)
    }

private const val MAX_FITTING_DAYS = 5
private const val DAYS_IN_A_WEEK = 7
private const val NARROW_SCREEN_DP = 360
private const val MAX_FONT_SCALE_THAT_FITS = 1.15f
private const val NOW_REFRESH_MILLIS = 60_000L
private val DAY_TILE_WIDTH = 58.dp
private val LOADING_TILE_HEIGHT = 112.dp

/** The icon that draws this condition, in the colours of the forecast card. */
private fun WeatherCondition.tripIcon(): DrawableResource =
    when (this) {
      WeatherCondition.SUNNY -> Res.drawable.ic_trip_weather_sunny
      WeatherCondition.PARTLY_CLOUDY -> Res.drawable.ic_trip_weather_partly_cloudy
      WeatherCondition.CLOUDY -> Res.drawable.ic_trip_weather_cloudy
      WeatherCondition.RAIN -> Res.drawable.ic_trip_weather_rain
      WeatherCondition.SNOW -> Res.drawable.ic_trip_weather_snow
    }

/** The word for this condition, so that no icon has to be decoded. */
private fun WeatherCondition.tripLabel(): StringResource =
    when (this) {
      WeatherCondition.SUNNY -> Res.string.weather_condition_sunny
      WeatherCondition.PARTLY_CLOUDY -> Res.string.weather_condition_partly_cloudy
      WeatherCondition.CLOUDY -> Res.string.weather_condition_cloudy
      WeatherCondition.RAIN -> Res.string.weather_condition_rain
      WeatherCondition.SNOW -> Res.string.weather_condition_snow
    }
