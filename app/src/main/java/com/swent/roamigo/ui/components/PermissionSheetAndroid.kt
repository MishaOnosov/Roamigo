// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

/** [PermissionSheet] with its text taken from Android string resources. */
@Composable
fun PermissionSheet(
    sheetTag: String,
    @StringRes title: Int,
    @StringRes description: Int,
    @StringRes primaryText: Int,
    primaryTag: String,
    onPrimary: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    @StringRes secondaryText: Int? = null,
    secondaryTag: String? = null,
) {
  PermissionSheet(
      sheetTag = sheetTag,
      title = stringResource(title),
      description = stringResource(description),
      primaryText = stringResource(primaryText),
      primaryTag = primaryTag,
      onPrimary = onPrimary,
      onDismiss = onDismiss,
      modifier = modifier,
      secondaryText = secondaryText?.let { stringResource(it) },
      secondaryTag = secondaryTag,
  )
}

/** [PermissionSheetContent] with its text taken from Android string resources. */
@Composable
fun PermissionSheetContent(
    sheetTag: String,
    @StringRes title: Int,
    @StringRes description: Int,
    @StringRes primaryText: Int,
    primaryTag: String,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit,
    modifier: Modifier = Modifier,
    @StringRes secondaryText: Int? = null,
    secondaryTag: String? = null,
) {
  PermissionSheetContent(
      sheetTag = sheetTag,
      title = stringResource(title),
      description = stringResource(description),
      primaryText = stringResource(primaryText),
      primaryTag = primaryTag,
      onPrimary = onPrimary,
      onSecondary = onSecondary,
      modifier = modifier,
      secondaryText = secondaryText?.let { stringResource(it) },
      secondaryTag = secondaryTag,
  )
}
