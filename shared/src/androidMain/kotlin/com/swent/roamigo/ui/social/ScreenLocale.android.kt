// AI assistance was used for implementation support.
package com.swent.roamigo.ui.social

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import com.swent.roamigo.model.time.DateLocale

@Composable actual fun currentScreenLocale(): DateLocale = LocalConfiguration.current.locales[0]
