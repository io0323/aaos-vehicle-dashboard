package com.io.aaos.vehicle.dashboard.feature.detail

import androidx.compose.runtime.Composable
import com.io.aaos.vehicle.dashboard.core.ui.MetricValue
import com.io.aaos.vehicle.dashboard.core.ui.MissingValue
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue

@Composable
internal fun <T> VehicleValue<T>.toMetricValue(present: @Composable (T) -> MetricValue): MetricValue = when (this) {
    is VehicleValue.Available -> present(value)
    VehicleValue.PermissionDenied -> MissingValue.PermissionDenied
    VehicleValue.Unsupported -> MissingValue.Unsupported
    VehicleValue.Unavailable -> MissingValue.Unavailable
}
