package com.io.aaos.vehicle.dashboard.feature.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.io.aaos.vehicle.dashboard.domain.model.BatteryStatus
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue
import com.io.aaos.vehicle.dashboard.domain.usecase.ObserveBatteryStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

internal data class BatteryUiState(val status: BatteryStatus)

@HiltViewModel
internal class BatteryViewModel @Inject constructor(observeBatteryStatus: ObserveBatteryStatus) : ViewModel() {
    // 停止の猶予はリポジトリが持つ。ここでも待つと、非表示から購読の停止までの時間が延びる
    val uiState: StateFlow<BatteryUiState> =
        observeBatteryStatus()
            .map(::BatteryUiState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), initialState)

    private companion object {
        val initialState =
            BatteryUiState(
                BatteryStatus(
                    percent = VehicleValue.Unavailable,
                    energyKilowattHours = VehicleValue.Unavailable,
                    capacityKilowattHours = VehicleValue.Unavailable,
                    range = VehicleValue.Unavailable,
                    unit = UnitSystem.Metric,
                    charging = VehicleValue.Unavailable,
                    chargingKilowatts = VehicleValue.Unavailable
                )
            )
    }
}
