package com.afquintana.fakegps.domain.usecase

import com.afquintana.fakegps.domain.model.FakeLocation
import com.afquintana.fakegps.domain.repository.MockLocationRepository
import javax.inject.Inject

class StartMockLocationUseCase @Inject constructor(
    private val repository: MockLocationRepository,
) {
    suspend operator fun invoke(location: FakeLocation) = repository.start(location)
}

