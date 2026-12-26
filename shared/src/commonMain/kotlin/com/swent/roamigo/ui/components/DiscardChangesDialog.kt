// AI assistance was used for implementation support.
package com.swent.roamigo.ui.components

import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.discard_changes_confirm
import com.swent.roamigo.shared.resources.discard_changes_keep_editing
import org.jetbrains.compose.resources.stringResource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Asks the user whether to leave a form and lose its unsaved draft, with the same Discard and Keep
 * editing buttons in every form.
 *
 * @param title what is discarded, as a question.
 * @param message what the user loses by discarding.
 * @param onDiscard called when the user discards the draft.
 * @param onKeepEditing called when the user goes back to the form, including when the dialog is
 *   dismissed.
 * @param discardTestTag the test tag of the Discard button.
 * @param modifier applied to the dialog.
 */
@Composable
fun DiscardChangesDialog(
    title: String,
    message: String,
    onDiscard: () -> Unit,
    onKeepEditing: () -> Unit,
    discardTestTag: String,
    modifier: Modifier = Modifier,
) {
  DestructiveConfirmationDialog(
      title = title,
      message = message,
      confirmLabel = stringResource(Res.string.discard_changes_confirm),
      dismissLabel = stringResource(Res.string.discard_changes_keep_editing),
      onConfirm = onDiscard,
      onDismiss = onKeepEditing,
      confirmTestTag = discardTestTag,
      modifier = modifier,
  )
}
