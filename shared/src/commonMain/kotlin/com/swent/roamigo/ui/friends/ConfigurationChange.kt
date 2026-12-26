// AI assistance was used for implementation support.
package com.swent.roamigo.ui.friends

import androidx.compose.runtime.Composable

/**
 * Returns a check for whether the screen is being torn down only to be recreated, as on an Android
 * rotation, so that leaving it then is not mistaken for the user leaving it.
 */
@Composable internal expect fun rememberIsChangingConfigurations(): () -> Boolean
