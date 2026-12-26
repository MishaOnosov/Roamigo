// AI assistance was used for implementation support.
package com.swent.roamigo.ui.friends

import androidx.compose.runtime.Composable

/** iOS keeps the screen through rotation, so leaving it is always a real leave. */
@Composable internal actual fun rememberIsChangingConfigurations(): () -> Boolean = { false }
