// AI assistance was used for implementation support.
package com.swent.roamigo.ui.placepicker

import com.swent.roamigo.model.place.PlaceRepository
import com.swent.roamigo.model.time.DateLocale
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.numberWithDouble

internal actual fun oneDecimalText(value: Double, locale: DateLocale): String {
  val formatter = NSNumberFormatter()
  formatter.locale = locale.platform
  formatter.numberStyle = NSNumberFormatterDecimalStyle
  formatter.minimumFractionDigits = 1u
  formatter.maximumFractionDigits = 1u
  return formatter.stringFromNumber(NSNumber.numberWithDouble(value)) ?: value.toString()
}

/** The picker runs on the main thread on iOS, and the app has one repository for its whole life. */
internal actual class PerRepository<V : Any> {
  private val values = mutableMapOf<PlaceRepository, V>()

  actual fun getOrPut(repository: PlaceRepository, create: () -> V): V =
      values.getOrPut(repository, create)
}
