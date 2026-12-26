// AI assistance was used for implementation support.
package com.swent.roamigo.shared

import com.swent.roamigo.model.trip.inviting.InvitationLinks
import kotlinx.coroutines.flow.MutableStateFlow

/** An invitation link the app was opened with, held until the user is signed in. */
internal object IosLinks {
  val invitationToken = MutableStateFlow<String?>(null)

  /** Keeps the token of an invitation link. A link of any other kind is ignored. */
  fun open(url: String) {
    val prefix = "${InvitationLinks.SCHEME}://${InvitationLinks.HOST}/"
    if (url.startsWith(prefix, ignoreCase = true)) {
      invitationToken.value = InvitationLinks.tokenFrom(url)
    }
  }
}
