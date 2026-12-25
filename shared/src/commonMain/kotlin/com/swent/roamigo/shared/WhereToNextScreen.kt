// AI assistance was used for implementation support.
package com.swent.roamigo.shared

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.city_lisbon
import com.swent.roamigo.shared.resources.create_trip_continue
import com.swent.roamigo.shared.resources.create_trip_destination_hint
import com.swent.roamigo.shared.resources.create_trip_title
import com.swent.roamigo.shared.resources.destination_popular_title
import com.swent.roamigo.shared.resources.search_empty
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The first step of a new trip, as in the Android app, over sample cities. */
@Composable
fun WhereToNextScreen() = RoamigoTheme {
  var query by rememberSaveable { mutableStateOf("") }
  var chosen by rememberSaveable { mutableStateOf<String?>(null) }
  val focus = LocalFocusManager.current
  val cities = SampleCities.matching(query)

  Box(Modifier.fillMaxSize()) {
    Image(
        painterResource(Res.drawable.city_lisbon),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
    )
    Box(Modifier.fillMaxSize().background(photoShade))
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
        verticalArrangement = Arrangement.Bottom,
    ) {
      Column(
          Modifier.padding(horizontal = 24.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Text(
            stringResource(Res.string.create_trip_title),
            style = MaterialTheme.typography.displayLarge,
            color = Color.White,
            modifier = Modifier.semantics { heading() },
        )
        TextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(Res.string.create_trip_destination_hint)) },
            singleLine = true,
            shape = CircleShape,
            colors =
                TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
        )
        Text(
            stringResource(Res.string.destination_popular_title),
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
        )
      }
      Spacer(Modifier.height(12.dp))
      if (cities.isEmpty()) {
        Text(
            stringResource(Res.string.search_empty),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 24.dp).height(200.dp),
        )
      } else {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 24.dp),
        ) {
          items(cities, key = { it.name }) { city ->
            CityCard(city, selected = chosen == city.name) {
              chosen = city.name.takeUnless { it == chosen }
            }
          }
        }
      }
      Button(
          onClick = { focus.clearFocus() },
          enabled = chosen != null,
          shape = CircleShape,
          colors =
              ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.secondary,
                  contentColor = MaterialTheme.colorScheme.onSecondary,
                  disabledContainerColor = Color.White.copy(alpha = 0.2f),
                  disabledContentColor = Color.White,
              ),
          modifier = Modifier.fillMaxWidth().padding(24.dp).heightIn(min = 60.dp),
      ) {
        Text(
            stringResource(Res.string.create_trip_continue),
            style = MaterialTheme.typography.titleMedium,
        )
      }
    }
  }
}

@Composable
private fun CityCard(city: City, selected: Boolean, onClick: () -> Unit) {
  val shape = RoundedCornerShape(24.dp)
  Box(
      Modifier.size(width = 132.dp, height = 200.dp)
          .clip(shape)
          .then(
              if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.secondary, shape)
              else Modifier
          )
          .selectable(selected = selected, role = Role.Checkbox, onClick = onClick)
  ) {
    Image(
        painterResource(city.photo),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
    )
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)))
    Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
      Text(city.name, color = Color.White, style = MaterialTheme.typography.titleSmall)
      Text(city.country, color = Color.White, style = MaterialTheme.typography.labelSmall)
    }
  }
}
