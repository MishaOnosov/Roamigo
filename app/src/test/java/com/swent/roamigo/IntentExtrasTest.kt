// AI assistance was used for implementation support.
package com.swent.roamigo

import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric

/** The activity is open to other apps, so what they put in an intent's extras is dropped. */
@RunWith(AndroidJUnit4::class)
class IntentExtrasTest {
  @Test
  fun extrasOfTheLaunchingIntentAreDropped() {
    val controller = Robolectric.buildActivity(MainActivity::class.java, hostile()).create()

    assertNull(controller.get().intent.extras)
    assertEquals(LINK, controller.get().intent.data)
  }

  @Test
  fun extrasOfALaterIntentAreDropped() {
    val controller = Robolectric.buildActivity(MainActivity::class.java).create()

    var delivered: Intent? = null
    controller.get().addOnNewIntentListener { delivered = it }

    controller.newIntent(hostile())

    assertEquals(LINK, delivered?.data)
    assertNull(delivered?.extras)
  }

  private fun hostile() =
      Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)
          .setAction(Intent.ACTION_VIEW)
          .setData(LINK)
          .putExtra("android-support-nav:controller:deepLinkIds", intArrayOf(1))
          .putExtra("import_file", "/data/anywhere")

  private companion object {
    val LINK: Uri = Uri.parse("roamigo://invite/token")
  }
}
