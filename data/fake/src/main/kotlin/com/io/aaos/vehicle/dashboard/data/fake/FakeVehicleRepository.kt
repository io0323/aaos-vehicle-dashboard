package com.io.aaos.vehicle.dashboard.data.fake

import com.io.aaos.vehicle.dashboard.domain.model.VehicleInfo
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Available
import com.io.aaos.vehicle.dashboard.domain.repository.VehicleRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

internal class FakeVehicleRepository @Inject constructor(private val player: DemoPlayer) : VehicleRepository {
    override val snapshot: Flow<VehicleSnapshot> = player.frames.map { it.snapshot }.distinctUntilChanged()

    override val vehicleInfo: Flow<VehicleInfo> = flow {
        val isDisconnected = player.currentFrame.snapshot == VehicleSnapshot.Unavailable
        emit(if (isDisconnected) VehicleInfo.Unavailable else demoVehicle)
    }

    // 読み直しても同じ時計から同じ値になるため、何もしない
    override suspend fun refresh() = Unit

    private companion object {
        val demoVehicle =
            VehicleInfo(
                make = Available("Demo Motors"),
                model = Available("Demo EV"),
                modelYear = Available(2027)
            )
    }
}
