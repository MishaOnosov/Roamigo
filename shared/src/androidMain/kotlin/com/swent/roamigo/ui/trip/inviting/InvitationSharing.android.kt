// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.inviting

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberInvitationSharing(): InvitationSharing {
  val context = LocalContext.current
  return remember(context) { AndroidInvitationSharing(context) }
}

private class AndroidInvitationSharing(private val context: Context) : InvitationSharing {
  override fun share(message: String, title: String) {
    val send =
        Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          putExtra(Intent.EXTRA_TEXT, message)
        }
    // The chooser always resolves, even with no app to share to; the system then says so itself and
    // the code stays on screen to copy.
    context.startActivity(Intent.createChooser(send, title))
  }

  override fun copyCode(token: String, label: String, copied: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    val clip = ClipData.newPlainText(label, token)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      // The code lets anyone join the trip, so the clipboard preview and keyboards should not show
      // it.
      clip.description.extras =
          PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
    }
    clipboard.setPrimaryClip(clip)
    // Android 13 and later confirms a copy itself.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
      Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
    }
  }
}
