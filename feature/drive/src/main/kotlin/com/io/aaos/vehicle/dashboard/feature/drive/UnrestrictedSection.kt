package com.io.aaos.vehicle.dashboard.feature.drive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.io.aaos.vehicle.dashboard.core.ui.DashboardButton
import com.io.aaos.vehicle.dashboard.core.ui.MetricTile
import com.io.aaos.vehicle.dashboard.core.ui.R as CoreR
import com.io.aaos.vehicle.dashboard.core.ui.ScreenLayout
import com.io.aaos.vehicle.dashboard.domain.model.DemoScene

private const val COMPACT_COLUMNS = 2

/** 制限中は出さない項目と操作。 */
@Composable
internal fun UnrestrictedSection(
    state: DriveUiState.Unrestricted,
    layout: ScreenLayout,
    isCompact: Boolean,
    onEvent: (DriveEvent) -> Unit
) {
    SecondaryMetrics(state, layout)
    ButtonGrid(menuActions(), isCompact, onEvent)
    if (state.primary.isDemo) {
        ButtonGrid(demoActions(state.isDemoPaused), isCompact, onEvent)
    }
}

@Composable
private fun SecondaryMetrics(state: DriveUiState.Unrestricted, layout: ScreenLayout) {
    val metrics =
        listOf(
            stringResource(CoreR.string.item_outside_temperature) to temperatureValue(state.outsideTemperature),
            stringResource(CoreR.string.item_parking_brake) to parkingBrakeValue(state.parkingBrakeOn),
            stringResource(CoreR.string.item_charging) to chargingValue(state.charging)
        )
    when (layout) {
        ScreenLayout.Landscape ->
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(SectionSpacing)
            ) {
                metrics.forEach { (label, value) ->
                    MetricTile(
                        label,
                        value,
                        showReason = true,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        stacked = true
                    )
                }
            }

        ScreenLayout.Portrait ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                metrics.forEach { (label, value) ->
                    MetricTile(label, value, showReason = true, modifier = Modifier.fillMaxWidth())
                }
            }
    }
}

private class Action(val label: String, val event: DriveEvent)

@Composable
private fun menuActions(): List<Action> = DetailDestination.entries.map {
    val label =
        when (it) {
            DetailDestination.Battery -> R.string.drive_menu_battery
            DetailDestination.VehicleInfo -> R.string.drive_menu_vehicle_info
            DetailDestination.Settings -> R.string.drive_menu_settings
        }
    Action(stringResource(label), DriveEvent.OpenDetail(it))
}

@Composable
private fun demoActions(isPaused: Boolean): List<Action> {
    val scenes =
        DemoScene.entries.map {
            val label =
                when (it) {
                    DemoScene.Launch -> R.string.drive_demo_scene_launch
                    DemoScene.Cruise -> R.string.drive_demo_scene_cruise
                    DemoScene.Charge -> R.string.drive_demo_scene_charge
                    DemoScene.Fault -> R.string.drive_demo_scene_fault
                }
            Action(stringResource(label), DriveEvent.SelectDemoScene(it))
        }
    val playback =
        if (isPaused) {
            Action(stringResource(R.string.drive_demo_resume), DriveEvent.ResumeDemo)
        } else {
            Action(stringResource(R.string.drive_demo_pause), DriveEvent.PauseDemo)
        }
    return scenes + playback
}

@Composable
private fun ButtonGrid(actions: List<Action>, isCompact: Boolean, onEvent: (DriveEvent) -> Unit) {
    val columns = if (isCompact) COMPACT_COLUMNS else actions.size
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        actions.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(SectionSpacing)) {
                row.forEach {
                    DashboardButton(it.label, onClick = { onEvent(it.event) }, modifier = Modifier.weight(1f))
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
