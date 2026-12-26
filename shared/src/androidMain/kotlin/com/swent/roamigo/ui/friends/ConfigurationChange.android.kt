// AI assistance was used for implementation support.
package com.swent.roamigo.ui.friends

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberIsChangingConfigurations(): () -> Boolean {
  val context = LocalContext.current
  return {
    generateSequence(context) { (it as? ContextWrapper)?.baseContext }
        .filterIsInstance<Activity>()
        .firstOrNull()
        ?.isChangingConfigurations == true
  }
}
