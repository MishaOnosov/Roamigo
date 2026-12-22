// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.swent.roamigo.R
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.destination.DestinationRepository
import com.swent.roamigo.model.toLocalDate
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.users.User
import com.swent.roamigo.model.users.UserRepository
import com.swent.roamigo.model.weather.ForecastWindow
import com.swent.roamigo.model.weather.WeatherRepository
import java.time.Clock
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Provides the presentation state and selection logic for the Trips Home screen.
 *
 * The ViewModel depends only on repository abstractions. It selects the highlighted trip and its
 * next activity, prepares the remaining upcoming trips, and converts domain data into
 * presentation-ready models.
 *
 * @property tripRepository the repository providing trips, activities, and trip members.
 * @property userRepository the repository providing the current user and member profiles.
 * @property clock the clock used for time-dependent trip selection and presentation.
 * @property weatherRepository the forecast shown on the main trip card; no chip without one.
 */
class TripsViewModel(
    private val tripRepository: TripRepository,
    private val userRepository: UserRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val destinationRepository: DestinationRepository? = null,
    private val authRepository: AuthRepository? = null,
    private val weatherRepository: WeatherRepository? = null,
) : ViewModel() {

  private val _uiState = MutableStateFlow(TripsUiState())

  private var refreshJob: Job? = null
  private var hasLoadedTrips = false

  // The day the shown data was computed for: the date, the greeting and the badge depend on it.
  private var loadedDay: LocalDate? = null

  // Only cache successful lookups for the featured trip, scoped to this ViewModel's lifetime.
  private data class PhotoKey(val tripId: String, val location: TripLocation)

  private var cachedPhoto: Pair<PhotoKey, DestinationPhoto>? = null

  /** State currently rendered by the Trips Home screen. */
  val uiState: StateFlow<TripsUiState> = _uiState.asStateFlow()

  init {
    refresh()
  }

  /**
   * Reloads the data when the day has changed since it was loaded, as when the app stays open past
   * midnight or comes back from the background the next day. Nothing is asked otherwise.
   */
  fun refreshIfNewDay() {
    if (loadedDay != null && loadedDay != LocalDate.now(clock)) refresh()
  }

  /**
   * Reloads the data required by the Trips Home screen.
   *
   * A loading state is exposed while repositories are queried. Repository failures are converted
   * into an error state instead of propagating to the UI.
   */
  fun refresh() {
    refreshJob?.cancel()

    refreshJob = viewModelScope.launch {
      _uiState.value =
          _uiState.value.copy(
              isLoading = !hasLoadedTrips,
              isRefreshing = hasLoadedTrips,
              errorMessage = null,
              refreshError = null,
          )

      try {
        val currentUser = loadCurrentUser()
        val now = ZonedDateTime.now(clock)
        loadedDay = now.toLocalDate()
        val firstName = currentUser.displayName.trim().substringBefore(" ").ifBlank { "Traveler" }
        _uiState.value =
            _uiState.value.copy(
                greeting = greetingFor(now),
                todayLabel = now.format(TODAY_FORMATTER),
                currentUserName = firstName,
                currentUserInitial = firstName.take(1).uppercase(),
                currentUserPhotoUrl = currentUser.profilePictureUrl?.takeIf { it.isNotBlank() },
            )
        val (state, location, days) = loadTripsState(now, currentUser.uid)
        hasLoadedTrips = true
        val key = weatherKeyOf(state.mainTrip?.id, location, days, now)
        val photoKey = photoKeyOf(state, location)
        val previousPhoto = cachedPhoto?.takeIf { it.first == photoKey }?.second
        if (previousPhoto == null) cachedPhoto = null
        // The chip of another trip, day or place must not stay on the new card meanwhile.
        _uiState.value =
            state.copy(
                mainTripPhoto = previousPhoto,
                mainTripWeather = state.mainTripWeather?.takeIf { key == weatherKey },
            )
        // Each lookup applies its own result, so whichever is ready first shows first.
        coroutineScope {
          launch { applyWeather(lookUpWeather(key, days, now.toLocalDate()), key) }
          launch { loadFeaturedPhoto(photoKey, previousPhoto) }
        }
      } catch (exception: CancellationException) {
        throw exception
      } catch (exception: Exception) {
        _uiState.value =
            if (hasLoadedTrips) {
              _uiState.value.copy(
                  isRefreshing = false,
                  refreshError = R.string.trips_refresh_error,
              )
            } else {
              _uiState.value.copy(isLoading = false, errorMessage = R.string.trips_load_error)
            }
      }
    }
  }

  /** Marks a failed image as eligible for lookup on the next refresh. */
  fun onPhotoLoadError(photo: DestinationPhoto) {
    if (cachedPhoto?.second == photo) cachedPhoto = null
  }

  /** What to do with the weather chip once the forecast has been looked up. */
  private sealed interface ChipResult {
    /** There is nothing to show for this trip. */
    data object Clear : ChipResult

    /** The forecast could not be loaded; keep the chip of the same trip, if any. */
    data object Keep : ChipResult

    data class Show(val chip: WeatherChipUiModel) : ChipResult
  }

  /** What the chip was looked up for, so that a kept chip is never one for something else. */
  private data class WeatherKey(val tripId: String, val location: TripLocation, val day: LocalDate)

  private var weatherKey: WeatherKey? = null

  /** The main trip, place and day to look the weather up for, or null if there is none. */
  private fun weatherKeyOf(
      tripId: String?,
      location: TripLocation?,
      days: ClosedRange<LocalDate>?,
      now: ZonedDateTime,
  ): WeatherKey? {
    val today = now.toLocalDate()
    if (
        weatherRepository == null ||
            tripId == null ||
            location == null ||
            days == null ||
            !ForecastWindow.isAvailable(days.start, today)
    ) {
      return null
    }
    return WeatherKey(tripId, location, maxOf(days.start, today))
  }

  /**
   * The forecast of today, or of the first trip day, for the main trip. The whole trip is asked
   * for, as the trip screen does, so that the forecast saved for offline is never cut to one day.
   */
  private suspend fun lookUpWeather(
      key: WeatherKey?,
      days: ClosedRange<LocalDate>?,
      today: LocalDate,
  ): ChipResult {
    val repository = weatherRepository ?: return ChipResult.Clear
    if (key == null || days == null) return ChipResult.Clear
    return try {
      val forecast =
          repository.forecast(
              key.location.latitude,
              key.location.longitude,
              days.start,
              days.endInclusive,
          )
      // The destination's own "today" may be a day off the device's, and it is the one the
      // provider counts from, so it decides which day is wanted and which one is "Today".
      val destinationToday = forecast.destinationToday ?: today
      val wanted = maxOf(days.start, destinationToday)
      forecast.days
          .firstOrNull { it.date >= wanted }
          ?.let {
            ChipResult.Show(
                WeatherChipUiModel(
                    it.date,
                    it.date == destinationToday,
                    it.condition,
                    it.highCelsius,
                )
            )
          } ?: ChipResult.Clear
    } catch (cancelled: CancellationException) {
      throw cancelled
    } catch (_: Exception) {
      // The chip is optional and must not prevent the trip from being displayed.
      ChipResult.Keep
    }
  }

  private fun applyWeather(result: ChipResult, key: WeatherKey?) {
    val chip =
        when (result) {
          is ChipResult.Show -> result.chip.also { weatherKey = key }
          ChipResult.Keep ->
              _uiState.value.mainTripWeather?.takeIf { key != null && weatherKey == key }
          ChipResult.Clear -> null
        }
    if (chip == null) weatherKey = null
    _uiState.update { it.copy(mainTripWeather = chip) }
  }

  private fun photoKeyOf(state: TripsUiState, location: TripLocation?): PhotoKey? {
    val tripId = state.mainTrip?.id
    return if (tripId != null && location != null) PhotoKey(tripId, location) else null
  }

  private suspend fun loadFeaturedPhoto(key: PhotoKey?, previousPhoto: DestinationPhoto?) {
    if (key == null || previousPhoto != null || destinationRepository == null) return

    try {
      // A trip that stores its city's id reads the photo kept for it, without searching.
      key.location.destinationId?.let { id ->
        destinationRepository.findCachedPhoto(id)?.let { photo ->
          cachedPhoto = key to photo
          _uiState.update {
            it.copy(mainTripPhoto = photo, mainTripPhotoAttempt = it.mainTripPhotoAttempt + 1)
          }
          return
        }
      }
      val destination =
          destinationRepository
              .searchDestinations(key.location.name)
              .filter {
                (key.location.countryCode == null || it.countryCode == key.location.countryCode) &&
                    kotlin.math.abs(it.latitude - key.location.latitude) <
                        PHOTO_MATCH_TOLERANCE_DEGREES &&
                    kotlin.math.abs(it.longitude - key.location.longitude) <
                        PHOTO_MATCH_TOLERANCE_DEGREES
              }
              .minByOrNull {
                kotlin.math.abs(it.latitude - key.location.latitude) +
                    kotlin.math.abs(it.longitude - key.location.longitude)
              }
      val photo = destination?.let { destinationRepository.findPhoto(it) }
      if (photo != null) cachedPhoto = key to photo
      _uiState.update {
        it.copy(mainTripPhoto = photo, mainTripPhotoAttempt = it.mainTripPhotoAttempt + 1)
      }
    } catch (cancelled: CancellationException) {
      throw cancelled
    } catch (_: Exception) {
      // Photo lookup is optional and must not prevent the trip from being displayed.
    }
  }

  private suspend fun loadCurrentUser(): User =
      if (authRepository != null) {
        val account = authRepository.getCurrentUser()
        User(account?.uid.orEmpty(), account?.displayName.orEmpty(), account?.photoUrl)
      } else {
        userRepository.getCurrentUser()
      }

  /**
   * Retrieves domain data and converts it into presentation state.
   *
   * Trip-related data comes from [TripRepository], while profile information comes from
   * [UserRepository].
   *
   * @return the fully prepared state for the Trips Home screen.
   * @throws Exception if one of the repository operations fails.
   */
  private suspend fun loadTripsState(
      now: ZonedDateTime,
      currentUserId: String,
  ): Triple<TripsUiState, TripLocation?, ClosedRange<LocalDate>?> {
    val trips = tripRepository.getTrips()

    val mainTrip =
        selectMainTrip(
            trips = trips,
            now = now,
        )

    val mainActivities =
        mainTrip?.let { trip -> tripRepository.getActivitiesForTrip(trip.uid) }.orEmpty()

    val mainMembers = mainTrip?.let { trip -> tripRepository.getMembersForTrip(trip.uid) }.orEmpty()

    val mainUsers =
        try {
          userRepository.getUsers(mainMembers.map { it.userId }.toSet()).associateBy { it.uid }
        } catch (error: CancellationException) {
          throw error
        } catch (_: Exception) {
          // Member avatars and initials are optional presentation data.
          emptyMap()
        }

    val memberInitials =
        mainMembers
            .mapNotNull { member ->
              mainUsers[member.userId]
                  ?.displayName
                  ?.trim()
                  ?.takeIf { name -> name.isNotEmpty() }
                  ?.take(1)
                  ?.uppercase()
            }
            .take(3)

    val nextActivity =
        selectNextActivity(
            activities = mainActivities,
            now = now,
        )

    val otherTrips =
        selectOtherTrips(
            trips = trips,
            mainTrip = mainTrip,
            now = now,
        )

    val otherTripUiModels = otherTrips.map { trip ->
      val memberCount = tripRepository.getMembersForTrip(trip.uid).size

      trip.toOtherTripUiModel(
          memberCount = memberCount,
          now = now,
      )
    }

    val state =
        _uiState.value.copy(
            isLoading = false,
            isRefreshing = false,
            errorMessage = null,
            refreshError = null,
            mainTrip =
                mainTrip?.toMainTripUiModel(
                    activities = mainActivities,
                    memberInitials = memberInitials,
                    memberCount = mainMembers.size,
                    now = now,
                    currentUserId = currentUserId,
                ),
            nextActivity =
                if (mainTrip != null && nextActivity?.startTime != null) {
                  nextActivity.toUiModel(
                      trip = mainTrip,
                      start = nextActivity.startTime,
                      zoneId = now.zone,
                  )
                } else {
                  null
                },
            otherTrips = otherTripUiModels,
            exploredWorld = trips.toExploredWorldUiModel(now),
        )
    val days = mainTrip?.let {
      it.startDate.toLocalDate(now.zone)..it.endDate.toLocalDate(now.zone)
    }
    return Triple(state, mainTrip?.destinations?.firstOrNull(), days)
  }

  companion object {

    /**
     * Creates a factory that supplies the dependencies required by [TripsViewModel].
     *
     * Repository implementations are selected outside the ViewModel so the presentation layer
     * remains independent from concrete data sources.
     *
     * @param tripRepository the repository providing trip-related data.
     * @param userRepository the repository providing user-profile data.
     * @param clock the clock used for time-dependent presentation logic.
     * @return a factory capable of creating [TripsViewModel] instances.
     */
    fun factory(
        tripRepository: TripRepository,
        userRepository: UserRepository,
        clock: Clock = Clock.systemDefaultZone(),
        destinationRepository: DestinationRepository? = null,
        authRepository: AuthRepository? = null,
        weatherRepository: WeatherRepository? = null,
    ): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {

          @Suppress("UNCHECKED_CAST")
          override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TripsViewModel::class.java)) {
              return TripsViewModel(
                  tripRepository = tripRepository,
                  userRepository = userRepository,
                  clock = clock,
                  destinationRepository = destinationRepository,
                  authRepository = authRepository,
                  weatherRepository = weatherRepository,
              )
                  as T
            }

            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
          }
        }
  }
}

/**
 * How far, in degrees of latitude and of longitude, a searched destination may be from the main
 * trip's location for its photo to be shown (about 2 km).
 */
private const val PHOTO_MATCH_TOLERANCE_DEGREES = 0.02
