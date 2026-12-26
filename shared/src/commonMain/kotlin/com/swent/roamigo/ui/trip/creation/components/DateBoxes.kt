// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.c2_date_not_chosen
import com.swent.roamigo.shared.resources.c2_from
import com.swent.roamigo.shared.resources.c2_to
import com.swent.roamigo.ui.trip.creation.needsYear
import com.swent.roamigo.ui.trip.creation.tripDay
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** Test tags of [DateBoxes]. */
object DateBoxesTestTags {
  const val FROM = "c2_date_from"
  const val TO = "c2_date_to"
}

/**
 * The first and the last day of a range, kept in view above the calendar. A chosen first day is
 * filled; the box that the next tap fills has a dashed outline.
 */
@Composable
fun DateBoxes(start: LocalDate?, end: LocalDate?) {
  val withYear = start != null && needsYear(start, end ?: start)
  Row(
      Modifier.fillMaxWidth().height(IntrinsicSize.Min),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    DateBox(
        label = stringResource(Res.string.c2_from),
        date = start?.let { tripDay(it, withYear) },
        filled = start != null,
        next = start == null,
        tag = DateBoxesTestTags.FROM,
        modifier = Modifier.weight(1f),
    )
    DateBox(
        label = stringResource(Res.string.c2_to),
        date = end?.let { tripDay(it, withYear) },
        filled = false,
        next = start != null,
        tag = DateBoxesTestTags.TO,
        modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun DateBox(
    label: String,
    date: String?,
    filled: Boolean,
    next: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val outline = colors.primary
  Column(
      modifier
          .fillMaxHeight()
          .clip(RoundedCornerShape(20.dp))
          .background(if (filled) colors.primary else colors.surfaceVariant)
          .drawBehind {
            if (next) {
              val dash = 6.dp.toPx()
              drawRoundRect(
                  color = outline,
                  cornerRadius = CornerRadius(20.dp.toPx()),
                  style =
                      Stroke(
                          width = 2.dp.toPx(),
                          pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
                      ),
              )
            }
          }
          .semantics(mergeDescendants = true) { testTag = tag }
          .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(
        label,
        style = MaterialTheme.typography.labelMedium,
        color = if (filled) colors.onPrimary else colors.onSurfaceVariant,
    )
    Text(
        date ?: stringResource(Res.string.c2_date_not_chosen),
        style = MaterialTheme.typography.titleMedium,
        color = if (filled) colors.onPrimary else colors.onBackground,
    )
  }
}
