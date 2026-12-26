// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import com.swent.roamigo.model.time.DateLocale
import com.swent.roamigo.model.time.defaultDateLocale
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.localizedStringForCountryCode

actual val englishDateLocale: DateLocale = DateLocale("en")

@Composable actual fun currentDateLocale(): DateLocale = defaultDateLocale()

@Composable actual fun currentFontScale(): Float = LocalDensity.current.fontScale

actual fun countryName(code: String): String =
    NSLocale.currentLocale.localizedStringForCountryCode(code) ?: code
