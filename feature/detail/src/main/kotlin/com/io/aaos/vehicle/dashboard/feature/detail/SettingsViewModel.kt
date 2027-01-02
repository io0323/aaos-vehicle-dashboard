package com.io.aaos.vehicle.dashboard.feature.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue
import com.io.aaos.vehicle.dashboard.domain.repository.SettingsRepository
import com.io.aaos.vehicle.dashboard.domain.repository.VehicleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

internal enum class PermissionState { Granted, Denied, Unknown }

internal data class SettingsUiState(
    val unit: UnitSystem,
    val speedPermission: PermissionState,
    val batteryPermission: PermissionState,
    val appVersion: String
)

@HiltViewModel
internal class SettingsViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    vehicleRepository: VehicleRepository,
    @AppVersion appVersion: String
) : ViewModel() {
    val uiState: StateFlow<SettingsUiState> =
        combine(settingsRepository.settings, vehicleRepository.snapshot) { settings, snapshot ->
            SettingsUiState(
                unit = settings.unitSystem,
                speedPermission = snapshot.speed.permissionState(),
                batteryPermission = snapshot.batteryLevel.permissionState(),
                appVersion = appVersion
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(replayExpirationMillis = 0),
            SettingsUiState(UnitSystem.Metric, PermissionState.Unknown, PermissionState.Unknown, appVersion)
        )
}

/** 権限は読み取りの最初に調べるため、未対応と分かった項目は許可されている。取得不可では権限まで分からない。 */
private fun VehicleValue<*>.permissionState(): PermissionState = when (this) {
    is VehicleValue.Available, VehicleValue.Unsupported -> PermissionState.Granted
    VehicleValue.PermissionDenied -> PermissionState.Denied
    VehicleValue.Unavailable -> PermissionState.Unknown
}
