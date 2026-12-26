// AI assistance was used for implementation support.
package com.swent.roamigo.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import kotlin.reflect.KClass

/** A factory building only ViewModels of the class [type], with [create]. */
internal expect fun <V : ViewModel> singleViewModelFactory(
    type: KClass<V>,
    create: () -> V,
): ViewModelProvider.Factory
