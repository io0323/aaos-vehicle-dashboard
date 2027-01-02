package com.io.aaos.vehicle.dashboard.feature.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.io.aaos.vehicle.dashboard.domain.model.DrivingRestriction
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue
import com.io.aaos.vehicle.dashboard.domain.repository.DemoController
import com.io.aaos.vehicle.dashboard.domain.repository.DrivingRestrictionRepository
import com.io.aaos.vehicle.dashboard.domain.repository.SettingsRepository
import com.io.aaos.vehicle.dashboard.domain.repository.VehicleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Optional
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * [Requestable] はアプリから、[Blocked] はOSの設定からだけ許可できる。
 * [Denied] と [Unknown] は、利用者が変えられないデモで使う。
 */
internal enum class PermissionState { Granted, Requestable, Blocked, Denied, Unknown }

internal data class SettingsUiState(
    val unit: UnitSystem,
    val speedPermission: PermissionState,
    val batteryPermission: PermissionState,
    val appVersion: String
)

internal sealed interface SettingsEvent {
    /** OSの確認画面や設定画面から戻ったときも含む。 */
    data object ScreenResumed : SettingsEvent

    data class AllowPermission(val permission: AppPermission) : SettingsEvent

    /** @param canAskAgain 拒否された後も、OSの確認画面をもう一度出せるか */
    data class PermissionAnswered(val permission: AppPermission, val isGranted: Boolean, val canAskAgain: Boolean) :
        SettingsEvent
}

internal sealed interface SettingsAction {
    data class RequestPermission(val permission: AppPermission) : SettingsAction

    data object OpenSystemSettings : SettingsAction
}

@HiltViewModel
internal class SettingsViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    private val vehicleRepository: VehicleRepository,
    private val restrictionRepository: DrivingRestrictionRepository,
    private val permissionChecker: PermissionChecker,
    demoController: Optional<DemoController>,
    @AppVersion appVersion: String
) : ViewModel() {
    private val isDemo = demoController.isPresent

    private val permissions = MutableStateFlow(Permissions(granted = grantedPermissions()))

    private val requestedActions = Channel<SettingsAction>(Channel.CONFLATED)

    private val isUnrestricted: Boolean
        get() = restrictionRepository.restriction.value == DrivingRestriction.Unrestricted

    val uiState: StateFlow<SettingsUiState> =
        combine(settingsRepository.settings, vehicleRepository.snapshot, permissions) { settings, snapshot, current ->
            SettingsUiState(
                unit = settings.unitSystem,
                speedPermission = permissionState(AppPermission.Speed, current, snapshot),
                batteryPermission = permissionState(AppPermission.Battery, current, snapshot),
                appVersion = appVersion
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(replayExpirationMillis = 0),
            SettingsUiState(
                unit = UnitSystem.Metric,
                speedPermission =
                    permissionState(AppPermission.Speed, permissions.value, VehicleSnapshot.Unavailable),
                batteryPermission =
                    permissionState(AppPermission.Battery, permissions.value, VehicleSnapshot.Unavailable),
                appVersion = appVersion
            )
        )

    /** 押した後に制限が始まった場合は、OSの画面を開かずに捨てる。 */
    val actions: Flow<SettingsAction> = requestedActions.receiveAsFlow().filter { isUnrestricted }

    fun onEvent(event: SettingsEvent) {
        when (event) {
            SettingsEvent.ScreenResumed -> recheckPermissions()
            is SettingsEvent.AllowPermission -> allow(event.permission)
            is SettingsEvent.PermissionAnswered -> onAnswered(event)
        }
    }

    private fun allow(permission: AppPermission) {
        if (!isUnrestricted) return
        val isBlocked = permission in permissions.value.blocked
        requestedActions.trySend(
            if (isBlocked) SettingsAction.OpenSystemSettings else SettingsAction.RequestPermission(permission)
        )
    }

    private fun onAnswered(event: SettingsEvent.PermissionAnswered) {
        if (!event.isGranted && !event.canAskAgain) {
            permissions.update { it.copy(blocked = it.blocked + event.permission) }
        }
        recheckPermissions()
    }

    private fun recheckPermissions() {
        val granted = grantedPermissions()
        val isChanged = granted != permissions.value.granted
        permissions.update { Permissions(granted, it.blocked - granted) }
        if (isChanged) viewModelScope.launch { vehicleRepository.refresh() }
    }

    private fun grantedPermissions() = AppPermission.entries.filter(permissionChecker::isGranted).toSet()

    private fun permissionState(
        permission: AppPermission,
        current: Permissions,
        snapshot: VehicleSnapshot
    ): PermissionState = when {
        isDemo -> snapshot.valueOf(permission).demoPermissionState()
        permission in current.granted -> PermissionState.Granted
        permission in current.blocked -> PermissionState.Blocked
        else -> PermissionState.Requestable
    }

    private data class Permissions(val granted: Set<AppPermission>, val blocked: Set<AppPermission> = emptySet())
}

private fun VehicleSnapshot.valueOf(permission: AppPermission): VehicleValue<*> = when (permission) {
    AppPermission.Speed -> speed
    AppPermission.Battery -> batteryLevel
}

/** デモの権限はシナリオの中だけにあり、OSに聞いても分からないため、読み取りの結果から求める。 */
private fun VehicleValue<*>.demoPermissionState(): PermissionState = when (this) {
    is VehicleValue.Available, VehicleValue.Unsupported -> PermissionState.Granted
    VehicleValue.PermissionDenied -> PermissionState.Denied
    VehicleValue.Unavailable -> PermissionState.Unknown
}
