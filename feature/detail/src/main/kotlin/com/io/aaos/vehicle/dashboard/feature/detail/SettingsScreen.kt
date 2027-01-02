package com.io.aaos.vehicle.dashboard.feature.detail

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.io.aaos.vehicle.dashboard.core.ui.MetricValue
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem

@Composable
internal fun SettingsScreen(state: SettingsUiState, frame: DetailFrame) {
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
        TextRow(R.string.detail_settings_permission_speed, permissionText(state.speedPermission))
        TextRow(R.string.detail_settings_permission_battery, permissionText(state.batteryPermission))
        TextRow(R.string.detail_settings_version, state.appVersion)
    }
}

@Composable
private fun TextRow(@StringRes label: Int, text: String) = DetailRow(stringResource(label), MetricValue.Present(text))

@Composable
private fun permissionText(state: PermissionState): String = stringResource(
    when (state) {
        PermissionState.Granted -> R.string.detail_permission_granted
        PermissionState.Denied -> R.string.detail_permission_denied
        PermissionState.Unknown -> R.string.detail_permission_unknown
    }
)
