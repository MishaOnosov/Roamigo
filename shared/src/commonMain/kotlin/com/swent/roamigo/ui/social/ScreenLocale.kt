// AI assistance was used for implementation support.
package com.swent.roamigo.ui.social

import androidx.compose.runtime.Composable
import com.swent.roamigo.model.time.DateLocale

/** The locale the screen is shown in, followed when it changes where the platform reports it. */
@Composable expect fun currentScreenLocale(): DateLocale
