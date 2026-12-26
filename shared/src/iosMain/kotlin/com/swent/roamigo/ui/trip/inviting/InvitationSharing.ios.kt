// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.inviting

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.Foundation.NSDate
import platform.Foundation.dateWithTimeIntervalSinceNow
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIPasteboard
import platform.UIKit.UIPasteboardOptionExpirationDate
import platform.UIKit.UIPasteboardOptionLocalOnly
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.popoverPresentationController

private const val PLAIN_TEXT = "public.utf8-plain-text"
private const val CODE_LIFETIME_SECONDS = 600.0

@Composable
actual fun rememberInvitationSharing(): InvitationSharing = remember { IosInvitationSharing }

/** iOS has its own share sheet, which also offers copying, and no toast after a copy. */
private object IosInvitationSharing : InvitationSharing {
  @OptIn(ExperimentalForeignApi::class)
  override fun share(message: String, title: String) {
    var presenter: UIViewController =
        UIApplication.sharedApplication.windows
            .filterIsInstance<UIWindow>()
            .firstOrNull { it.isKeyWindow() }
            ?.rootViewController ?: return
    // The invite sheet may already be presented above the root.
    while (true) presenter = presenter.presentedViewController ?: break
    val activity = UIActivityViewController(listOf(message), null)
    // An iPad shows the share sheet as a popover, which needs somewhere to point at.
    activity.popoverPresentationController?.let { popover ->
      popover.sourceView = presenter.view
      presenter.view.bounds.useContents {
        popover.sourceRect =
            platform.CoreGraphics.CGRectMake(size.width / 2, size.height / 2, 0.0, 0.0)
      }
    }
    presenter.presentViewController(activity, animated = true, completion = null)
  }

  override fun copyCode(token: String, label: String, copied: String) {
    // Once codes are real, one lets its holder join the trip: it stays on this iPhone, briefly.
    UIPasteboard.generalPasteboard.setItems(
        listOf(mapOf(PLAIN_TEXT to token)),
        options =
            mapOf(
                UIPasteboardOptionLocalOnly to true,
                UIPasteboardOptionExpirationDate to
                    NSDate.dateWithTimeIntervalSinceNow(CODE_LIFETIME_SECONDS),
            ),
    )
  }
}
