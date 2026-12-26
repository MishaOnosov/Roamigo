// AI assistance was used for implementation support.
// The parts of iOS the app hands over to: settings, Maps, the share sheet and alerts.
package com.swent.roamigo.device

import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIAlertAction
import platform.UIKit.UIAlertActionStyleDefault
import platform.UIKit.UIAlertController
import platform.UIKit.UIAlertControllerStyleAlert
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.popoverPresentationController

/** The screen on top, which a system screen or alert is shown from. */
internal fun topViewController(): UIViewController? {
  val window =
      UIApplication.sharedApplication.windows.filterIsInstance<UIWindow>().firstOrNull {
        it.isKeyWindow()
      }
  var top = window?.rootViewController
  while (true) top = top?.presentedViewController ?: return top
}

private fun open(url: NSURL) {
  UIApplication.sharedApplication.openURL(url, emptyMap<Any?, Any>(), null)
}

/** Opens this app's page in the Settings app, where its permissions are changed. */
fun openAppSettings() {
  NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let(::open)
}

/** Opens Apple Maps with the way to the place at [latitude] and [longitude]. */
fun openDirections(latitude: Double, longitude: Double) {
  NSURL.URLWithString("https://maps.apple.com/?daddr=$latitude,$longitude")?.let(::open)
}

/** Shows the system share sheet for [text]. */
fun shareText(text: String) {
  val presenter = topViewController() ?: return
  val sheet = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
  // An iPad shows the sheet as a popover, which crashes without something to point from.
  sheet.popoverPresentationController?.sourceView = presenter.view
  presenter.presentViewController(sheet, animated = true, completion = null)
}

/** Tells the user [message] in an alert with one button, labelled [dismiss]. */
internal fun showMessage(message: String, dismiss: String) {
  val alert =
      UIAlertController.alertControllerWithTitle(null, message, UIAlertControllerStyleAlert)
  alert.addAction(UIAlertAction.actionWithTitle(dismiss, UIAlertActionStyleDefault, null))
  topViewController()?.presentViewController(alert, animated = true, completion = null)
}
