package com.io.aaos.vehicle.dashboard.domain.usecase

import com.io.aaos.vehicle.dashboard.domain.model.BatteryStatus
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.model.combineValues
import com.io.aaos.vehicle.dashboard.domain.model.mapValue
import com.io.aaos.vehicle.dashboard.domain.repository.SettingsRepository
import com.io.aaos.vehicle.dashboard.domain.repository.VehicleRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

class ObserveBatteryStatus @Inject constructor(
    private val vehicleRepository: VehicleRepository,
    private val settingsRepository: SettingsRepository,
    private val calculateBatteryPercent: CalculateBatteryPercent
) {
    operator fun invoke(): Flow<BatteryStatus> = combine(
        vehicleRepository.snapshot,
        settingsRepository.settings
    ) { snapshot, settings -> snapshot.toBatteryStatus(settings.unitSystem) }
        .distinctUntilChanged()

    private fun VehicleSnapshot.toBatteryStatus(unit: UnitSystem) = BatteryStatus(
        percent = calculateBatteryPercent(batteryLevel, batteryCapacity),
        energyKilowattHours = batteryLevel.mapValue(::displayKilowattHours),
        // 容量0は「不明」を表すため、0kWhと見せない
        capacityKilowattHours = batteryCapacity.mapValue { if (it.value > 0f) displayKilowattHours(it) else null },
        range = range.mapValue { if (it.value.isFinite()) displayRange(it, unit) else null },
        unit = unit,
        charging = charging(),
        chargingKilowatts = combineValues(chargePortConnected, chargeRate, ::displayChargingKilowatts)
    )
}
