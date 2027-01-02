package com.io.aaos.vehicle.dashboard.domain.model

/** 変換と丸めを終えた、走行画面の値。 */
data class DriveStatus(
    val speed: VehicleValue<Int>,
    val gear: VehicleValue<Gear>,
    val batteryPercent: VehicleValue<Int>,
    val batteryWarning: Boolean,
    val range: VehicleValue<Int>,
    val unit: UnitSystem,
    val outsideTemperature: VehicleValue<Int>,
    val parkingBrakeOn: VehicleValue<Boolean>,
    val charging: VehicleValue<ChargingState>
)
