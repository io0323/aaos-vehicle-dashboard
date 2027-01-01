package com.io.aaos.vehicle.dashboard.data.car

import com.io.aaos.vehicle.dashboard.domain.model.VehicleInfo
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject

// Car APIにつなぐまでの仮の実装。P4で置き換える
internal class StubVehicleRepository @Inject constructor() : VehicleRepository {
    override val snapshot: Flow<VehicleSnapshot> = MutableStateFlow(VehicleSnapshot.Unavailable)

    override suspend fun getVehicleInfo(): VehicleInfo = VehicleInfo.Unavailable

    override suspend fun refresh() = Unit
}
