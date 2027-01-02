package com.io.aaos.vehicle.dashboard.domain.usecase

import com.io.aaos.vehicle.dashboard.domain.model.VehicleInfo
import com.io.aaos.vehicle.dashboard.domain.repository.VehicleRepository
import javax.inject.Inject

class GetVehicleInfo @Inject constructor(private val vehicleRepository: VehicleRepository) {
    suspend operator fun invoke(): VehicleInfo = vehicleRepository.getVehicleInfo()
}
