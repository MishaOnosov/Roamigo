// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.runtime.Composable
import com.swent.roamigo.model.time.DateLocale

/** The locale of the English sentences of the trip screens. */
expect val englishDateLocale: DateLocale

/** The locale the screen is shown in, which follows a change of the device language. */
@Composable expect fun currentDateLocale(): DateLocale

/** How much the user enlarged text. */
@Composable expect fun currentFontScale(): Float

/** The name of the country [code] in the language of the device. */
expect fun countryName(code: String): String
