package com.io.aaos.vehicle.dashboard.domain.usecase

import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue
import com.io.aaos.vehicle.dashboard.domain.model.WattHours
import com.io.aaos.vehicle.dashboard.domain.model.combineValues
import javax.inject.Inject

class CalculateBatteryPercent @Inject constructor() {
    operator fun invoke(level: VehicleValue<WattHours>, capacity: VehicleValue<WattHours>): VehicleValue<Int> =
        combineValues(level, capacity, ::batteryPercent)
}
