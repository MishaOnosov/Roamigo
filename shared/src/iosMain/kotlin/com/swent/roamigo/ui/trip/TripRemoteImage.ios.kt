// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade

@Composable
actual fun TripRemoteImage(
    url: String?,
    modifier: Modifier,
    errorColor: Color,
    onSuccess: () -> Unit,
    onError: () -> Unit,
    loadingColor: Color?,
    crossfadeMillis: Int,
) {
  val request = ImageRequest.Builder(LocalPlatformContext.current).data(url)
  if (crossfadeMillis > 0) request.crossfade(crossfadeMillis)
  val error = ColorPainter(errorColor)
  val loading = loadingColor?.let { ColorPainter(it) }
  AsyncImage(
      model = request.build(),
      contentDescription = null,
      modifier = modifier,
      placeholder = loading,
      error = error,
      fallback = error,
      contentScale = ContentScale.Crop,
      onSuccess = { onSuccess() },
      onError = { onError() },
  )
}
