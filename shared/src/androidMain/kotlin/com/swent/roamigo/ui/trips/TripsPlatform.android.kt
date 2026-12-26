// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trips

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.swent.roamigo.model.time.DateLocale
import com.swent.roamigo.ui.components.PHOTO_FADE_IN_MILLIS
import java.util.Locale

@Composable
internal actual fun homeScreenHeightDp(): Int = LocalConfiguration.current.screenHeightDp

@Composable
internal actual fun homeDisplayLocale(): DateLocale = LocalConfiguration.current.locales[0]

internal actual val TRIPS_HOME_LOCALE: DateLocale = Locale.ENGLISH

internal actual fun homeDatePattern(skeleton: String, locale: DateLocale): String =
    DateFormat.getBestDateTimePattern(locale, skeleton)

@Composable
internal actual fun HomeHeroPhoto(
    url: String,
    modifier: Modifier,
    onSuccess: () -> Unit,
    onError: () -> Unit,
) {
  AsyncImage(
      model =
          ImageRequest.Builder(LocalContext.current)
              .data(url)
              .crossfade(PHOTO_FADE_IN_MILLIS)
              .build(),
      contentDescription = null,
      modifier = modifier,
      contentScale = ContentScale.Crop,
      onSuccess = { onSuccess() },
      onError = { onError() },
  )
}
