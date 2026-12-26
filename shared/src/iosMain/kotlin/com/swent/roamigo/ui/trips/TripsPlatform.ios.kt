// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trips

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.swent.roamigo.model.time.DateLocale
import com.swent.roamigo.model.time.defaultDateLocale
import com.swent.roamigo.ui.components.PHOTO_FADE_IN_MILLIS
import platform.Foundation.NSDateFormatter

@Composable
internal actual fun homeScreenHeightDp(): Int {
  val height = LocalWindowInfo.current.containerSize.height
  return with(LocalDensity.current) { height.toDp().value.toInt() }
}

@Composable internal actual fun homeDisplayLocale(): DateLocale = defaultDateLocale()

internal actual val TRIPS_HOME_LOCALE: DateLocale = DateLocale("en")

internal actual fun homeDatePattern(skeleton: String, locale: DateLocale): String =
    NSDateFormatter.dateFormatFromTemplate(skeleton, options = 0u, locale = locale.platform)
        ?: skeleton

@Composable
internal actual fun HomeHeroPhoto(
    url: String,
    modifier: Modifier,
    onSuccess: () -> Unit,
    onError: () -> Unit,
) {
  AsyncImage(
      model =
          ImageRequest.Builder(LocalPlatformContext.current)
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
