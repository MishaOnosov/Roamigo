// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import com.swent.roamigo.model.time.DateLocale
import java.util.Locale

actual val englishDateLocale: DateLocale = Locale.ENGLISH

@Composable actual fun currentDateLocale(): DateLocale = LocalConfiguration.current.locales[0]

@Composable actual fun currentFontScale(): Float = LocalConfiguration.current.fontScale

actual fun countryName(code: String): String =
    Locale.Builder().setRegion(code).build().displayCountry
