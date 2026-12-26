// AI assistance was used for implementation support.
package com.swent.roamigo.ui.photos

import android.text.format.DateFormat as AndroidDateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.swent.roamigo.model.photo.PhotoFile
import com.swent.roamigo.model.photo.TripPhoto
import com.swent.roamigo.model.time.DateLocale
import java.nio.ByteBuffer
import java.text.DateFormat
import java.util.Date

@Composable
internal actual fun TripPhotoImage(
    photo: TripPhoto,
    contentDescription: String?,
    modifier: Modifier,
    contentScale: ContentScale,
) {
  val context = LocalContext.current
  val request =
      remember(photo.id) {
        ImageRequest.Builder(context)
            .data(ByteBuffer.wrap(photo.image))
            // Bytes have no name of their own, so without a key the photo would be decoded again
            // each time it scrolls back into view.
            .memoryCacheKey("trip-photo-${photo.id}")
            .build()
      }
  AsyncImage(
      model = request,
      contentDescription = contentDescription,
      modifier = modifier,
      contentScale = contentScale,
  )
}

@Composable
internal actual fun PhotoFileImage(
    file: PhotoFile,
    contentDescription: String?,
    modifier: Modifier,
    alpha: Float,
) {
  AsyncImage(
      model = file,
      contentDescription = contentDescription,
      modifier = modifier,
      contentScale = ContentScale.Crop,
      alpha = alpha,
  )
}

internal actual fun photoTimeText(millis: Long): String =
    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(millis))

internal actual fun photoDateTimeText(millis: Long, locale: DateLocale): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale).format(Date(millis))

internal actual fun localizedDatePattern(locale: DateLocale, skeleton: String): String =
    AndroidDateFormat.getBestDateTimePattern(locale, skeleton)
