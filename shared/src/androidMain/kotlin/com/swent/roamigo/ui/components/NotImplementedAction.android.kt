// AI assistance was used for implementation support.
package com.swent.roamigo.ui.components

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.feature_not_implemented
import org.jetbrains.compose.resources.stringResource

/** On Android the message is a short toast. */
@Composable
actual fun rememberNotImplementedAction(): NotImplementedAction {
  val context = LocalContext.current
  val message = stringResource(Res.string.feature_not_implemented)
  val toast = remember(context, message) { Toast.makeText(context, message, Toast.LENGTH_SHORT) }
  return remember(toast) { NotImplementedAction(toast::show) }
}
