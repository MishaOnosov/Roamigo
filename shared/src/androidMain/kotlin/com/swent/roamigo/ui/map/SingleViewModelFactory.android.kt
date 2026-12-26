// AI assistance was used for implementation support.
package com.swent.roamigo.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import kotlin.reflect.KClass

internal actual fun <V : ViewModel> singleViewModelFactory(
    type: KClass<V>,
    create: () -> V,
): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {

      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(type.java)) {
          "Unknown ViewModel class: ${modelClass.name}"
        }
        return create() as T
      }
    }
