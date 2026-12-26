// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.inviting

import androidx.compose.runtime.Composable

/** Hands an invitation to the system: its share sheet and its clipboard. */
interface InvitationSharing {
  /** Offers [message] to another app. [title] heads the chooser where the system shows one. */
  fun share(message: String, title: String)

  /**
   * Copies the invitation code [token], named [label], and says [copied] where the system does not
   * confirm a copy itself.
   */
  fun copyCode(token: String, label: String, copied: String)
}

/** The way this platform shares invitations. */
@Composable expect fun rememberInvitationSharing(): InvitationSharing
