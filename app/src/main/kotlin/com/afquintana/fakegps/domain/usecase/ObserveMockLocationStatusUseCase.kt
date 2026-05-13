package com.afquintana.fakegps.domain.usecase

import com.afquintana.fakegps.domain.repository.MockLocationRepository
import javax.inject.Inject

class ObserveMockLocationStatusUseCase @Inject constructor(
    private val repository: MockLocationRepository,
) {
    operator fun invoke() = repository.status
}

