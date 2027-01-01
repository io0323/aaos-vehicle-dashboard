package com.io.aaos.vehicle.dashboard.domain.model

sealed interface ChargingState {
    data object Disconnected : ChargingState

    data object Connected : ChargingState

    data class Charging(val kilowatts: Float) : ChargingState
}
