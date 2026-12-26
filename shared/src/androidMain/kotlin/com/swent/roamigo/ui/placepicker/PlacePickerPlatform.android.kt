// AI assistance was used for implementation support.
package com.swent.roamigo.ui.placepicker

import com.swent.roamigo.model.place.PlaceRepository
import com.swent.roamigo.model.time.DateLocale
import java.text.NumberFormat
import java.util.WeakHashMap

internal actual fun oneDecimalText(value: Double, locale: DateLocale): String =
    NumberFormat.getNumberInstance(locale)
        .apply {
          minimumFractionDigits = 1
          maximumFractionDigits = 1
        }
        .format(value)

internal actual class PerRepository<V : Any> {
  private val values = WeakHashMap<PlaceRepository, V>()

  actual fun getOrPut(repository: PlaceRepository, create: () -> V): V =
      synchronized(values) { values.getOrPut(repository, create) }
}
