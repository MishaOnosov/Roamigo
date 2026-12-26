// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.photos

import androidx.compose.runtime.Composable
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.camera_blocked_description
import com.swent.roamigo.shared.resources.camera_blocked_open_settings
import com.swent.roamigo.shared.resources.camera_blocked_title
import com.swent.roamigo.shared.resources.camera_denied_description
import com.swent.roamigo.shared.resources.camera_denied_got_it
import com.swent.roamigo.shared.resources.camera_denied_title
import com.swent.roamigo.shared.resources.camera_rationale_continue
import com.swent.roamigo.shared.resources.camera_rationale_description
import com.swent.roamigo.shared.resources.camera_rationale_not_now
import com.swent.roamigo.shared.resources.camera_rationale_title
import com.swent.roamigo.ui.components.PermissionSheet
import org.jetbrains.compose.resources.stringResource

/**
 * The sheet matching [step], or nothing for [CameraStep.NONE].
 *
 * @param onContinue the user agreed to be asked for the camera permission.
 * @param onOpenSettings the user wants to allow the camera in the app's settings.
 * @param onDismiss the user closed the sheet without choosing anything.
 */
@Composable
fun CameraPermissionSheet(
    step: CameraStep,
    onContinue: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
  when (step) {
    CameraStep.NONE -> Unit
    CameraStep.RATIONALE ->
        PermissionSheet(
            sheetTag = PhotosTestTags.camera_rationale_sheet,
            title = stringResource(Res.string.camera_rationale_title),
            description = stringResource(Res.string.camera_rationale_description),
            primaryText = stringResource(Res.string.camera_rationale_continue),
            primaryTag = PhotosTestTags.camera_rationale_continue,
            onPrimary = onContinue,
            secondaryText = stringResource(Res.string.camera_rationale_not_now),
            secondaryTag = PhotosTestTags.camera_rationale_not_now,
            onDismiss = onDismiss,
        )
    CameraStep.DENIED ->
        PermissionSheet(
            sheetTag = PhotosTestTags.camera_denied_sheet,
            title = stringResource(Res.string.camera_denied_title),
            description = stringResource(Res.string.camera_denied_description),
            primaryText = stringResource(Res.string.camera_denied_got_it),
            primaryTag = PhotosTestTags.camera_denied_got_it,
            onPrimary = onDismiss,
            onDismiss = onDismiss,
        )
    CameraStep.BLOCKED ->
        PermissionSheet(
            sheetTag = PhotosTestTags.camera_blocked_sheet,
            title = stringResource(Res.string.camera_blocked_title),
            description = stringResource(Res.string.camera_blocked_description),
            primaryText = stringResource(Res.string.camera_blocked_open_settings),
            primaryTag = PhotosTestTags.camera_blocked_open_settings,
            onPrimary = onOpenSettings,
            secondaryText = stringResource(Res.string.camera_rationale_not_now),
            secondaryTag = PhotosTestTags.camera_blocked_not_now,
            onDismiss = onDismiss,
        )
  }
}
