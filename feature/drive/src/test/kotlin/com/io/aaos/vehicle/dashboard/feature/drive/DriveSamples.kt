package com.io.aaos.vehicle.dashboard.feature.drive

import com.io.aaos.vehicle.dashboard.domain.model.ChargingState
import com.io.aaos.vehicle.dashboard.domain.model.Gear
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue

/** 桁数の多い値で、文字が最も詰まる状態を作る。 */
internal object DriveSamples {
    private val lowBattery =
        PrimaryMetrics(
            speed = VehicleValue.Available(128),
            gear = VehicleValue.Available(Gear.Drive),
            batteryPercent = VehicleValue.Available(19),
            range = VehicleValue.Available(76),
            unit = UnitSystem.Metric,
            batteryWarning = true,
            isDemo = true
        )

    private val missing =
        PrimaryMetrics(
            speed = VehicleValue.PermissionDenied,
            gear = VehicleValue.Available(Gear.Other),
            batteryPercent = VehicleValue.Unavailable,
            range = VehicleValue.Unsupported,
            unit = UnitSystem.Metric,
            batteryWarning = false,
            isDemo = false
        )

    val restrictedLowBattery = DriveUiState.Restricted(lowBattery)

    val restrictedMissing = DriveUiState.Restricted(missing)

    val charging =
        DriveUiState.Unrestricted(
            primary =
                lowBattery.copy(
                    speed = VehicleValue.Available(0),
                    gear = VehicleValue.Available(Gear.Park),
                    batteryPercent = VehicleValue.Available(100),
                    range = VehicleValue.Available(400),
                    batteryWarning = false
                ),
            outsideTemperature = VehicleValue.Available(-12),
            parkingBrakeOn = VehicleValue.Available(true),
            charging = VehicleValue.Available(ChargingState.Charging(kilowatts = 150f)),
            needsPermission = false,
            isDemoPaused = false
        )

    val unrestrictedMissing =
        DriveUiState.Unrestricted(
            primary = missing,
            outsideTemperature = VehicleValue.Unsupported,
            parkingBrakeOn = VehicleValue.Unavailable,
            charging = VehicleValue.PermissionDenied,
            needsPermission = true,
            isDemoPaused = false
        )

    /** 帯に出るものが最も多い状態。 */
    val crowdedHeader =
        charging.copy(
            primary = lowBattery.copy(speed = VehicleValue.PermissionDenied),
            needsPermission = true,
            isDemoPaused = true
        )
}
