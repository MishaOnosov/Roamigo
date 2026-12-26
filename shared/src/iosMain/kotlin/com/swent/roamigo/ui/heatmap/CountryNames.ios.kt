// AI assistance was used for implementation support.
package com.swent.roamigo.ui.heatmap

import platform.Foundation.NSLocale
import platform.Foundation.localizedStringForCountryCode

internal actual fun englishCountryName(code: String): String? =
    NSLocale(localeIdentifier = "en").localizedStringForCountryCode(code)
