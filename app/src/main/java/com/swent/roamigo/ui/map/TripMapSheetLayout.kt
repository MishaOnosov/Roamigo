// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp

/**
 * Lays the [map] out above the [stop] card and the [actions], none of which is drawn over the map,
 * so they cannot cover the Mapbox logo, compass or scale bar.
 *
 * The [actions] always get the height they ask for, since they hold the sharing button. The [stop]
 * card gets what is left above [MIN_MAP_HEIGHT], and scrolls its own content when that is not
 * enough. In landscape the card opens beside the map instead, as do the actions alone when they
 * would leave the map less than [MIN_MAP_HEIGHT].
 *
 * One layout places both arrangements, because moving the map to another parent would recreate it
 * and lose its camera.
 *
 * @param stop the card of the selected stop, or null while none is selected.
 */
@Composable
internal fun TripMapSheetLayout(
    map: @Composable () -> Unit,
    stop: (@Composable () -> Unit)?,
    actions: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
  Layout(
      content = {
        Box { map() }
        Box(propagateMinConstraints = true) { stop?.invoke() }
        Box { actions() }
      },
      modifier = modifier.background(MaterialTheme.colorScheme.surface),
  ) { (mapSlot, stopSlot, actionsSlot), constraints ->
    val width = constraints.maxWidth
    val height = constraints.maxHeight
    val minMapHeight = (MIN_MAP_HEIGHT * fontScale).roundToPx()
    val stackedActionsHeight = actionsSlot.maxIntrinsicHeight(width)
    val sideSheetWidth =
        (width / 2).coerceIn(MIN_SIDE_SHEET_WIDTH.roundToPx(), MAX_SIDE_SHEET_WIDTH.roundToPx())
    val beside =
        width > height &&
            width - sideSheetWidth >= MIN_SIDE_MAP_WIDTH.roundToPx() &&
            (stop != null ||
                (stackedActionsHeight > 0 && height - stackedActionsHeight < minMapHeight))

    val sheetWidth = if (beside) sideSheetWidth else width
    val actionsPlaceable =
        actionsSlot.measure(
            Constraints(minWidth = sheetWidth, maxWidth = sheetWidth, maxHeight = height)
        )
    val heightAboveActions = height - actionsPlaceable.height
    val stopPlaceable =
        stopSlot.measure(
            if (beside) Constraints.fixed(sheetWidth, heightAboveActions)
            else
                Constraints(
                    minWidth = sheetWidth,
                    maxWidth = sheetWidth,
                    maxHeight =
                        (heightAboveActions - minMapHeight)
                            .coerceAtLeast(MIN_STOP_HEIGHT.roundToPx())
                            .coerceAtMost(heightAboveActions),
                )
        )
    val mapPlaceable =
        mapSlot.measure(
            if (beside) Constraints.fixed(width - sheetWidth, height)
            else Constraints.fixed(width, heightAboveActions - stopPlaceable.height)
        )

    layout(width, height) {
      mapPlaceable.placeRelative(0, 0)
      val sheetX = if (beside) mapPlaceable.width else 0
      stopPlaceable.placeRelative(sheetX, if (beside) 0 else mapPlaceable.height)
      actionsPlaceable.placeRelative(sheetX, heightAboveActions)
    }
  }
}

/**
 * Room for the sharing chip above the Mapbox logo at the default font size. It grows with the font
 * size, as the chip does.
 */
private val MIN_MAP_HEIGHT = 120.dp

/** Shows at least the name of the stop, even where that takes the map below [MIN_MAP_HEIGHT]. */
private val MIN_STOP_HEIGHT = 96.dp

// Wide enough for the sharing and Route buttons next to each other.
private val MIN_SIDE_SHEET_WIDTH = 280.dp
private val MAX_SIDE_SHEET_WIDTH = 320.dp

/** Keeps the compass and scale bar apart at the top of a map beside its card. */
private val MIN_SIDE_MAP_WIDTH = 160.dp
