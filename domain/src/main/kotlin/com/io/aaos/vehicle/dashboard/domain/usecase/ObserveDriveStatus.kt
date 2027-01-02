package com.io.aaos.vehicle.dashboard.domain.usecase

import com.io.aaos.vehicle.dashboard.domain.model.ChargingState
import com.io.aaos.vehicle.dashboard.domain.model.DriveStatus
import com.io.aaos.vehicle.dashboard.domain.model.Milliwatts
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue
import com.io.aaos.vehicle.dashboard.domain.model.mapValue
import com.io.aaos.vehicle.dashboard.domain.repository.SettingsRepository
import com.io.aaos.vehicle.dashboard.domain.repository.VehicleRepository
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

class ObserveDriveStatus @Inject constructor(
    private val vehicleRepository: VehicleRepository,
    private val settingsRepository: SettingsRepository,
    private val evaluateBatteryWarning: EvaluateBatteryWarning
) {
    operator fun invoke(): Flow<DriveStatus> = combine(
        evaluateBatteryWarning(vehicleRepository.snapshot),
        settingsRepository.settings
    ) { battery, settings -> battery.toDriveStatus(settings.unitSystem) }
        .distinctUntilChanged()

    private fun BatteryReading.toDriveStatus(unit: UnitSystem) = DriveStatus(
        speed = snapshot.speed.mapValue { if (it.value.isFinite()) displaySpeed(it, unit) else null },
        gear = snapshot.gear,
        batteryPercent = percent,
        batteryWarning = warning,
        range = snapshot.range.mapValue { if (it.value.isFinite()) displayRange(it, unit) else null },
        unit = unit,
        outsideTemperature =
            snapshot.outsideTemperature.mapValue { if (it.value.isFinite()) it.value.roundToInt() else null },
        parkingBrakeOn = snapshot.parkingBrakeOn,
        charging = snapshot.charging()
    )

    /** ケーブルの状態は電力がなくても分かるため、電力の失敗を全体の失敗にしない。 */
    private fun VehicleSnapshot.charging(): VehicleValue<ChargingState> {
        val rate: Milliwatts? = (chargeRate as? VehicleValue.Available)?.value?.takeIf { it.value.isFinite() }
        return chargePortConnected.mapValue { chargingState(it, rate) }
    }
}
