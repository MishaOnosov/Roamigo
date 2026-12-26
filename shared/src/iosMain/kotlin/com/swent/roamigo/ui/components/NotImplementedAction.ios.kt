// AI assistance was used for implementation support.
package com.swent.roamigo.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.feature_not_implemented
import org.jetbrains.compose.resources.stringResource
import platform.UIKit.UIAlertController
import platform.UIKit.UIAlertControllerStyleAlert
import platform.UIKit.UIApplication
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.NSEC_PER_SEC
import platform.darwin.dispatch_after
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_time

/** iOS has no toast, so the message is an alert that closes itself. */
@Composable
actual fun rememberNotImplementedAction(): NotImplementedAction {
  val message = stringResource(Res.string.feature_not_implemented)
  return remember(message) { NotImplementedAction { showBriefly(message) } }
}

private fun showBriefly(message: String) {
  var presenter = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return
  while (true) presenter = presenter.presentedViewController ?: break
  // A second tap while the message is up must not stack another alert on it.
  if (presenter is UIAlertController) return
  val alert =
      UIAlertController.alertControllerWithTitle(null, message, UIAlertControllerStyleAlert)
  presenter.presentViewController(alert, animated = true) {
    val delay = dispatch_time(DISPATCH_TIME_NOW, 2L * NSEC_PER_SEC.toLong())
    dispatch_after(delay, dispatch_get_main_queue()) {
      alert.dismissViewControllerAnimated(true, completion = null)
    }
  }
}
