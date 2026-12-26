// AI assistance was used for implementation support.
package com.swent.roamigo.ui.photos

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.swent.roamigo.model.photo.PhotoFile
import com.swent.roamigo.model.photo.TripPhoto
import com.swent.roamigo.model.time.DateLocale

/** An uploaded photo, decoded at the size it is shown, and kept in memory under its id. */
@Composable
internal expect fun TripPhotoImage(
    photo: TripPhoto,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
)

/** The photo in [file], cropped to fill its space. */
@Composable
internal expect fun PhotoFileImage(
    file: PhotoFile,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
)

/** The time of [millis], in the user's format. */
internal expect fun photoTimeText(millis: Long): String

/** The date and time of [millis], as [locale] writes them. */
internal expect fun photoDateTimeText(millis: Long, locale: DateLocale): String

/** The pattern [locale] uses to write the date fields named by [skeleton], such as "yMMMd". */
internal expect fun localizedDatePattern(locale: DateLocale, skeleton: String): String

/** The time a photo was taken, in the user's format. */
internal fun TripPhoto.takenAtText(): String = photoTimeText(takenAtMillis)
