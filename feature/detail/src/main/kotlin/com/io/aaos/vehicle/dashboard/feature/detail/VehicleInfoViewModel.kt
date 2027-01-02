package com.io.aaos.vehicle.dashboard.feature.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.io.aaos.vehicle.dashboard.domain.model.VehicleInfo
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.repository.VehicleRepository
import com.io.aaos.vehicle.dashboard.domain.usecase.GetVehicleInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

/** @param snapshot 項目ごとの対応状況だけに使い、値は画面に出さない */
internal data class VehicleInfoUiState(val info: VehicleInfo, val snapshot: VehicleSnapshot)

@HiltViewModel
internal class VehicleInfoViewModel @Inject constructor(
    getVehicleInfo: GetVehicleInfo,
    vehicleRepository: VehicleRepository
) : ViewModel() {
    val uiState: StateFlow<VehicleInfoUiState> =
        combine(flow { emit(getVehicleInfo()) }, vehicleRepository.snapshot, ::VehicleInfoUiState)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(replayExpirationMillis = 0),
                VehicleInfoUiState(VehicleInfo.Unavailable, VehicleSnapshot.Unavailable)
            )
}
