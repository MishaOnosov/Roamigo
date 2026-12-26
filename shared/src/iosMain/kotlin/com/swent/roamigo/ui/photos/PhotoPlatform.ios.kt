// AI assistance was used for implementation support.
package com.swent.roamigo.ui.photos

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.swent.roamigo.model.photo.PhotoFile
import com.swent.roamigo.model.photo.TripPhoto
import com.swent.roamigo.model.time.DateLocale
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.dateWithTimeIntervalSince1970

@Composable
internal actual fun TripPhotoImage(
    photo: TripPhoto,
    contentDescription: String?,
    modifier: Modifier,
    contentScale: ContentScale,
) {
  AsyncImage(photo.image, contentDescription, modifier, contentScale = contentScale)
}

@Composable
internal actual fun PhotoFileImage(
    file: PhotoFile,
    contentDescription: String?,
    modifier: Modifier,
    alpha: Float,
) {
  AsyncImage(
      file.path,
      contentDescription,
      modifier,
      contentScale = ContentScale.Crop,
      alpha = alpha,
  )
}

private fun date(millis: Long) = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)

internal actual fun photoTimeText(millis: Long): String =
    NSDateFormatter()
        .also {
          it.dateStyle = NSDateFormatterNoStyle
          it.timeStyle = NSDateFormatterShortStyle
        }
        .stringFromDate(date(millis))

internal actual fun photoDateTimeText(millis: Long, locale: DateLocale): String =
    NSDateFormatter()
        .also {
          it.locale = locale.platform
          it.dateStyle = NSDateFormatterMediumStyle
          it.timeStyle = NSDateFormatterShortStyle
        }
        .stringFromDate(date(millis))

internal actual fun localizedDatePattern(locale: DateLocale, skeleton: String): String =
    NSDateFormatter.dateFormatFromTemplate(skeleton, 0u, locale.platform) ?: skeleton
