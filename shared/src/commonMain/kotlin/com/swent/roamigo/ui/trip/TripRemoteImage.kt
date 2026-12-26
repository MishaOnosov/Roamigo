// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * The image at [url] cropped to fill [modifier], with each platform's own image loader. Unlike
 * `RemoteImage` it reports how the load ended, which the trip screens show.
 *
 * @param errorColor fills the image when it cannot be loaded.
 * @param loadingColor fills it while it loads, when not null.
 * @param crossfadeMillis fades a loaded image in when above zero.
 */
@Composable
expect fun TripRemoteImage(
    url: String?,
    modifier: Modifier,
    errorColor: Color,
    onSuccess: () -> Unit,
    onError: () -> Unit,
    loadingColor: Color? = null,
    crossfadeMillis: Int = 0,
)
