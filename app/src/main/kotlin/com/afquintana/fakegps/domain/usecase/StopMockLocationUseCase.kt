package com.afquintana.fakegps.domain.usecase

import com.afquintana.fakegps.domain.repository.MockLocationRepository
import javax.inject.Inject

class StopMockLocationUseCase @Inject constructor(
    private val repository: MockLocationRepository,
) {
    suspend operator fun invoke() = repository.stop()
}

