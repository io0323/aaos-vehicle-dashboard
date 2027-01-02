package com.io.aaos.vehicle.dashboard.feature.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.io.aaos.vehicle.dashboard.core.ui.DashboardScreen
import com.io.aaos.vehicle.dashboard.core.ui.DemoBadge
import com.io.aaos.vehicle.dashboard.core.ui.MetricRow
import com.io.aaos.vehicle.dashboard.core.ui.MetricValue
import com.io.aaos.vehicle.dashboard.core.ui.MinTouchTarget
import com.io.aaos.vehicle.dashboard.core.ui.ScreenLayout

internal val RowSpacing = 8.dp

/** どの詳細画面にも共通の、見出しの中身。 */
internal class DetailFrame(val isDemo: Boolean, val onBack: () -> Unit)

@Composable
internal fun DetailLayout(title: String, frame: DetailFrame, content: @Composable (ScreenLayout) -> Unit) {
    DashboardScreen { layout ->
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = frame.onBack, modifier = Modifier.size(MinTouchTarget)) {
                    Icon(
                        painter = painterResource(R.drawable.detail_ic_arrow_back),
                        contentDescription = stringResource(R.string.detail_back)
                    )
                }
                Text(
                    text = title,
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleLarge
                )
                if (frame.isDemo) DemoBadge()
            }
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(RowSpacing)
            ) {
                content(layout)
            }
        }
    }
}

@Composable
internal fun DetailRow(label: String, value: MetricValue) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
        Box(
            modifier = Modifier.heightIn(min = MinTouchTarget).padding(horizontal = 24.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            MetricRow(
                label = label,
                value = value,
                showReason = true,
                valueStyle = MaterialTheme.typography.bodyLarge,
                textStyle = MaterialTheme.typography.bodyLarge
            )
        }
    }
}
