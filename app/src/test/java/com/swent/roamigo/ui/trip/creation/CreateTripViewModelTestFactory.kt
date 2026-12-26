// Test-only factory for the SavedStateHandle constructor reserved for tests.
package com.swent.roamigo.ui.trip.creation

import androidx.lifecycle.SavedStateHandle
import com.swent.roamigo.model.destination.DestinationRepository
import com.swent.roamigo.model.trip.TripRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.TimeZone

internal fun createTestCreateTripViewModel(
    repository: TripRepository,
    zoneId: TimeZone = TimeZone.currentSystemDefault(),
    destinationRepository: DestinationRepository,
    requestDispatcher: CoroutineDispatcher = Dispatchers.IO,
    savedStateHandle: SavedStateHandle = SavedStateHandle(),
): CreateTripViewModel =
    CreateTripViewModel(
        repository,
        zoneId,
        destinationRepository,
        requestDispatcher,
        savedStateHandle,
    )
