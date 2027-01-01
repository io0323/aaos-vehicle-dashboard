package com.io.aaos.vehicle.dashboard.domain.model

data class VehicleSnapshot(
    val speed: VehicleValue<MetersPerSecond>,
    val gear: VehicleValue<Gear>,
    val parkingBrakeOn: VehicleValue<Boolean>,
    val batteryLevel: VehicleValue<WattHours>,
    val batteryCapacity: VehicleValue<WattHours>,
    val range: VehicleValue<Meters>,
    val chargeRate: VehicleValue<Milliwatts>,
    val chargePortConnected: VehicleValue<Boolean>,
    val outsideTemperature: VehicleValue<Celsius>
) {
    companion object {
        /** 最初の値が届く前と切断中の値。 */
        val Unavailable =
            VehicleSnapshot(
                speed = VehicleValue.Unavailable,
                gear = VehicleValue.Unavailable,
                parkingBrakeOn = VehicleValue.Unavailable,
                batteryLevel = VehicleValue.Unavailable,
                batteryCapacity = VehicleValue.Unavailable,
                range = VehicleValue.Unavailable,
                chargeRate = VehicleValue.Unavailable,
                chargePortConnected = VehicleValue.Unavailable,
                outsideTemperature = VehicleValue.Unavailable
            )
    }
}
