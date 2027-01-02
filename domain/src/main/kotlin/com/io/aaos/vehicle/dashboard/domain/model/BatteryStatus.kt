package com.io.aaos.vehicle.dashboard.domain.model

/** 変換と丸めを終えた、電池と充電の画面の値。 */
data class BatteryStatus(
    val percent: VehicleValue<Int>,
    val energyKilowattHours: VehicleValue<Double>,
    val capacityKilowattHours: VehicleValue<Double>,
    val range: VehicleValue<Int>,
    val unit: UnitSystem,
    val charging: VehicleValue<ChargingState>,
    val chargingKilowatts: VehicleValue<Double>
)
