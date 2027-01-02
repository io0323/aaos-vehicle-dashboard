package com.io.aaos.vehicle.dashboard.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

/** 項目名と値の1項目。[stacked] なら値を項目名の下に置く。 */
@Composable
fun MetricTile(
    label: String,
    value: MetricValue,
    showReason: Boolean,
    modifier: Modifier = Modifier,
    stacked: Boolean = false
) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.medium) {
        val contentModifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        if (stacked) {
            MetricColumn(label, value, showReason, MaterialTheme.typography.titleLarge, contentModifier)
        } else {
            MetricRow(label, value, showReason, MaterialTheme.typography.titleLarge, contentModifier)
        }
    }
}

/** 左に項目名、右に値を置く行。入りきらなければ、値を次の行に送る。 */
@Composable
fun MetricRow(
    label: String,
    value: MetricValue,
    showReason: Boolean,
    valueStyle: TextStyle,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.titleLarge
) {
    val description = metricDescription(label, value, showReason)
    FlowRow(
        modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        MetricLabel(label, Modifier.padding(end = 16.dp), textStyle)
        VehicleValueText(value, showReason, valueStyle, textStyle = textStyle)
    }
}

/** 項目名の下に値を置く。 */
@Composable
fun MetricColumn(
    label: String,
    value: MetricValue,
    showReason: Boolean,
    valueStyle: TextStyle,
    modifier: Modifier = Modifier,
    reservedDigits: Int = 0
) {
    val description = metricDescription(label, value, showReason)
    Column(modifier = modifier.clearAndSetSemantics { contentDescription = description }) {
        MetricLabel(label)
        VehicleValueText(value, showReason, valueStyle, reservedDigits = reservedDigits)
    }
}

@Composable
private fun MetricLabel(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleLarge
) {
    Text(
        text = text,
        modifier = modifier,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = style
    )
}
