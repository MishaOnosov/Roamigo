// AI assistance was used for implementation support.
package com.swent.roamigo.ui.image

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage

@Composable
actual fun RemoteImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier,
    contentScale: ContentScale,
) {
  AsyncImage(url, contentDescription, modifier, contentScale = contentScale)
}
