package com.io.aaos.vehicle.dashboard.feature.drive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.io.aaos.vehicle.dashboard.core.ui.MetricColumn
import com.io.aaos.vehicle.dashboard.core.ui.MetricRow
import com.io.aaos.vehicle.dashboard.core.ui.R as CoreR
import com.io.aaos.vehicle.dashboard.core.ui.ScreenLayout
import com.io.aaos.vehicle.dashboard.core.ui.UnitSpacing
import com.io.aaos.vehicle.dashboard.core.ui.numberStyle

// システムバーの分だけ低い横画面でも、最小の車速の文字が欠けない余白にする
private val PanelPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)

private const val SPEED_DIGITS = 3
private const val MIN_SPEED_TEXT_SIZE = 96
private const val SPEED_TEXT_SIZE_STEP = 4

// 値がない理由の長い文が、車速の場所を奪わないようにする
private const val MAX_GEAR_WIDTH_RATIO = 0.25f

@Composable
internal fun SpeedPanel(metrics: PrimaryMetrics, showReason: Boolean, layout: ScreenLayout, modifier: Modifier) {
    val gearLabel = stringResource(CoreR.string.item_gear)
    val speedLabel = stringResource(CoreR.string.item_speed)
    Surface(modifier = modifier, shape = MaterialTheme.shapes.medium) {
        BoxWithConstraints(modifier = Modifier.padding(PanelPadding), contentAlignment = Alignment.CenterStart) {
            val speedStyle = fittedSpeedStyle(layout, speedUnit(metrics.unit), gearLabel, maxWidth, maxHeight)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(SectionSpacing)) {
                MetricColumn(
                    label = speedLabel,
                    value = speedValue(metrics.speed, metrics.unit),
                    showReason = showReason,
                    valueStyle = speedStyle,
                    modifier = Modifier.weight(1f),
                    reservedDigits = SPEED_DIGITS
                )
                MetricColumn(
                    label = gearLabel,
                    value = gearValue(metrics.gear),
                    showReason = showReason,
                    valueStyle = MaterialTheme.typography.displaySmall,
                    modifier = Modifier.widthIn(max = this@BoxWithConstraints.maxWidth * MAX_GEAR_WIDTH_RATIO)
                )
            }
        }
    }
}

@Composable
internal fun EnergyPanel(metrics: PrimaryMetrics, showReason: Boolean, layout: ScreenLayout, modifier: Modifier) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.medium) {
        Column(
            modifier = Modifier.padding(PanelPadding),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            MetricRow(
                label = stringResource(CoreR.string.item_battery),
                value = batteryValue(metrics.batteryPercent),
                showReason = showReason,
                valueStyle = numberStyle(layout.batteryTextSize)
            )
            MetricRow(
                label = stringResource(CoreR.string.item_range),
                value = rangeValue(metrics.range, metrics.unit),
                showReason = showReason,
                valueStyle = MaterialTheme.typography.displaySmall
            )
        }
    }
}

/** 3桁の車速と単位とギアが収まる、最も大きい文字。今の車速では決めず、走行中に大きさを変えない。 */
@Composable
private fun fittedSpeedStyle(
    layout: ScreenLayout,
    unit: String,
    gearLabel: String,
    maxWidth: Dp,
    maxHeight: Dp
): TextStyle {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelStyle = MaterialTheme.typography.titleLarge
    return remember(measurer, density, layout, unit, gearLabel, maxWidth, maxHeight) {
        with(density) {
            val unitWidth = measurer.measure(unit, labelStyle).size.width.toDp()
            val gear = measurer.measure(gearLabel, labelStyle).size
            val availableWidth = maxWidth - gear.width.toDp() - SectionSpacing - unitWidth - UnitSpacing
            val availableHeight = maxHeight - gear.height.toDp()
            (layout.speedTextSize.value.toInt() downTo MIN_SPEED_TEXT_SIZE step SPEED_TEXT_SIZE_STEP)
                .map { numberStyle(it.sp) }
                .firstOrNull {
                    val digits = measurer.measure("0".repeat(SPEED_DIGITS), it).size
                    digits.width.toDp() <= availableWidth && digits.height.toDp() <= availableHeight
                } ?: numberStyle(MIN_SPEED_TEXT_SIZE.sp)
        }
    }
}
