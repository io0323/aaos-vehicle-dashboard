package com.io.aaos.vehicle.dashboard.feature.drive

import com.io.aaos.vehicle.dashboard.domain.model.ChargingState
import com.io.aaos.vehicle.dashboard.domain.model.DemoScene
import com.io.aaos.vehicle.dashboard.domain.model.Gear
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue

/** 制限中に見せない項目は [Restricted] に持たせず、画面が誤って出せないようにする。 */
internal sealed interface DriveUiState {
    val primary: PrimaryMetrics

    data class Restricted(override val primary: PrimaryMetrics) : DriveUiState

    data class Unrestricted(
        override val primary: PrimaryMetrics,
        val outsideTemperature: VehicleValue<Int>,
        val parkingBrakeOn: VehicleValue<Boolean>,
        val charging: VehicleValue<ChargingState>,
        val needsPermission: Boolean,
        val isDemoPaused: Boolean
    ) : DriveUiState
}

internal data class PrimaryMetrics(
    val speed: VehicleValue<Int>,
    val gear: VehicleValue<Gear>,
    val batteryPercent: VehicleValue<Int>,
    val range: VehicleValue<Int>,
    val unit: UnitSystem,
    val batteryWarning: Boolean,
    val isDemo: Boolean
)

internal sealed interface DriveEvent {
    data class OpenDetail(val destination: DetailDestination) : DriveEvent

    data class SelectDemoScene(val scene: DemoScene) : DriveEvent

    data object PauseDemo : DriveEvent

    data object ResumeDemo : DriveEvent
}
