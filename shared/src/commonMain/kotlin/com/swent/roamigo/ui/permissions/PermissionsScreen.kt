// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.permissions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.home_ic_bell
import com.swent.roamigo.shared.resources.home_ic_camera
import com.swent.roamigo.shared.resources.home_ic_pin
import com.swent.roamigo.shared.resources.home_ic_users
import com.swent.roamigo.shared.resources.permissions_camera_description
import com.swent.roamigo.shared.resources.permissions_camera_title
import com.swent.roamigo.shared.resources.permissions_continue
import com.swent.roamigo.shared.resources.permissions_description
import com.swent.roamigo.shared.resources.permissions_location_description
import com.swent.roamigo.shared.resources.permissions_location_title
import com.swent.roamigo.shared.resources.permissions_members_description
import com.swent.roamigo.shared.resources.permissions_members_title
import com.swent.roamigo.shared.resources.permissions_notifications_description
import com.swent.roamigo.shared.resources.permissions_notifications_title
import com.swent.roamigo.shared.resources.permissions_title
import com.swent.roamigo.ui.components.InfoRow
import com.swent.roamigo.ui.components.PrimaryButton
import com.swent.roamigo.ui.theme.Spacing
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

// Informational only: Roamigo requests each permission in context, never up front.
private val permissionRows =
    listOf(
        Triple(
            Res.drawable.home_ic_pin,
            Res.string.permissions_location_title,
            Res.string.permissions_location_description,
        ),
        Triple(
            Res.drawable.home_ic_camera,
            Res.string.permissions_camera_title,
            Res.string.permissions_camera_description,
        ),
        Triple(
            Res.drawable.home_ic_bell,
            Res.string.permissions_notifications_title,
            Res.string.permissions_notifications_description,
        ),
        Triple(
            Res.drawable.home_ic_users,
            Res.string.permissions_members_title,
            Res.string.permissions_members_description,
        ),
    )

/**
 * Explains which permissions the app may ask for and that it asks for each one only when a feature
 * needs it, then lets the user continue.
 */
@Composable
fun PermissionsScreen(onContinue: () -> Unit, modifier: Modifier = Modifier) {
  Column(
      modifier = modifier.fillMaxSize().padding(Spacing.screenPadding),
      verticalArrangement = Arrangement.spacedBy(Spacing.medium),
  ) {
    // Only the content scrolls, so the button stays reachable with large fonts or small screens.
    Column(
        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
      Text(
          stringResource(Res.string.permissions_title),
          modifier = Modifier.testTag(C.Tag.permissions_title),
          style = MaterialTheme.typography.headlineMedium,
      )
      Text(
          stringResource(Res.string.permissions_description),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      permissionRows.forEach { (icon, title, subtitle) ->
        InfoRow(
            painterResource(icon),
            stringResource(title),
            stringResource(subtitle),
            Modifier.testTag(C.Tag.permissions_row),
        )
      }
    }
    PrimaryButton(
        onClick = onContinue,
        modifier = Modifier.fillMaxWidth().testTag(C.Tag.permissions_continue),
    ) {
      Text(stringResource(Res.string.permissions_continue))
    }
  }
}
