package com.io.aaos.vehicle.dashboard.domain

import com.io.aaos.vehicle.dashboard.domain.model.AppSettings
import com.io.aaos.vehicle.dashboard.domain.model.Celsius
import com.io.aaos.vehicle.dashboard.domain.model.Gear
import com.io.aaos.vehicle.dashboard.domain.model.Meters
import com.io.aaos.vehicle.dashboard.domain.model.MetersPerSecond
import com.io.aaos.vehicle.dashboard.domain.model.Milliwatts
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleInfo
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Available
import com.io.aaos.vehicle.dashboard.domain.model.WattHours
import com.io.aaos.vehicle.dashboard.domain.repository.SettingsRepository
import com.io.aaos.vehicle.dashboard.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal val parkedSnapshot =
    VehicleSnapshot(
        speed = Available(MetersPerSecond(0f)),
        gear = Available(Gear.Park),
        parkingBrakeOn = Available(true),
        batteryLevel = Available(WattHours(30_000f)),
        batteryCapacity = Available(WattHours(60_000f)),
        range = Available(Meters(200_000f)),
        chargeRate = Available(Milliwatts(0f)),
        chargePortConnected = Available(false),
        outsideTemperature = Available(Celsius(21.5f))
    )

internal class TestVehicleRepository(
    override val snapshot: Flow<VehicleSnapshot>,
    private val info: VehicleInfo = VehicleInfo.Unavailable
) : VehicleRepository {
    override suspend fun getVehicleInfo(): VehicleInfo = info

    override suspend fun refresh() = Unit
}

internal class TestSettingsRepository : SettingsRepository {
    override val settings = MutableStateFlow(AppSettings(UnitSystem.Metric))

    override suspend fun setUnitSystem(unit: UnitSystem) = settings.update { it.copy(unitSystem = unit) }
}
