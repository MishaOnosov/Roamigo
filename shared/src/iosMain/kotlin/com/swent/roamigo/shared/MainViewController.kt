// AI assistance was used for implementation support.
package com.swent.roamigo.shared

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** The screen the iOS app shows, wrapped for UIKit. */
fun MainViewController(): UIViewController = ComposeUIViewController { RoamigoIosApp() }

/** Called by the Swift app for every URL it is opened with. */
fun openLink(url: String) = IosLinks.open(url)
