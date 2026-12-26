// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trips.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.home_ic_group_add
import com.swent.roamigo.shared.resources.home_join_with_code
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** Button that asks for an invitation link or code, to join someone else's trip. */
@Composable
fun JoinTripButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
  TextButton(
      onClick = onClick,
      modifier = modifier.semantics { testTag = C.Tag.trips_join_button },
  ) {
    Icon(imageVector = vectorResource(Res.drawable.home_ic_group_add), contentDescription = null)
    Spacer(modifier = Modifier.width(4.dp))
    Text(stringResource(Res.string.home_join_with_code))
  }
}
