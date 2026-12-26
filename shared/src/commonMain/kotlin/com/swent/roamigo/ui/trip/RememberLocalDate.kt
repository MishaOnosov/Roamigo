// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import com.swent.roamigo.model.time.ZonedClock
import com.swent.roamigo.model.time.plusDays
import kotlinx.coroutines.delay
import kotlinx.datetime.atStartOfDayIn

/** Today's date in [clock]'s time zone, updated when the day changes. */
@Composable
fun rememberLocalDate(clock: ZonedClock) =
    // Keyed on what the clock says, not on the object: callers make a new one on recomposition.
    produceState(initialValue = clock.today(), key1 = clock.zone, key2 = clock.today()) {
      value = clock.today()
      while (true) {
        val nextDate = clock.today().plusDays(1).atStartOfDayIn(clock.zone)
        val remainingMillis = (nextDate - clock.now()).inWholeMilliseconds.coerceAtLeast(1)
        delay(remainingMillis)
        value = clock.today()
      }
    }
