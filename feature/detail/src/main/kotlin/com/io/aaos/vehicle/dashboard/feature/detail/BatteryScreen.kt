package com.io.aaos.vehicle.dashboard.feature.detail

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.io.aaos.vehicle.dashboard.core.ui.MetricValue
import com.io.aaos.vehicle.dashboard.core.ui.R as CoreR
import com.io.aaos.vehicle.dashboard.core.ui.ScreenLayout
import com.io.aaos.vehicle.dashboard.domain.model.BatteryStatus
import com.io.aaos.vehicle.dashboard.domain.model.ChargingState
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue

@Composable
internal fun BatteryScreen(state: BatteryUiState, frame: DetailFrame) {
    DetailLayout(stringResource(R.string.detail_battery_title), frame) { layout ->
        when (layout) {
            ScreenLayout.Landscape ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f), Arrangement.spacedBy(RowSpacing)) { EnergyRows(state.status) }
                    Column(Modifier.weight(1f), Arrangement.spacedBy(RowSpacing)) { ChargingRows(state.status) }
                }

            ScreenLayout.Portrait -> {
                EnergyRows(state.status)
                ChargingRows(state.status)
            }
        }
    }
}

@Composable
private fun EnergyRows(status: BatteryStatus) {
    DetailRow(
        stringResource(CoreR.string.item_battery),
        status.percent.toMetricValue {
            MetricValue.Present(it.toString(), stringResource(CoreR.string.unit_percent))
        }
    )
    DetailRow(
        stringResource(R.string.detail_battery_energy),
        status.energyKilowattHours.toDecimalValue(R.string.detail_unit_kilowatt_hours)
    )
    DetailRow(
        stringResource(R.string.detail_battery_capacity),
        status.capacityKilowattHours.toDecimalValue(R.string.detail_unit_kilowatt_hours)
    )
    DetailRow(
        stringResource(CoreR.string.item_range),
        status.range.toMetricValue {
            val unit =
                when (status.unit) {
                    UnitSystem.Metric -> CoreR.string.unit_kilometers
                    UnitSystem.Imperial -> CoreR.string.unit_miles
                }
            MetricValue.Present(it.toString(), stringResource(unit))
        }
    )
}

@Composable
private fun ChargingRows(status: BatteryStatus) {
    DetailRow(
        stringResource(CoreR.string.item_charging),
        status.charging.toMetricValue {
            val text =
                when (it) {
                    ChargingState.Disconnected -> CoreR.string.charging_disconnected
                    ChargingState.Connected -> CoreR.string.charging_connected
                    is ChargingState.Charging -> CoreR.string.charging_active
                }
            MetricValue.Present(stringResource(text))
        }
    )
    DetailRow(
        stringResource(R.string.detail_charging_power),
        status.chargingKilowatts.toDecimalValue(R.string.detail_unit_kilowatts)
    )
}

@Composable
private fun VehicleValue<Double>.toDecimalValue(@StringRes unit: Int): MetricValue = toMetricValue {
    MetricValue.Present(stringResource(R.string.detail_number_one_decimal, it), stringResource(unit))
}
