package com.io.aaos.vehicle.dashboard.feature.drive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.io.aaos.vehicle.dashboard.core.ui.CompactWidth
import com.io.aaos.vehicle.dashboard.core.ui.DashboardScreen
import com.io.aaos.vehicle.dashboard.core.ui.DemoBadge
import com.io.aaos.vehicle.dashboard.core.ui.ScreenLayout
import com.io.aaos.vehicle.dashboard.core.ui.WarningBar

internal val SectionSpacing = 16.dp

// 警告が出ても車速の位置が動かないよう、帯の高さを先に空けておく
private val HeaderHeight = 60.dp

private const val LANDSCAPE_SPEED_WEIGHT = 55f
private const val LANDSCAPE_ENERGY_WEIGHT = 45f

@Composable
internal fun DriveScreen(state: DriveUiState, onEvent: (DriveEvent) -> Unit) {
    DashboardScreen { layout ->
        val isCompact = maxWidth < CompactWidth - layout.padding * 2
        // 制限中はスクロールさせない。制限なしでは下段が増えるため、低い画面だけスクロールで収める
        val scrolls = state is DriveUiState.Unrestricted && (isCompact || maxHeight < layout.minExpandedHeight)
        Column(
            modifier =
                Modifier.fillMaxSize().then(
                    if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier
                ),
            verticalArrangement = Arrangement.spacedBy(SectionSpacing)
        ) {
            Header(state)
            PrimarySection(
                state = state,
                layout = layout,
                modifier = if (scrolls) Modifier.height(layout.scrollingPrimaryHeight) else Modifier.weight(1f)
            )
            if (state is DriveUiState.Unrestricted) {
                UnrestrictedSection(state, layout, isCompact, onEvent)
            }
        }
    }
}

private val ScreenLayout.minExpandedHeight: Dp
    get() =
        when (this) {
            ScreenLayout.Landscape -> 556.dp
            ScreenLayout.Portrait -> 960.dp
        }

private val ScreenLayout.scrollingPrimaryHeight: Dp
    get() =
        when (this) {
            ScreenLayout.Landscape -> 260.dp
            ScreenLayout.Portrait -> 480.dp
        }

@Composable
private fun Header(state: DriveUiState) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().heightIn(min = HeaderHeight),
        horizontalArrangement = Arrangement.spacedBy(SectionSpacing),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        if (state.primary.isDemo) DemoBadge()
        if (state.primary.batteryWarning) WarningBar(stringResource(R.string.drive_battery_warning))
        if (state is DriveUiState.Unrestricted && state.needsPermission) {
            Text(text = stringResource(R.string.drive_permission_guide), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun PrimarySection(state: DriveUiState, layout: ScreenLayout, modifier: Modifier) {
    val showReason = state is DriveUiState.Unrestricted
    when (layout) {
        ScreenLayout.Landscape ->
            Row(modifier, horizontalArrangement = Arrangement.spacedBy(SectionSpacing)) {
                SpeedPanel(state.primary, showReason, layout, Modifier.weight(LANDSCAPE_SPEED_WEIGHT).fillMaxHeight())
                EnergyPanel(state.primary, showReason, layout, Modifier.weight(LANDSCAPE_ENERGY_WEIGHT).fillMaxHeight())
            }

        ScreenLayout.Portrait ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(SectionSpacing)) {
                SpeedPanel(state.primary, showReason, layout, Modifier.weight(1f).fillMaxWidth())
                EnergyPanel(state.primary, showReason, layout, Modifier.weight(1f).fillMaxWidth())
            }
    }
}
