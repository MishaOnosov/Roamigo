// AI assistance was used for implementation support.
package com.swent.roamigo.ui.heatmap

import java.util.Locale

internal actual fun englishCountryName(code: String): String? =
    Locale.Builder().setRegion(code).build().getDisplayCountry(Locale.ENGLISH)
