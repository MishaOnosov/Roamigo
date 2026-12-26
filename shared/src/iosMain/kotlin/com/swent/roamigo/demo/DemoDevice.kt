// AI assistance was used for implementation support.
// Sample stand-in for the phone's network on iOS. Nothing is read from the device, and the
// Android app never uses it.
package com.swent.roamigo.demo

import com.swent.roamigo.model.connectivity.ConnectivityRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Always online. */
class DemoConnectivityRepository : ConnectivityRepository {
  override val isOnline: Flow<Boolean> = flowOf(true)
}
