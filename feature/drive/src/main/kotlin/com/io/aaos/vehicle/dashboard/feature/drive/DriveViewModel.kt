package com.io.aaos.vehicle.dashboard.feature.drive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.io.aaos.vehicle.dashboard.domain.model.DriveStatus
import com.io.aaos.vehicle.dashboard.domain.model.DrivingRestriction
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue
import com.io.aaos.vehicle.dashboard.domain.repository.DemoController
import com.io.aaos.vehicle.dashboard.domain.repository.DrivingRestrictionRepository
import com.io.aaos.vehicle.dashboard.domain.usecase.ObserveDriveStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Optional
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
internal class DriveViewModel @Inject constructor(
    observeDriveStatus: ObserveDriveStatus,
    private val restrictionRepository: DrivingRestrictionRepository,
    demoController: Optional<DemoController>
) : ViewModel() {
    private val demoController: DemoController? = demoController.orElse(null)

    private val destinations = Channel<DetailDestination>(Channel.CONFLATED)

    private val isUnrestricted: Boolean
        get() = restrictionRepository.restriction.value == DrivingRestriction.Unrestricted

    // 停止の猶予はリポジトリが持つ。ここでも待つと、非表示から購読の停止までの時間が延びる
    val uiState: StateFlow<DriveUiState> =
        combine(
            observeDriveStatus(),
            restrictionRepository.restriction,
            this.demoController?.isPaused ?: flowOf(false)
        ) { status, restriction, isPaused ->
            when (restriction) {
                DrivingRestriction.Restricted -> DriveUiState.Restricted(status.toPrimaryMetrics())
                DrivingRestriction.Unrestricted -> status.toUnrestricted(isPaused)
            }
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(replayExpirationMillis = 0),
            DriveUiState.Restricted(unavailableMetrics())
        )

    /** 押した後に制限が始まった場合は、開かずに捨てる。 */
    val openDetail: Flow<DetailDestination> = destinations.receiveAsFlow().filter { isUnrestricted }

    fun onEvent(event: DriveEvent) {
        if (!isUnrestricted) return
        when (event) {
            is DriveEvent.OpenDetail -> destinations.trySend(event.destination)
            is DriveEvent.SelectDemoScene -> demoController?.select(event.scene)
            DriveEvent.PauseDemo -> demoController?.pause()
            DriveEvent.ResumeDemo -> demoController?.resume()
        }
    }

    private fun DriveStatus.toPrimaryMetrics() = PrimaryMetrics(
        speed = speed,
        gear = gear,
        batteryPercent = batteryPercent,
        range = range,
        unit = unit,
        batteryWarning = batteryWarning,
        isDemo = demoController != null
    )

    private fun DriveStatus.toUnrestricted(isPaused: Boolean) = DriveUiState.Unrestricted(
        primary = toPrimaryMetrics(),
        outsideTemperature = outsideTemperature,
        parkingBrakeOn = parkingBrakeOn,
        charging = charging,
        needsPermission =
            speed == VehicleValue.PermissionDenied || batteryPercent == VehicleValue.PermissionDenied,
        isDemoPaused = isPaused
    )

    private fun unavailableMetrics() = PrimaryMetrics(
        speed = VehicleValue.Unavailable,
        gear = VehicleValue.Unavailable,
        batteryPercent = VehicleValue.Unavailable,
        range = VehicleValue.Unavailable,
        unit = UnitSystem.Metric,
        batteryWarning = false,
        isDemo = demoController != null
    )
}
