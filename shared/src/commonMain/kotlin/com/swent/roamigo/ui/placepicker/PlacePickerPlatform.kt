// AI assistance was used for implementation support.
package com.swent.roamigo.ui.placepicker

import androidx.compose.runtime.staticCompositionLocalOf
import com.swent.roamigo.model.place.PlaceRepository
import com.swent.roamigo.model.time.DateLocale

/** Mapbox asks to be credited where its places are shown. A map from another provider does not. */
val LocalShowsMapboxAttribution = staticCompositionLocalOf { true }

/** [value] with exactly one decimal, as [locale] writes numbers. */
internal expect fun oneDecimalText(value: Double, locale: DateLocale): String

/** One value per place repository, which does not keep the repository alive where that matters. */
internal expect class PerRepository<V : Any>() {
  fun getOrPut(repository: PlaceRepository, create: () -> V): V
}
