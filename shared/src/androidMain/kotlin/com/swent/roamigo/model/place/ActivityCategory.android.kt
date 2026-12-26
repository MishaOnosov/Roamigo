// AI assistance was used for implementation support.
package com.swent.roamigo.model.place

import java.text.Normalizer

actual fun decomposed(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD)
