// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.inviting

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The Material icon of the join screen, with the path data of `material-icons-extended`. */
object InvitingIcons {
  val FilledLock: ImageVector by lazy {
    ImageVector.Builder("FilledLock", 24.dp, 24.dp, 24f, 24f)
        .addPath(
            addPathNodes(
                "M18 8h-1V6c0 -2.76 -2.24 -5 -5 -5S7 3.24 7 6v2H6c-1.1 0 -2 0.9 -2 2v10c0 1.1 0.9 2 2 2h12c1.1 0 2 -0.9 2 -2V10c0 -1.1 -0.9 -2 -2 -2zM12 17c-1.1 0 -2 -0.9 -2 -2s0.9 -2 2 -2s2 0.9 2 2s-0.9 2 -2 2zM15.1 8H8.9V6c0 -1.71 1.39 -3.1 3.1 -3.1c1.71 0 3.1 1.39 3.1 3.1v2z"
            ),
            fill = SolidColor(Color.Black),
        )
        .build()
  }
}
