// AI assistance was used for implementation support.
package com.swent.roamigo.model.location

import kotlin.coroutines.resume
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLLocationAccuracyNearestTenMeters
import platform.Foundation.NSError
import platform.Foundation.timeIntervalSince1970
import platform.darwin.NSObject

/**
 * The phone's location through Core Location, while the app is in use.
 *
 * The iOS app has no server yet, so sharing is remembered on this device only: the position is
 * shown on the user's own map, nothing is sent and no other member's position is received. Create
 * it on the main thread, which Core Location answers on.
 */
class CoreLocationRepository : LocationRepository {
  private val manager = CLLocationManager()
  private val sharedTrips = MutableStateFlow(emptySet<String>())
  private val fixes = mutableListOf<CancellableContinuation<CLLocation?>>()
  private val permissionAnswers = mutableListOf<CancellableContinuation<Boolean>>()

  // Core Location holds its delegate weakly, so it is kept here.
  private val delegate =
      object : NSObject(), CLLocationManagerDelegateProtocol {
        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
          answerFixes(didUpdateLocations.lastOrNull() as? CLLocation)
        }

        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
          answerFixes(null)
        }

        override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
          // Also reported when the delegate is set, before the user has answered anything.
          if (manager.authorizationStatus == kCLAuthorizationStatusNotDetermined) return
          val waiting = permissionAnswers.toList()
          permissionAnswers.clear()
          waiting.forEach { it.resume(hasLocationPermission()) }
        }
      }

  init {
    manager.delegate = delegate
    manager.desiredAccuracy = kCLLocationAccuracyNearestTenMeters
  }

  private fun answerFixes(location: CLLocation?) {
    val waiting = fixes.toList()
    fixes.clear()
    waiting.forEach { it.resume(location) }
  }

  override fun hasLocationPermission(): Boolean =
      manager.authorizationStatus == kCLAuthorizationStatusAuthorizedWhenInUse ||
          manager.authorizationStatus == kCLAuthorizationStatusAuthorizedAlways

  /**
   * Asks for the permission to use the location while the app is open. iOS only asks once; later
   * calls return the standing answer at once.
   *
   * @return whether the app may read the location.
   */
  suspend fun requestPermission(): Boolean =
      withContext(Dispatchers.Main) {
        if (manager.authorizationStatus != kCLAuthorizationStatusNotDetermined) {
          hasLocationPermission()
        } else {
          suspendCancellableCoroutine { answer ->
            permissionAnswers += answer
            answer.invokeOnCancellation { permissionAnswers -= answer }
            manager.requestWhenInUseAuthorization()
          }
        }
      }

  override suspend fun getCurrentLocation(): DeviceLocation? =
      withContext(Dispatchers.Main) {
        if (!hasLocationPermission()) return@withContext null
        withTimeoutOrNull(FIX_TIMEOUT) {
              suspendCancellableCoroutine { fix ->
                fixes += fix
                fix.invokeOnCancellation { fixes -= fix }
                manager.requestLocation()
              }
            }
            ?.toDeviceLocation()
      }

  override fun lastKnownLocation(maxAge: Duration): DeviceLocation? {
    if (!hasLocationPermission()) return null
    val location = manager.location?.toDeviceLocation() ?: return null
    val timestamp = location.timestampMillis ?: return null
    val age = Clock.System.now().toEpochMilliseconds() - timestamp
    return location.takeIf { age <= maxAge.inWholeMilliseconds }
  }

  override suspend fun startSharing(tripId: String) {
    check(hasLocationPermission()) { "Location permission is missing" }
    if (!CLLocationManager.locationServicesEnabled()) throw LocationDisabledException()
    getCurrentLocation() ?: throw LocationSharingException("No position is available")
    sharedTrips.update { it + tripId }
  }

  override suspend fun stopSharing(tripId: String) {
    sharedTrips.update { it - tripId }
  }

  override suspend fun stopAllSharing() {
    sharedTrips.value = emptySet()
  }

  override suspend fun restoreSharing() = Unit

  override fun observeMemberLocations(tripId: String): Flow<List<MemberLocation>> =
      flowOf(emptyList())

  override fun isSharing(tripId: String): Flow<Boolean> =
      sharedTrips.map { tripId in it }.distinctUntilChanged()

  private companion object {
    val FIX_TIMEOUT = 15.seconds
  }
}

@OptIn(ExperimentalForeignApi::class)
private fun CLLocation.toDeviceLocation(): DeviceLocation {
  val (latitude, longitude) = coordinate.useContents { latitude to longitude }
  return DeviceLocation(
      latitude = latitude,
      longitude = longitude,
      accuracyMeters = horizontalAccuracy.toFloat().takeIf { it >= 0 },
      timestampMillis = (timestamp.timeIntervalSince1970 * 1000).toLong(),
  )
}
