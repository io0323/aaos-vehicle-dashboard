package com.io.aaos.vehicle.dashboard.domain.model

data class VehicleInfo(
    val make: VehicleValue<String>,
    val model: VehicleValue<String>,
    val modelYear: VehicleValue<Int>
) {
    companion object {
        val Unavailable =
            VehicleInfo(
                make = VehicleValue.Unavailable,
                model = VehicleValue.Unavailable,
                modelYear = VehicleValue.Unavailable
            )
    }
}
