package com.io.aaos.vehicle.dashboard.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** 数字と単位の間。 */
val UnitSpacing = 12.dp

/**
 * 値、または値がない理由を示す。
 *
 * @param showReason 制限中は `false` にし、理由を問わず「—」だけを出す
 * @param style 数字の文字
 * @param textStyle 単位と、値がない理由の文字
 * @param reservedDigits 桁が増えても位置が動かないよう、先に空けておく桁数
 */
@Composable
fun VehicleValueText(
    value: MetricValue,
    showReason: Boolean,
    style: TextStyle,
    modifier: Modifier = Modifier,
    reservedDigits: Int = 0,
    textStyle: TextStyle = MaterialTheme.typography.titleLarge
) {
    if (value is MissingValue && showReason && value != MissingValue.NoValue) {
        Text(
            text = stringResource(value.reason),
            modifier = modifier,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = textStyle
        )
        return
    }
    val present = value as? MetricValue.Present
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(UnitSpacing)) {
        Text(
            text = present?.text ?: stringResource(R.string.value_none),
            modifier = Modifier.alignByBaseline().widthIn(min = digitsWidth(reservedDigits, style)),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            style = style
        )
        present?.unit?.let {
            Text(
                text = it,
                modifier = Modifier.alignByBaseline(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = textStyle
            )
        }
    }
}

@Composable
private fun digitsWidth(digits: Int, style: TextStyle) = with(LocalDensity.current) {
    rememberTextMeasurer().measure("0".repeat(digits), style).size.width.toDp()
}
