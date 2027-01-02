package com.io.aaos.vehicle.dashboard.core.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** この幅に満たない画面は、向きによらず縦の配置にする。 */
val CompactWidth = 600.dp

enum class ScreenLayout(val padding: Dp, val speedTextSize: TextUnit, val batteryTextSize: TextUnit) {
    Landscape(padding = 32.dp, speedTextSize = 160.sp, batteryTextSize = 72.sp),
    Portrait(padding = 24.dp, speedTextSize = 144.sp, batteryTextSize = 64.sp)
}

fun screenLayout(width: Dp, height: Dp): ScreenLayout =
    if (width >= CompactWidth && width > height) ScreenLayout.Landscape else ScreenLayout.Portrait

/** システムバーと余白を除いた領域に [content] を置く。[content] の中の寸法は、その領域の大きさになる。 */
@Composable
fun DashboardScreen(content: @Composable BoxWithConstraintsScope.(ScreenLayout) -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(modifier = Modifier.safeDrawingPadding()) {
            val layout = screenLayout(maxWidth, maxHeight)
            BoxWithConstraints(modifier = Modifier.padding(layout.padding)) {
                content(layout)
            }
        }
    }
}
