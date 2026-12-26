// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.sortday

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.close
import com.swent.roamigo.shared.resources.itinerary_retry
import com.swent.roamigo.shared.resources.sort_day_apply
import com.swent.roamigo.shared.resources.sort_day_explanation
import com.swent.roamigo.shared.resources.sort_day_failed
import com.swent.roamigo.shared.resources.sort_day_keep
import com.swent.roamigo.shared.resources.sort_day_stays_first
import com.swent.roamigo.shared.resources.sort_day_title
import com.swent.roamigo.shared.resources.sort_day_try_again
import com.swent.roamigo.shared.resources.sort_day_unavailable
import com.swent.roamigo.shared.resources.sort_day_unchanged
import com.swent.roamigo.shared.resources.sort_day_was
import com.swent.roamigo.ui.components.PrimaryButton
import com.swent.roamigo.ui.image.RemoteImage
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.rememberTripDayFormatter
import com.swent.roamigo.ui.trip.rememberTripTimeFormatter
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Test tags of [SortDayScreen]. */
object SortDayTestTags {
  const val APPLY = "sort_day_apply"
  const val KEEP = "sort_day_keep"
  const val RETRY = "sort_day_retry"

  fun row(id: String) = "sort_day_row_$id"
}

/**
 * The proposed order of [day], to apply or to leave. The whole page scrolls, buttons included, so
 * that large text and landscape never hide one of them.
 */
@Composable
fun SortDayScreen(
    day: LocalDate,
    state: SortDayUiState,
    onApply: () -> Unit,
    onKeep: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
  Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Column(
        Modifier.safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
      Text(
          stringResource(
              Res.string.sort_day_title,
              rememberTripDayFormatter()(day),
          ),
          Modifier.semantics { heading() },
          style = MaterialTheme.typography.headlineMedium,
      )
      when (state) {
        SortDayUiState.Loading -> CircularProgressIndicator()
        SortDayUiState.Unavailable -> {
          Text(stringResource(Res.string.sort_day_unavailable))
          TextButton(onRetry, Modifier.testTag(SortDayTestTags.RETRY)) {
            Text(stringResource(Res.string.itinerary_retry))
          }
        }
        is SortDayUiState.Ready -> Proposal(state, onApply)
      }
      OutlinedButton(
          onClick = onKeep,
          enabled = (state as? SortDayUiState.Ready)?.applying != true,
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(SortDayTestTags.KEEP),
      ) {
        val partly = (state as? SortDayUiState.Ready)?.let { it.failed > 0 } == true
        Text(stringResource(if (partly) Res.string.close else Res.string.sort_day_keep))
      }
    }
  }
}

@Composable
private fun Proposal(state: SortDayUiState.Ready, onApply: () -> Unit) {
  val timeFormatter = rememberTripTimeFormatter()
  Text(
      stringResource(
          if (state.changes) Res.string.sort_day_explanation else Res.string.sort_day_unchanged
      ),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
  state.rows.forEachIndexed { index, row ->
    Surface(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier =
            Modifier.fillMaxWidth().testTag(SortDayTestTags.row(row.id)).semantics(
                mergeDescendants = true
            ) {},
    ) {
      Row(
          Modifier.padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          verticalAlignment = Alignment.CenterVertically,
      ) {
        RemoteImage(
            url = row.photoUrl,
            contentDescription = null,
            modifier =
                Modifier.size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
              timeFormatter(row.time),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
          )
          Text(row.name, style = MaterialTheme.typography.titleSmall)
          val note =
              when {
                row.was != null ->
                    stringResource(
                        Res.string.sort_day_was,
                        timeFormatter(row.was),
                    )
                index == 0 && state.changes -> stringResource(Res.string.sort_day_stays_first)
                else -> null
              }
          note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
      }
    }
  }
  if (state.failed > 0) {
    Text(
        pluralStringResource(Res.plurals.sort_day_failed, state.failed, state.failed),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.error,
    )
  }
  if (state.changes) {
    PrimaryButton(
        onClick = onApply,
        enabled = !state.applying && !state.done,
        modifier = Modifier.fillMaxWidth().testTag(SortDayTestTags.APPLY),
    ) {
      if (state.applying) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
      Text(
          stringResource(
              if (state.failed > 0) Res.string.sort_day_try_again else Res.string.sort_day_apply
          )
      )
    }
  }
}
