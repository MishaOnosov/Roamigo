// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.grouping

import androidx.annotation.StringRes
import com.swent.roamigo.R
import com.swent.roamigo.model.place.ActivityCategory
import com.swent.roamigo.model.place.PlacePhoto

/**
 * A place shown as a square.
 *
 * @property id identifies the square in callbacks and tick state; unique within one list.
 * @property detail the line under the name, or `null` when nothing is known about the place.
 */
data class PlaceSquareItem(
    val id: String,
    val name: String,
    val category: ActivityCategory,
    val detail: String? = null,
    val photo: PlacePhoto? = null,
)

/** The categories that [items] have, in the order of the groups. */
fun categoriesOf(items: List<PlaceSquareItem>): List<ActivityCategory> =
    items.map { it.category }.distinct().sorted()

/**
 * The [items] by category, in the order of the groups and keeping their order within one; only the
 * group of [selected] when it is set. Empty groups are left out.
 */
fun groupByCategory(
    items: List<PlaceSquareItem>,
    selected: ActivityCategory? = null,
): List<Pair<ActivityCategory, List<PlaceSquareItem>>> =
    items
        .filter { selected == null || it.category == selected }
        .groupBy { it.category }
        .toSortedMap()
        .toList()

/** The name of this category, for chips and section headings. */
@get:StringRes
val ActivityCategory.labelRes: Int
  get() =
      when (this) {
        ActivityCategory.SIGHTS -> R.string.category_sights
        ActivityCategory.MUSEUMS -> R.string.category_museums
        ActivityCategory.FOOD_AND_DRINK -> R.string.category_food_and_drink
        ActivityCategory.NIGHTLIFE -> R.string.category_nightlife
        ActivityCategory.PARKS_AND_NATURE -> R.string.category_parks_and_nature
        ActivityCategory.SHOPPING -> R.string.category_shopping
        ActivityCategory.OTHER -> R.string.category_other
      }
