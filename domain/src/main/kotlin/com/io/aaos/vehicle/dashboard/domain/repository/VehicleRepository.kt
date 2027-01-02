package com.io.aaos.vehicle.dashboard.domain.repository

import com.io.aaos.vehicle.dashboard.domain.model.VehicleInfo
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import kotlinx.coroutines.flow.Flow

interface VehicleRepository {
    val snapshot: Flow<VehicleSnapshot>

    suspend fun getVehicleInfo(): VehicleInfo

    suspend fun refresh()
}
