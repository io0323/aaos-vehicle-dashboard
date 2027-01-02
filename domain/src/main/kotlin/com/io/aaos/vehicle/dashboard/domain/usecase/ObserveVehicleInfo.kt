package com.io.aaos.vehicle.dashboard.domain.usecase

import com.io.aaos.vehicle.dashboard.domain.model.VehicleInfo
import com.io.aaos.vehicle.dashboard.domain.repository.VehicleRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveVehicleInfo @Inject constructor(private val vehicleRepository: VehicleRepository) {
    operator fun invoke(): Flow<VehicleInfo> = vehicleRepository.vehicleInfo
}
