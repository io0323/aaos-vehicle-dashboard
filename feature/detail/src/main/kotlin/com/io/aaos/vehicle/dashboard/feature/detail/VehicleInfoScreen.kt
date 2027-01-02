package com.io.aaos.vehicle.dashboard.feature.detail

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.io.aaos.vehicle.dashboard.core.ui.MetricValue
import com.io.aaos.vehicle.dashboard.core.ui.R as CoreR
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot

@Composable
internal fun VehicleInfoScreen(state: VehicleInfoUiState, frame: DetailFrame) {
    DetailLayout(stringResource(R.string.detail_vehicle_info_title), frame) {
        DetailRow(
            stringResource(R.string.detail_vehicle_make),
            state.info.make.toMetricValue { MetricValue.Present(it) }
        )
        DetailRow(
            stringResource(R.string.detail_vehicle_model),
            state.info.model.toMetricValue { MetricValue.Present(it) }
        )
        DetailRow(
            stringResource(R.string.detail_vehicle_model_year),
            state.info.modelYear.toMetricValue { MetricValue.Present(it.toString()) }
        )
        Text(
            text = stringResource(R.string.detail_support_heading),
            modifier = Modifier.padding(top = 16.dp).semantics { heading() },
            style = MaterialTheme.typography.titleLarge
        )
        state.snapshot.items().forEach { (label, value) ->
            DetailRow(
                stringResource(label),
                value.toMetricValue { MetricValue.Present(stringResource(R.string.detail_support_available)) }
            )
        }
    }
}

private fun VehicleSnapshot.items() = listOf(
    CoreR.string.item_speed to speed,
    CoreR.string.item_gear to gear,
    CoreR.string.item_parking_brake to parkingBrakeOn,
    CoreR.string.item_battery to batteryLevel,
    R.string.detail_battery_capacity to batteryCapacity,
    CoreR.string.item_range to range,
    R.string.detail_item_charge_port to chargePortConnected,
    R.string.detail_charging_power to chargeRate,
    CoreR.string.item_outside_temperature to outsideTemperature
)
