package com.io.aaos.vehicle.dashboard.feature.drive

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.io.aaos.vehicle.dashboard.core.ui.MetricValue
import com.io.aaos.vehicle.dashboard.core.ui.MissingValue
import com.io.aaos.vehicle.dashboard.core.ui.R as CoreR
import com.io.aaos.vehicle.dashboard.domain.model.ChargingState
import com.io.aaos.vehicle.dashboard.domain.model.Gear
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue

@Composable
internal fun speedValue(speed: VehicleValue<Int>, unit: UnitSystem): MetricValue = speed.toMetricValue {
    MetricValue.Present(it.toString(), speedUnit(unit))
}

@Composable
internal fun speedUnit(unit: UnitSystem): String = stringResource(
    when (unit) {
        UnitSystem.Metric -> CoreR.string.unit_kilometers_per_hour
        UnitSystem.Imperial -> CoreR.string.unit_miles_per_hour
    }
)

@Composable
internal fun gearValue(gear: VehicleValue<Gear>): MetricValue = gear.toMetricValue {
    when (it) {
        Gear.Park -> MetricValue.Present(stringResource(R.string.drive_gear_park))
        Gear.Reverse -> MetricValue.Present(stringResource(R.string.drive_gear_reverse))
        Gear.Neutral -> MetricValue.Present(stringResource(R.string.drive_gear_neutral))
        Gear.Drive -> MetricValue.Present(stringResource(R.string.drive_gear_drive))
        Gear.Other -> MissingValue.NoValue
    }
}

@Composable
internal fun batteryValue(percent: VehicleValue<Int>): MetricValue = percent.toMetricValue {
    MetricValue.Present(it.toString(), stringResource(CoreR.string.unit_percent))
}

@Composable
internal fun rangeValue(range: VehicleValue<Int>, unit: UnitSystem): MetricValue = range.toMetricValue {
    val unitText =
        when (unit) {
            UnitSystem.Metric -> CoreR.string.unit_kilometers
            UnitSystem.Imperial -> CoreR.string.unit_miles
        }
    MetricValue.Present(it.toString(), stringResource(unitText))
}

@Composable
internal fun temperatureValue(temperature: VehicleValue<Int>): MetricValue = temperature.toMetricValue {
    MetricValue.Present(it.toString(), stringResource(R.string.drive_unit_celsius))
}

@Composable
internal fun parkingBrakeValue(isOn: VehicleValue<Boolean>): MetricValue = isOn.toMetricValue {
    MetricValue.Present(stringResource(if (it) R.string.drive_parking_brake_on else R.string.drive_parking_brake_off))
}

@Composable
internal fun chargingValue(charging: VehicleValue<ChargingState>): MetricValue = charging.toMetricValue {
    MetricValue.Present(
        when (it) {
            ChargingState.Disconnected -> stringResource(CoreR.string.charging_disconnected)
            ChargingState.Connected -> stringResource(CoreR.string.charging_connected)
            is ChargingState.Charging -> stringResource(R.string.drive_charging_power, it.kilowatts)
        }
    )
}

@Composable
private fun <T> VehicleValue<T>.toMetricValue(present: @Composable (T) -> MetricValue): MetricValue = when (this) {
    is VehicleValue.Available -> present(value)
    VehicleValue.PermissionDenied -> MissingValue.PermissionDenied
    VehicleValue.Unsupported -> MissingValue.Unsupported
    VehicleValue.Unavailable -> MissingValue.Unavailable
}
