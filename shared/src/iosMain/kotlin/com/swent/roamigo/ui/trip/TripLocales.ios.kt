// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import com.swent.roamigo.model.time.DateLocale
import com.swent.roamigo.model.time.defaultDateLocale

actual val englishDateLocale: DateLocale = DateLocale("en")

@Composable actual fun currentDateLocale(): DateLocale = defaultDateLocale()

@Composable actual fun currentFontScale(): Float = LocalDensity.current.fontScale
