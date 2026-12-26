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
import com.swent.roamigo.shared.resources.home_ic_history
import com.swent.roamigo.shared.resources.trips_history
import com.swent.roamigo.ui.components.markNotImplemented
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** Button that opens the user's completed trip history. */
@Composable
fun HistoryButton(onClick: () -> Unit) {
  TextButton(
      onClick = onClick,
      modifier =
          Modifier.markNotImplemented(onClick).semantics { testTag = C.Tag.trips_history_button },
  ) {
    Icon(
        imageVector = vectorResource(Res.drawable.home_ic_history),
        contentDescription = null,
    )
    Spacer(modifier = Modifier.width(4.dp))
    Text(stringResource(Res.string.trips_history))
  }
}
