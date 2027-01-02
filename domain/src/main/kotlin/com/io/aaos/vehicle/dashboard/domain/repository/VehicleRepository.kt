package com.io.aaos.vehicle.dashboard.domain.repository

import com.io.aaos.vehicle.dashboard.domain.model.VehicleInfo
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import kotlinx.coroutines.flow.Flow

interface VehicleRepository {
    val snapshot: Flow<VehicleSnapshot>

    /** 受け取り始めたときと、車両に接続し直すたびに読み直す。 */
    val vehicleInfo: Flow<VehicleInfo>

    suspend fun refresh()
}
