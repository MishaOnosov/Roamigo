// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.options

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.ic_trip_edit
import com.swent.roamigo.shared.resources.ic_trip_leave
import com.swent.roamigo.shared.resources.ic_trip_users
import com.swent.roamigo.shared.resources.trip_details_member_count
import com.swent.roamigo.shared.resources.trip_options_edit
import com.swent.roamigo.shared.resources.trip_options_edit_hint
import com.swent.roamigo.shared.resources.trip_options_leave
import com.swent.roamigo.shared.resources.trip_options_leave_hint
import com.swent.roamigo.shared.resources.trip_options_members
import com.swent.roamigo.ui.theme.Spacing
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * What the user may do with the trip as a whole. Each choice closes the sheet first.
 *
 * @param onEdit opens the trip's form; `null` for anyone but the organiser, and once it has ended.
 * @param onMembers opens the members of the trip.
 * @param onLeave asks to confirm leaving the trip; `null` for the organiser.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripOptionsSheet(
    tripName: String,
    memberCount: Int,
    onDismiss: () -> Unit,
    onEdit: (() -> Unit)?,
    onMembers: () -> Unit,
    onLeave: (() -> Unit)?,
) {
  fun closing(action: () -> Unit): () -> Unit = {
    onDismiss()
    action()
  }
  ModalBottomSheet(
      onDismissRequest = onDismiss,
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = MaterialTheme.colorScheme.surface,
  ) {
    TripOptionsContent(
        tripName,
        memberCount,
        onEdit?.let(::closing),
        closing(onMembers),
        onLeave?.let(::closing),
    )
  }
}

/** The options without the sheet around them. */
@Composable
fun TripOptionsContent(
    tripName: String,
    memberCount: Int,
    onEdit: (() -> Unit)?,
    onMembers: () -> Unit,
    onLeave: (() -> Unit)?,
) {
  Column(
      Modifier.fillMaxWidth()
          // The options do not fit a small phone in landscape.
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(bottom = Spacing.extraLarge)
          .testTag(C.Tag.trip_options_sheet)
  ) {
    Text(
        tripName,
        style = MaterialTheme.typography.headlineSmall,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier =
            Modifier.padding(horizontal = Spacing.screenPadding)
                .padding(bottom = Spacing.small)
                .semantics { heading() },
    )
    if (onEdit != null) {
      TripOption(
          Res.drawable.ic_trip_edit,
          Res.string.trip_options_edit,
          stringResource(Res.string.trip_options_edit_hint),
          C.Tag.trip_options_edit,
          onEdit,
      )
    }
    TripOption(
        Res.drawable.ic_trip_users,
        Res.string.trip_options_members,
        pluralStringResource(Res.plurals.trip_details_member_count, memberCount, memberCount),
        C.Tag.trip_options_members,
        onMembers,
    )
    if (onLeave != null) {
      TripOption(
          Res.drawable.ic_trip_leave,
          Res.string.trip_options_leave,
          stringResource(Res.string.trip_options_leave_hint),
          C.Tag.trip_options_leave,
          onLeave,
          destructive = true,
      )
    }
  }
}

@Composable
private fun TripOption(
    icon: DrawableResource,
    title: StringResource,
    hint: String,
    tag: String,
    onClick: () -> Unit,
    destructive: Boolean = false,
) {
  val colors = MaterialTheme.colorScheme
  Row(
      Modifier.fillMaxWidth()
          .heightIn(min = 64.dp)
          .clickable(role = Role.Button, onClick = onClick)
          .testTag(tag)
          .padding(horizontal = Spacing.screenPadding, vertical = Spacing.medium),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Surface(
        Modifier.size(40.dp),
        shape = MaterialTheme.shapes.small,
        color = colors.surfaceVariant,
        contentColor = if (destructive) colors.error else colors.primary,
    ) {
      Box(contentAlignment = Alignment.Center) {
        // The text beside it already says what the option does.
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
      }
    }
    Column {
      Text(
          stringResource(title),
          style = MaterialTheme.typography.titleMedium,
          color = if (destructive) colors.error else colors.onSurface,
      )
      Text(hint, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    }
  }
}
