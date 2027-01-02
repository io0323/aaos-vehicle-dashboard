package com.io.aaos.vehicle.dashboard.feature.detail

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.io.aaos.vehicle.dashboard.core.ui.DashboardButton
import com.io.aaos.vehicle.dashboard.core.ui.MetricValue
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem

@Composable
internal fun SettingsScreen(state: SettingsUiState, frame: DetailFrame, onEvent: (SettingsEvent) -> Unit) {
    DetailLayout(stringResource(R.string.detail_settings_title), frame) {
        TextRow(
            R.string.detail_settings_unit,
            stringResource(
                when (state.unit) {
                    UnitSystem.Metric -> R.string.detail_settings_unit_metric
                    UnitSystem.Imperial -> R.string.detail_settings_unit_imperial
                }
            )
        )
        PermissionRow(R.string.detail_settings_permission_speed, state.speedPermission) {
            onEvent(SettingsEvent.AllowPermission(AppPermission.Speed))
        }
        PermissionRow(R.string.detail_settings_permission_battery, state.batteryPermission) {
            onEvent(SettingsEvent.AllowPermission(AppPermission.Battery))
        }
        TextRow(R.string.detail_settings_version, state.appVersion)
    }
}

@Composable
private fun TextRow(@StringRes label: Int, text: String) = DetailRow(stringResource(label), MetricValue.Present(text))

@Composable
private fun PermissionRow(@StringRes label: Int, state: PermissionState, onAllow: () -> Unit) {
    TextRow(label, permissionText(state))
    val buttonText =
        when (state) {
            PermissionState.Requestable -> R.string.detail_permission_allow
            PermissionState.Blocked -> R.string.detail_permission_open_settings
            PermissionState.Granted, PermissionState.Denied, PermissionState.Unknown -> return
        }
    // 2つの権限のボタンを読み上げでも区別できるよう、どちらの権限かを含める
    DashboardButton(stringResource(buttonText, stringResource(label)), onAllow, Modifier.fillMaxWidth())
}

@Composable
private fun permissionText(state: PermissionState): String = stringResource(
    when (state) {
        PermissionState.Granted -> R.string.detail_permission_granted

        PermissionState.Requestable, PermissionState.Blocked, PermissionState.Denied ->
            R.string.detail_permission_denied

        PermissionState.Unknown -> R.string.detail_permission_unknown
    }
)
