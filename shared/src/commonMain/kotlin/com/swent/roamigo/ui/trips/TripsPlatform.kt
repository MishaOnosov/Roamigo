// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trips

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.swent.roamigo.model.time.DateLocale

/**
 * Called while a dark photo is behind the status bar. The Android app supplies the light status bar
 * icons; without it nothing changes.
 */
val LocalPhotoStatusBar = staticCompositionLocalOf<@Composable () -> Unit> { {} }

/** The height of the window in dp. */
@Composable internal expect fun homeScreenHeightDp(): Int

/** The locale the screen is shown in. */
@Composable internal expect fun homeDisplayLocale(): DateLocale

/**
 * Locale of the dates on the Trips home. The greeting and the "Day" label are written in English
 * here, so the dates match them.
 */
internal expect val TRIPS_HOME_LOCALE: DateLocale

/** The pattern [locale] writes [skeleton] with, such as "EEE". */
internal expect fun homeDatePattern(skeleton: String, locale: DateLocale): String

/** The destination photo of the main trip card, which fades in and reports how loading went. */
@Composable
internal expect fun HomeHeroPhoto(
    url: String,
    modifier: Modifier,
    onSuccess: () -> Unit,
    onError: () -> Unit,
)
