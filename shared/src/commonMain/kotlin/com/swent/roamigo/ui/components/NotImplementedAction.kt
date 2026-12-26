// AI assistance was used for implementation support.
package com.swent.roamigo.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics

/** Identifies placeholder actions without replacing their existing test tags. */
val NotImplemented = SemanticsPropertyKey<Boolean>("notImplemented")

/** Marks only placeholder callbacks, so connecting a real action also removes the marker. */
fun Modifier.markNotImplemented(action: Any?): Modifier =
    if (action is NotImplementedAction) semantics { this[NotImplemented] = true } else this

/**
 * Tells the user that an action is not available yet, so a visible button never does nothing
 * silently. [showMessage] shows that message the way the platform does.
 */
class NotImplementedAction(private val showMessage: () -> Unit) : () -> Unit, (Any?) -> Unit {
  override fun invoke() = showMessage()

  override fun invoke(p1: Any?) = showMessage()
}

/** Gives unfinished actions visible feedback until their real callback is connected. */
@Composable expect fun rememberNotImplementedAction(): NotImplementedAction
