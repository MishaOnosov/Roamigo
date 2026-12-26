// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.model.weather

import java.io.IOException

/**
 * The forecast could not be loaded. [cause] tells why when the network failed, and [retryable] says
 * whether asking again soon may work, and [rateLimited] whether the service is refusing for now
 * because it was asked too often.
 */
class WeatherUnavailableException(
    message: String,
    cause: Throwable? = null,
    val retryable: Boolean = false,
    val rateLimited: Boolean = false,
) : IOException(message, cause)
