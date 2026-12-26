// AI assistance was used for implementation support.
package com.swent.roamigo.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import kotlin.reflect.KClass

internal actual fun <V : ViewModel> singleViewModelFactory(
    type: KClass<V>,
    create: () -> V,
): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {

      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
        require(modelClass == type) { "Unknown ViewModel class: ${modelClass.simpleName}" }
        return create() as T
      }
    }
